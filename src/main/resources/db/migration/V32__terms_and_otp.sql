-- Sửa theo bản nghiệm thu V31.

-- 1. Điều khoản đã chốt: chụp một lần, không sửa được. Mã băm chính là số phiên bản của thỏa thuận.
CREATE TABLE tb.agreement (
    room_id uuid PRIMARY KEY REFERENCES tb.job_submission,
    terms jsonb NOT NULL,
    hash text NOT NULL UNIQUE,
    agreed_at timestamptz NOT NULL DEFAULT clock_timestamp());
CREATE TRIGGER immutable_agreement BEFORE UPDATE OR DELETE ON tb.agreement
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();
CREATE FUNCTION tb.terms_of(p_room uuid) RETURNS jsonb
LANGUAGE sql STABLE SET search_path = pg_catalog,tb,pg_temp AS $$
    SELECT jsonb_strip_nulls(jsonb_build_object('Mã đơn',s.id,'Việc',j.title,'Mô tả',j.description,
        'Kỹ năng',j.skill_code,'Cấp tối thiểu',j.required_level,'Hình thức',j.work_mode,
        'Số giờ',m.hours,'Giá',agreed_price(j.id,s.worker_id)))
    FROM job_submission s JOIN job j ON j.id=s.job_id
    LEFT JOIN negotiation_message m ON m.room_id=s.id AND m.status='ACCEPTED' WHERE s.id=p_room
$$;
CREATE FUNCTION tb.terms_hash(p_terms jsonb) RETURNS text
LANGUAGE sql STABLE SET search_path = pg_catalog,tb,pg_temp AS $$
    SELECT encode(sha256(convert_to(p_terms::text,'UTF8')),'hex')
$$;
-- Gọi khi chốt giá trong chat. Không thương lượng thì tb.hold gọi lúc ký quỹ.
CREATE FUNCTION tb.sign_terms(p_room uuid) RETURNS text
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    INSERT INTO agreement(room_id,terms,hash) SELECT p_room,t,terms_hash(t) FROM terms_of(p_room) t
        WHERE t IS NOT NULL ON CONFLICT (room_id) DO NOTHING;
    RETURN (SELECT hash FROM agreement WHERE room_id=p_room);
END $$;

-- 2. Hợp đồng trỏ tới đúng phiên bản đó, và người thuê phải gửi mã băm đã thấy. Thay phép so giá của V31.
ALTER TABLE tb.contract ADD COLUMN terms_hash text REFERENCES tb.agreement(hash);
DO $$ DECLARE old text; new text; BEGIN
    old := pg_get_functiondef('tb.hold(uuid,uuid,uuid,uuid)'::regprocedure);
    new := replace(old,'amount,policy_version)','amount,policy_version,terms_hash)');
    new := replace(new,'(SELECT max(version) FROM fee_policy));','(SELECT max(version) FROM fee_policy),
               (SELECT sign_terms(id) FROM job_submission WHERE job_id=j.id AND worker_id=p_worker));');
    IF new NOT LIKE '%policy_version,terms_hash)%sign_terms(id)%' THEN RAISE EXCEPTION 'HOLD_PATCH_FAILED'; END IF;
    EXECUTE new;

    old := pg_get_functiondef('tb.verified_job(bytea,uuid,uuid,uuid,uuid,bigint)'::regprocedure);
    new := replace(old,'p_seen bigint','p_seen text');
    IF new=old THEN RAISE EXCEPTION 'VERIFIED_JOB_PATCH_FAILED'; END IF;
    DROP FUNCTION tb.verified_job(bytea,uuid,uuid,uuid,uuid,bigint),tb.hold(uuid,uuid,uuid,uuid,bigint);
    EXECUTE new;
END $$;
CREATE FUNCTION tb.hold(p_key uuid,p_employer uuid,p_job uuid,p_worker uuid,p_seen text) RETURNS uuid
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE v_contract uuid := hold(p_key,p_employer,p_job,p_worker);
BEGIN
    IF (SELECT terms_hash FROM contract WHERE id=v_contract) IS DISTINCT FROM p_seen
        THEN RAISE EXCEPTION 'TERMS_CHANGED'; END IF;
    RETURN v_contract;
END $$;

-- 3. OTP: chỉ cấp cho việc tại chỗ đang làm. Mã rỗng là mã sai. Gửi lại cùng khóa vẫn nhận "đúng".
CREATE OR REPLACE FUNCTION tb.issue_otp(p_employer uuid,p_contract uuid) RETURNS text
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE v text := lpad(((('x'||substr(replace(gen_random_uuid()::text,'-',''),1,7))::bit(28)::int) % 1000000)::text,6,'0');
BEGIN
    IF NOT EXISTS (SELECT FROM contract c JOIN job j ON j.id=c.job_id JOIN escrow e ON e.contract_id=c.id
                   WHERE c.id=p_contract AND c.employer_id=p_employer AND j.work_mode='OFFLINE' AND e.state='STARTED')
        THEN RAISE EXCEPTION 'OTP_NOT_ALLOWED'; END IF;
    INSERT INTO otp VALUES(p_contract,sha256(convert_to(v,'UTF8')),clock_timestamp()+interval '10 minutes')
    ON CONFLICT (contract_id) DO UPDATE SET code_hash=excluded.code_hash,expires_at=excluded.expires_at,attempts=0;
    RETURN v;
END $$;
CREATE OR REPLACE FUNCTION tb.use_otp(p_key uuid,p_worker uuid,p_contract uuid,p_code text) RETURNS boolean
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE o otp;
BEGIN
    IF NOT EXISTS (SELECT FROM contract WHERE id=p_contract AND worker_id=p_worker) THEN RETURN false; END IF;
    SELECT * INTO o FROM otp WHERE contract_id=p_contract FOR UPDATE;
    IF EXISTS (SELECT FROM command WHERE request_id=p_key AND contract_id=p_contract
               AND actor_id=p_worker AND action='SUBMIT') THEN RETURN true; END IF;
    IF o.contract_id IS NULL OR o.attempts>=5 OR o.expires_at<clock_timestamp() THEN RETURN false; END IF;
    -- IS DISTINCT FROM chứ không phải <>: so với NULL bằng <> ra NULL, IF bỏ qua và mã rỗng thành đúng.
    IF o.code_hash IS DISTINCT FROM sha256(convert_to(p_code,'UTF8')) THEN
        UPDATE otp SET attempts=attempts+1 WHERE contract_id=p_contract; RETURN false; END IF;
    INSERT INTO otp_use VALUES(p_contract);
    PERFORM progress(p_key,p_worker,p_contract,'SUBMIT',p_key);
    DELETE FROM otp WHERE contract_id=p_contract;
    RETURN true;
END $$;

-- 4. Gửi lại cùng khóa nhưng đổi tệp, đổi lý do thì báo lỗi, không lặng lẽ bỏ nội dung mới.
CREATE OR REPLACE FUNCTION tb.submit_file(p_key uuid,p_worker uuid,p_contract uuid,p_data bytea) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    INSERT INTO evidence_file VALUES(p_key,p_contract,sha256(p_data),p_data) ON CONFLICT DO NOTHING;
    IF NOT EXISTS (SELECT FROM evidence_file WHERE id=p_key AND sha256=sha256(p_data))
        THEN RAISE EXCEPTION 'IDEMPOTENCY_CONFLICT'; END IF;
    PERFORM progress(p_key,p_worker,p_contract,'SUBMIT',p_key);
END $$;
-- Tố cáo và tranh chấp là hai đơn riêng, nên lý do tranh chấp không bị đơn tố cáo cũ che mất.
ALTER TABLE tb.report ADD COLUMN kind text NOT NULL DEFAULT 'REPORT' CHECK (kind IN ('REPORT','DISPUTE')),
    DROP CONSTRAINT report_pkey, ADD PRIMARY KEY (contract_id,reporter_id,kind);
CREATE OR REPLACE FUNCTION tb.open_dispute(p_key uuid,p_actor uuid,p_contract uuid,p_reason text) RETURNS uuid
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    PERFORM progress(p_key,p_actor,p_contract,'DISPUTE',p_key);
    INSERT INTO report(contract_id,reporter_id,reason,kind) VALUES(p_contract,p_actor,p_reason,'DISPUTE')
        ON CONFLICT DO NOTHING;
    IF NOT EXISTS (SELECT FROM report WHERE contract_id=p_contract AND reporter_id=p_actor
                   AND kind='DISPUTE' AND reason=p_reason)
        THEN RAISE EXCEPTION 'IDEMPOTENCY_CONFLICT'; END IF;
    RETURN p_contract;
END $$;
DO $$ DECLARE old text; new text; BEGIN
    old := pg_get_functiondef('tb.admin_resolve(uuid,uuid,uuid,bigint,text)'::regprocedure);
    new := replace(old,'VALUES(p_contract,p_admin,p_reason,p_award);','VALUES(p_contract,p_admin,p_reason,p_award)
        ON CONFLICT DO NOTHING;
    IF NOT EXISTS (SELECT FROM ruling WHERE contract_id=p_contract AND reason=p_reason)
        THEN RAISE EXCEPTION ''IDEMPOTENCY_CONFLICT''; END IF;');
    IF new=old THEN RAISE EXCEPTION 'RESOLVE_PATCH_FAILED'; END IF;
    EXECUTE new;
END $$;

-- 5. Bảng ký quỹ thêm điều khoản và mã băm. Chưa chốt thì tính từ tin đăng.
CREATE OR REPLACE VIEW tb.escrow_board AS
SELECT s.id AS submission_id,c.id AS contract_id,j.id AS job_id,j.title,j.required_level,
       j.employer_id,s.worker_id,pe.display_name AS employer_name,pw.display_name AS worker_name,
       coalesce(c.amount,tb.agreed_price(j.id,s.worker_id)) AS amount,
       coalesce(e.state,CASE WHEN j.open THEN 'READY' ELSE 'CLOSED' END) AS state,
       -- Chỉ hiện giờ tự giải ngân khi có bằng chứng, giống tb.release_due.
       CASE WHEN tb.has_evidence(c.id) THEN e.submitted_at END AS submitted_at,
       coalesce(e.penalty_due,0) AS penalty_due,
       p.reserved_bps,p.started_bps,p.submitted_bps,s.submitted_at AS applied_at,
       coalesce(e.penalty_paid,0) AS penalty_paid,j.work_mode='OFFLINE' AS offline,
       coalesce(a.terms,tb.terms_of(s.id))::text AS terms,
       CASE WHEN c.id IS NULL THEN coalesce(a.hash,tb.terms_hash(tb.terms_of(s.id))) ELSE c.terms_hash END AS terms_hash
FROM tb.job_submission s
JOIN tb.job j ON j.id=s.job_id
JOIN tb.member_profile pe ON pe.member_id=j.employer_id
JOIN tb.member_profile pw ON pw.member_id=s.worker_id
LEFT JOIN tb.contract c ON c.job_id=j.id AND c.worker_id=s.worker_id
LEFT JOIN tb.escrow e ON e.contract_id=c.id
JOIN tb.fee_policy p ON p.version=coalesce(c.policy_version,(SELECT max(version) FROM tb.fee_policy))
LEFT JOIN tb.agreement a ON a.room_id=s.id
WHERE s.status='ACCEPTED';

REVOKE ALL ON FUNCTION tb.terms_of(uuid),tb.terms_hash(jsonb),tb.sign_terms(uuid),
    tb.hold(uuid,uuid,uuid,uuid,text),tb.verified_job(bytea,uuid,uuid,uuid,uuid,text) FROM PUBLIC;
