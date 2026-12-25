-- Sửa theo góp ý về F03, F06, F13. Ba luật mới của tiền nằm ở phần 1 và 2.

-- 1. Ký quỹ đúng giá người thuê đã thấy. Giá khác thì báo lỗi, cả giao dịch hoàn tác.
CREATE FUNCTION tb.hold(p_key uuid,p_employer uuid,p_job uuid,p_worker uuid,p_seen bigint) RETURNS uuid
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE v_contract uuid := hold(p_key,p_employer,p_job,p_worker);
BEGIN
    IF (SELECT amount FROM contract WHERE id=v_contract) IS DISTINCT FROM p_seen
        THEN RAISE EXCEPTION 'PRICE_CHANGED'; END IF;
    RETURN v_contract;
END $$;

-- Cổng F11 cho việc chuyên môn cũng chuyển tiếp giá đã thấy.
DO $$ DECLARE old text; new text; BEGIN
    old := pg_get_functiondef('tb.verified_job(bytea,uuid,uuid,uuid,uuid)'::regprocedure);
    new := replace(old,'p_employer uuid)','p_employer uuid, p_seen bigint)');
    new := replace(new,'hold(p_key,p_employer,p_job,p_worker)','hold(p_key,p_employer,p_job,p_worker,p_seen)');
    IF new NOT LIKE '%uuid, p_seen bigint)%' OR new NOT LIKE '%p_worker,p_seen)%'
        THEN RAISE EXCEPTION 'VERIFIED_JOB_PATCH_FAILED'; END IF;
    DROP FUNCTION tb.verified_job(bytea,uuid,uuid,uuid,uuid);
    EXECUTE new;
END $$;

-- 2. Chỉ nộp và tự giải ngân khi có bằng chứng thật: ONLINE cần tệp, OFFLINE cần mã OTP đã dùng.
CREATE TABLE tb.otp_use (
    contract_id uuid PRIMARY KEY REFERENCES tb.contract,
    used_at timestamptz NOT NULL DEFAULT clock_timestamp());
CREATE FUNCTION tb.has_evidence(p_contract uuid) RETURNS boolean
LANGUAGE sql STABLE SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
    SELECT CASE j.work_mode
        WHEN 'ONLINE' THEN EXISTS (SELECT FROM evidence_file WHERE contract_id=c.id)
        ELSE EXISTS (SELECT FROM otp_use WHERE contract_id=c.id) END
    FROM contract c JOIN job j ON j.id=c.job_id WHERE c.id=p_contract
$$;
-- Ghi bằng chứng trước rồi mới chuyển trạng thái. Chuyển lỗi thì bằng chứng cũng hoàn tác.
CREATE OR REPLACE FUNCTION tb.submit_file(p_key uuid,p_worker uuid,p_contract uuid,p_data bytea) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    INSERT INTO evidence_file VALUES(p_key,p_contract,sha256(p_data),p_data) ON CONFLICT DO NOTHING;
    PERFORM progress(p_key,p_worker,p_contract,'SUBMIT',p_key);
END $$;
DO $$ DECLARE old text; new text; BEGIN
    old := pg_get_functiondef('tb.use_otp(uuid,uuid,uuid,text)'::regprocedure);
    new := replace(old,'    PERFORM progress(','    INSERT INTO otp_use VALUES(p_contract) ON CONFLICT DO NOTHING;
    PERFORM progress(');
    IF new=old THEN RAISE EXCEPTION 'OTP_PATCH_FAILED'; END IF;
    EXECUTE new;

    old := pg_get_functiondef('tb.progress(uuid,uuid,uuid,text,uuid)'::regprocedure);
    new := replace(old,$sql$'SUBMIT' AND e.state='STARTED' THEN$sql$,$sql$'SUBMIT' AND e.state='STARTED' THEN
        IF NOT has_evidence(p_contract) THEN RAISE EXCEPTION 'EVIDENCE_REQUIRED'; END IF;$sql$);
    IF new=old THEN RAISE EXCEPTION 'PROGRESS_PATCH_FAILED'; END IF;
    EXECUTE new;

    -- Bản ghi cũ không có bằng chứng thì chờ người thuê duyệt hoặc tranh chấp, không tự trả tiền.
    old := pg_get_functiondef('tb.release_due()'::regprocedure);
    new := replace(old,$sql$interval '48 hours'$sql$,$sql$interval '48 hours' AND has_evidence(contract_id)$sql$);
    IF new=old THEN RAISE EXCEPTION 'RELEASE_PATCH_FAILED'; END IF;
    EXECUTE new;
END $$;

-- 3. Mở tranh chấp: đóng băng tiền và gửi lý do cho ADMIN trong cùng một giao dịch.
CREATE FUNCTION tb.open_dispute(p_key uuid,p_actor uuid,p_contract uuid,p_reason text) RETURNS uuid
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    PERFORM progress(p_key,p_actor,p_contract,'DISPUTE',p_key);
    INSERT INTO report(contract_id,reporter_id,reason) VALUES(p_contract,p_actor,p_reason) ON CONFLICT DO NOTHING;
    RETURN p_contract;
END $$;

-- 4. Bảng ký quỹ: tin đã đóng mà chưa ký quỹ là CLOSED, thêm số phạt đã thu và hình thức làm việc.
CREATE OR REPLACE VIEW tb.escrow_board AS
SELECT s.id AS submission_id,c.id AS contract_id,j.id AS job_id,j.title,j.required_level,
       j.employer_id,s.worker_id,pe.display_name AS employer_name,pw.display_name AS worker_name,
       coalesce(c.amount,tb.agreed_price(j.id,s.worker_id)) AS amount,
       coalesce(e.state,CASE WHEN j.open THEN 'READY' ELSE 'CLOSED' END) AS state,
       -- Chỉ hiện giờ tự giải ngân khi có bằng chứng, giống tb.release_due.
       CASE WHEN tb.has_evidence(c.id) THEN e.submitted_at END AS submitted_at,
       coalesce(e.penalty_due,0) AS penalty_due,
       p.reserved_bps,p.started_bps,p.submitted_bps,s.submitted_at AS applied_at,
       coalesce(e.penalty_paid,0) AS penalty_paid,j.work_mode='OFFLINE' AS offline
FROM tb.job_submission s
JOIN tb.job j ON j.id=s.job_id
JOIN tb.member_profile pe ON pe.member_id=j.employer_id
JOIN tb.member_profile pw ON pw.member_id=s.worker_id
LEFT JOIN tb.contract c ON c.job_id=j.id AND c.worker_id=s.worker_id
LEFT JOIN tb.escrow e ON e.contract_id=c.id
JOIN tb.fee_policy p ON p.version=coalesce(c.policy_version,(SELECT max(version) FROM tb.fee_policy))
WHERE s.status='ACCEPTED';

REVOKE ALL ON FUNCTION tb.hold(uuid,uuid,uuid,uuid,bigint),tb.verified_job(bytea,uuid,uuid,uuid,uuid,bigint),
    tb.has_evidence(uuid),tb.open_dispute(uuid,uuid,uuid,text) FROM PUBLIC;
-- App chỉ còn được gọi bản có kiểm tra giá.
REVOKE EXECUTE ON FUNCTION tb.hold(uuid,uuid,uuid,uuid) FROM tb_backend;
