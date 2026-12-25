-- V37. Sửa theo báo cáo lỗi V36 và chốt luật F13. Mỗi hàm được viết lại đủ để đọc một chỗ là hiểu.

-- 1. Hợp đồng có được tự giải ngân không: có bằng chứng thật, và bài nộp không sớm hơn giờ hẹn.
--    Điều khoản có giờ mà mất dòng lịch là dữ liệu hỏng: chờ người thuê duyệt, không tự trả tiền.
--    Hợp đồng cũ chưa từng hẹn giờ thì vẫn tự giải ngân như trước.
CREATE FUNCTION tb.can_auto_release(p_contract uuid) RETURNS boolean
LANGUAGE sql STABLE SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
    SELECT has_evidence(c.id) AND CASE
        WHEN s.job_id IS NOT NULL THEN e.submitted_at >= s.starts_at
        ELSE NOT EXISTS (SELECT FROM agreement a WHERE a.hash=c.terms_hash AND a.terms ? 'Bắt đầu') END
    FROM contract c JOIN escrow e ON e.contract_id=c.id LEFT JOIN job_schedule s ON s.job_id=c.job_id
    WHERE c.id=p_contract
$$;

-- 2. Bắt đầu, nộp, tranh chấp. START chỉ được trong khung giờ đã chốt [bắt đầu, kết thúc).
CREATE OR REPLACE FUNCTION tb.progress(p_key uuid,p_actor uuid,p_contract uuid,p_action text,p_evidence uuid DEFAULT NULL)
RETURNS uuid LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE
    c contract%ROWTYPE;
    e escrow%ROWTYPE;
    s job_schedule%ROWTYPE;
BEGIN
    IF p_action IS NULL OR p_action NOT IN ('START','SUBMIT','DISPUTE')
       OR ((p_action='START') <> (p_evidence IS NULL))
    THEN RAISE EXCEPTION 'INVALID_PROGRESS'; END IF;
    IF claim(p_key,p_contract,p_action,p_actor,jsonb_build_array(p_evidence)) IS NOT NULL
        THEN RETURN p_contract; END IF;              -- gửi lại cùng khóa: trả kết quả cũ
    SELECT * INTO STRICT c FROM contract WHERE id=p_contract;
    SELECT * INTO STRICT e FROM escrow WHERE contract_id=p_contract FOR UPDATE;
    IF p_actor NOT IN (c.worker_id,c.employer_id) OR (p_action<>'DISPUTE' AND p_actor<>c.worker_id)
        THEN RAISE EXCEPTION 'FORBIDDEN'; END IF;
    IF p_action='START' AND e.state='HELD' THEN
        SELECT * INTO s FROM job_schedule WHERE job_id=c.job_id;
        IF s.job_id IS NULL AND EXISTS (SELECT FROM agreement WHERE hash=c.terms_hash AND terms ? 'Bắt đầu')
            THEN RAISE EXCEPTION 'SLOT_REQUIRED'; END IF; -- có giờ trong điều khoản mà mất lịch
        IF s.starts_at > clock_timestamp() THEN RAISE EXCEPTION 'TOO_EARLY'; END IF;
        IF s.ends_at <= clock_timestamp() THEN RAISE EXCEPTION 'SLOT_OVER'; END IF;
        UPDATE escrow SET state='STARTED',started_at=clock_timestamp() WHERE contract_id=p_contract;
    ELSIF p_action='SUBMIT' AND e.state='STARTED' THEN
        IF NOT has_evidence(p_contract) THEN RAISE EXCEPTION 'EVIDENCE_REQUIRED'; END IF;
        UPDATE escrow SET state='SUBMITTED',submitted_at=clock_timestamp(),evidence_id=p_evidence
            WHERE contract_id=p_contract;
    ELSIF p_action='DISPUTE' AND e.state IN ('HELD','STARTED','SUBMITTED') THEN
        UPDATE escrow SET state='FROZEN',disputed_at=clock_timestamp() WHERE contract_id=p_contract;
    ELSE RAISE EXCEPTION 'INVALID_PROGRESS'; END IF;
    RETURN p_contract;
END $$;

-- 3. Đã bắt đầu thì người thuê không tự hủy được, phải mở tranh chấp. Người làm vẫn hủy được và chịu phạt.
--    KHÓA theo mã hợp đồng trước, ĐỌC trạng thái sau (cùng thứ tự với tb.settle). Không lọc state ngay trong câu khóa:
--    lúc người làm vừa bấm Bắt đầu mà chưa commit, câu lọc vẫn thấy HELD, bỏ qua dòng đó, không chờ và để lọt lệnh hủy.
CREATE OR REPLACE FUNCTION tb.finish(p_key uuid,p_actor uuid,p_contract uuid,p_action text)
RETURNS uuid LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE v_state text;
BEGIN
    IF p_action IS NULL OR p_action NOT IN ('ACCEPT','CANCEL','REFUND')
        THEN RAISE EXCEPTION 'FORBIDDEN'; END IF;
    SELECT state INTO v_state FROM escrow WHERE contract_id=p_contract FOR UPDATE;
    IF p_action='CANCEL' AND v_state='STARTED'
       AND EXISTS (SELECT FROM contract WHERE id=p_contract AND employer_id=p_actor)
        THEN RAISE EXCEPTION 'CANCEL_REQUIRES_DISPUTE'; END IF;
    RETURN settle(p_key,p_actor,p_contract,p_action,NULL,NULL);
END $$;

-- 4. Tự giải ngân: chỉ những hợp đồng qua được bước 1.
CREATE OR REPLACE FUNCTION tb.release_due() RETURNS SETOF uuid
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE v_id uuid;
BEGIN
    FOR v_id IN SELECT contract_id FROM escrow
        WHERE state='SUBMITTED' AND submitted_at<=clock_timestamp()-interval '48 hours'
          AND can_auto_release(contract_id)
        ORDER BY submitted_at LIMIT 1 FOR UPDATE SKIP LOCKED
    LOOP
        RETURN NEXT settle(gen_random_uuid(),NULL,v_id,'AUTO_RELEASE',NULL,NULL);
    END LOOP;
END $$;

-- 5. Báo cho hai bên khi có kết quả nộp, khi đóng băng và khi tự giải ngân.
CREATE FUNCTION tb.notify_escrow() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE c contract%ROWTYPE; t text; v_due text;
BEGIN
    SELECT * INTO c FROM contract WHERE id=NEW.contract_id;
    t := '"' || (SELECT title FROM job WHERE id=c.job_id) || '"';
    IF NEW.state='SUBMITTED' THEN
        IF can_auto_release(c.id) THEN -- để NULL nếu khoản này phải duyệt tay
            v_due := to_char((NEW.submitted_at+interval '48 hours') AT TIME ZONE 'Asia/Ho_Chi_Minh','HH24:MI DD/MM/YYYY');
        END IF;
        INSERT INTO notification(member_id,body)
            VALUES(c.employer_id,'Người làm đã nộp kết quả việc '||t||'. '||coalesce(
                      'Hãy xem trước '||v_due||', quá hạn sẽ tự giải ngân.','Khoản này cần bạn duyệt, không tự giải ngân.')),
                  (c.worker_id,'Bạn đã nộp kết quả việc '||t||'. '||coalesce(
                      'Người thuê duyệt trước '||v_due||', quá hạn sẽ tự giải ngân.','Khoản này chờ người thuê duyệt, không tự giải ngân.'));
    ELSIF NEW.state='FROZEN' THEN
        INSERT INTO notification(member_id,body)
            VALUES(c.employer_id,'Việc '||t||' đang tranh chấp, tiền bị đóng băng chờ quản trị viên.'),
                  (c.worker_id,'Việc '||t||' đang tranh chấp, tiền bị đóng băng chờ quản trị viên.');
    ELSIF NEW.state='RELEASED' AND EXISTS (SELECT FROM command WHERE contract_id=c.id AND action='AUTO_RELEASE') THEN
        INSERT INTO notification(member_id,body)
            VALUES(c.employer_id,'Việc '||t||' đã tự giải ngân vì quá 48 giờ không duyệt.'),
                  (c.worker_id,'Việc '||t||' đã tự giải ngân, tiền công đã vào ví.');
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER notify_escrow AFTER UPDATE OF state ON tb.escrow
    FOR EACH ROW WHEN (NEW.state IS DISTINCT FROM OLD.state) EXECUTE FUNCTION tb.notify_escrow();

-- 6. F04: người này có ca làm đã ký quỹ, chưa đóng, giao với khoảng giờ này không. Hai khung nối tiếp không tính.
CREATE FUNCTION tb.contract_busy(p_member uuid,p_start timestamptz,p_end timestamptz) RETURNS boolean
LANGUAGE sql STABLE SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
    SELECT EXISTS (SELECT FROM contract c JOIN escrow e ON e.contract_id=c.id JOIN job_schedule s ON s.job_id=c.job_id
                   WHERE p_member IN (c.employer_id,c.worker_id) AND e.closed_at IS NULL
                     AND s.starts_at<p_end AND s.ends_at>p_start)
$$;

-- 7. Bảng ký quỹ như V34, chỉ đổi dòng submitted_at: chỉ hiện giờ tự giải ngân khi bước 1 cho phép.
CREATE OR REPLACE VIEW tb.escrow_board AS
SELECT s.id AS submission_id,c.id AS contract_id,j.id AS job_id,j.title,j.required_level,
       j.employer_id,s.worker_id,pe.display_name AS employer_name,pw.display_name AS worker_name,
       coalesce(c.amount,tb.agreed_price(j.id,s.worker_id)) AS amount,
       coalesce(e.state,CASE WHEN j.open THEN 'READY' ELSE 'CLOSED' END) AS state,
       CASE WHEN tb.can_auto_release(c.id) THEN e.submitted_at END AS submitted_at,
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

REVOKE ALL ON FUNCTION tb.can_auto_release(uuid),tb.notify_escrow(),
    tb.contract_busy(uuid,timestamptz,timestamptz) FROM PUBLIC;
