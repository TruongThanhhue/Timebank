-- Giữ lịch cùng lúc ký quỹ: hợp đồng, lịch và tiền nằm trong một giao dịch.

-- 1. Đề xuất đã có giờ bắt đầu từ V27. Giờ kết thúc = bắt đầu + số giờ. Để trống thì phải chốt lại.

-- 2. Chưa ký quỹ thì hai bên được chốt lại, nên một phòng có nhiều phiên bản. Bản mới nhất có hiệu lực.
ALTER TABLE tb.agreement DROP CONSTRAINT agreement_pkey,
    ADD COLUMN id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY;
CREATE INDEX agreement_versions ON tb.agreement(room_id,id DESC);
CREATE OR REPLACE FUNCTION tb.terms_of(p_room uuid) RETURNS jsonb
LANGUAGE sql STABLE SET search_path = pg_catalog,tb,pg_temp AS $$
    SELECT jsonb_strip_nulls(jsonb_build_object('Mã đơn',s.id,'Việc',j.title,'Mô tả',j.description,
        'Kỹ năng',j.skill_code,'Cấp tối thiểu',j.required_level,'Hình thức',j.work_mode,
        'Số giờ',m.hours,'Giá',agreed_price(j.id,s.worker_id),'Đề xuất số',m.id,
        'Bắt đầu',to_char(m.starts_at AT TIME ZONE 'Asia/Ho_Chi_Minh','HH24:MI DD/MM/YYYY'),
        'Kết thúc',to_char((m.starts_at+m.hours*interval '1 hour') AT TIME ZONE 'Asia/Ho_Chi_Minh','HH24:MI DD/MM/YYYY')))
    FROM job_submission s JOIN job j ON j.id=s.job_id
    LEFT JOIN negotiation_message m ON m.room_id=s.id AND m.status='ACCEPTED' WHERE s.id=p_room
$$;
CREATE OR REPLACE FUNCTION tb.sign_terms(p_room uuid) RETURNS text
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    INSERT INTO agreement(room_id,terms,hash) SELECT p_room,t,terms_hash(t) FROM terms_of(p_room) t
        WHERE t IS NOT NULL ON CONFLICT (hash) DO NOTHING;
    RETURN (SELECT hash FROM agreement WHERE room_id=p_room ORDER BY id DESC LIMIT 1);
END $$;
DO $$ DECLARE old text; new text; BEGIN
    old := pg_get_functiondef('tb.hold(uuid,uuid,uuid,uuid)'::regprocedure);
    new := replace(old,'(SELECT sign_terms(id) FROM job_submission WHERE job_id=j.id AND worker_id=p_worker)',
        '(SELECT coalesce((SELECT hash FROM agreement WHERE room_id=s.id ORDER BY id DESC LIMIT 1),sign_terms(s.id))
                FROM job_submission s WHERE s.job_id=j.id AND s.worker_id=p_worker)');
    IF new=old THEN RAISE EXCEPTION 'HOLD_PATCH_FAILED'; END IF;
    EXECUTE new;
END $$;

-- 3. Người này có bận trong khung giờ không: hợp đồng đang mở, lịch hẹn F04, giờ tự đánh dấu bận.
CREATE FUNCTION tb.is_busy(p_member uuid,p_start timestamptz,p_end timestamptz,p_except uuid) RETURNS boolean
LANGUAGE sql STABLE SET search_path = pg_catalog,tb,pg_temp AS $$
    SELECT EXISTS (SELECT FROM contract c JOIN escrow e ON e.contract_id=c.id JOIN job_schedule s ON s.job_id=c.job_id
                   WHERE p_member IN (c.employer_id,c.worker_id) AND e.closed_at IS NULL AND c.id<>p_except
                     AND s.starts_at<p_end AND s.ends_at>p_start)
        OR EXISTS (SELECT FROM booking WHERE p_member IN (requester_id,recipient_id)
                   AND status IN ('CONFIRMED','RESCHEDULE_PENDING') AND starts_at<p_end AND ends_at>p_start)
        OR EXISTS (SELECT FROM availability WHERE member_id=p_member AND busy AND starts_at<p_end AND ends_at>p_start)
$$;

-- 4. Lỗi ở bất kỳ bước nào thì cả hàm được hoàn tác: không hợp đồng, không lịch, không trừ tiền.
CREATE OR REPLACE FUNCTION tb.hold(p_key uuid,p_employer uuid,p_job uuid,p_worker uuid,p_seen text) RETURNS uuid
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE
    v_retry boolean := EXISTS (SELECT FROM command WHERE request_id=p_key);
    v_contract uuid := hold(p_key,p_employer,p_job,p_worker);
    v_start timestamptz;
    v_end timestamptz;
BEGIN
    IF (SELECT terms_hash FROM contract WHERE id=v_contract) IS DISTINCT FROM p_seen
        THEN RAISE EXCEPTION 'TERMS_CHANGED'; END IF;
    -- Gửi lại thì lịch đã giữ từ lần đầu. Không có điều khoản là đơn cũ không có phòng chat.
    IF v_retry OR p_seen IS NULL THEN RETURN v_contract; END IF;

    SELECT m.starts_at,m.starts_at+m.hours*interval '1 hour' INTO v_start,v_end
    FROM negotiation_message m JOIN job_submission s ON s.id=m.room_id
    WHERE s.job_id=p_job AND s.worker_id=p_worker AND m.status='ACCEPTED';
    IF v_start IS NULL THEN RAISE EXCEPTION 'SLOT_REQUIRED'; END IF;
    IF v_start<=clock_timestamp() THEN RAISE EXCEPTION 'SLOT_PAST'; END IF;
    PERFORM scheduling_lock(p_employer,p_worker); -- cùng khóa với F04, nên hai lệnh trùng giờ phải xếp hàng
    IF is_busy(p_employer,v_start,v_end,v_contract) OR is_busy(p_worker,v_start,v_end,v_contract)
        THEN RAISE EXCEPTION 'SLOT_TAKEN'; END IF;
    INSERT INTO job_schedule(job_id,starts_at,ends_at) VALUES(p_job,v_start,v_end)
        ON CONFLICT (job_id) DO UPDATE SET starts_at=excluded.starts_at,ends_at=excluded.ends_at;
    RETURN v_contract;
END $$;

-- 5. Bảng ký quỹ như V32, chỉ khác dòng cuối: lấy phiên bản thỏa thuận mới nhất.
CREATE OR REPLACE VIEW tb.escrow_board AS
SELECT s.id AS submission_id,c.id AS contract_id,j.id AS job_id,j.title,j.required_level,
       j.employer_id,s.worker_id,pe.display_name AS employer_name,pw.display_name AS worker_name,
       coalesce(c.amount,tb.agreed_price(j.id,s.worker_id)) AS amount,
       coalesce(e.state,CASE WHEN j.open THEN 'READY' ELSE 'CLOSED' END) AS state,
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
LEFT JOIN LATERAL (SELECT terms,hash FROM tb.agreement WHERE room_id=s.id ORDER BY id DESC LIMIT 1) a ON true
WHERE s.status='ACCEPTED';

REVOKE ALL ON FUNCTION tb.is_busy(uuid,timestamptz,timestamptz,uuid) FROM PUBLIC;
