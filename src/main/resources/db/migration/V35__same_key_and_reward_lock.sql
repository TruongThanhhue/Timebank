-- Sửa theo bản nghiệm thu V34.

-- 1. Hai yêu cầu cùng khóa phải nhận cùng kết quả, kể cả khi yêu cầu sau phải chờ qua giờ bắt đầu.
-- Khóa theo mã yêu cầu trước (giống tb.claim) rồi mới hỏi lệnh đã có chưa.
CREATE OR REPLACE FUNCTION tb.hold(p_key uuid,p_employer uuid,p_job uuid,p_worker uuid,p_seen text) RETURNS uuid
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE
    v_retry boolean;
    v_contract uuid;
    v_start timestamptz;
    v_end timestamptz;
BEGIN
    PERFORM pg_advisory_xact_lock(hashtextextended(p_key::text,0));
    v_retry := EXISTS (SELECT FROM command WHERE request_id=p_key);
    v_contract := hold(p_key,p_employer,p_job,p_worker); -- vẫn kiểm tra đúng người, đúng tham số khi gửi lại
    IF (SELECT terms_hash FROM contract WHERE id=v_contract) IS DISTINCT FROM p_seen THEN
        IF v_retry THEN RAISE EXCEPTION 'IDEMPOTENCY_CONFLICT'; END IF; -- tiền đã giữ, không được báo "chưa trừ tiền"
        RAISE EXCEPTION 'TERMS_CHANGED';
    END IF;
    -- Gửi lại thì lịch đã giữ từ lần đầu. Không có điều khoản là đơn cũ không có phòng chat.
    IF v_retry OR p_seen IS NULL THEN RETURN v_contract; END IF;

    SELECT m.starts_at,m.starts_at+m.hours*interval '1 hour' INTO v_start,v_end
    FROM negotiation_message m JOIN job_submission s ON s.id=m.room_id
    WHERE s.job_id=p_job AND s.worker_id=p_worker AND m.status='ACCEPTED';
    IF v_start IS NULL THEN RAISE EXCEPTION 'SLOT_REQUIRED'; END IF;
    PERFORM scheduling_lock(p_employer,p_worker); -- cùng khóa với F04, nên hai lệnh trùng giờ phải xếp hàng
    IF v_start<=clock_timestamp() THEN RAISE EXCEPTION 'SLOT_PAST'; END IF; -- xét sau khi chờ khóa xong
    IF is_busy(p_employer,v_start,v_end,v_contract) OR is_busy(p_worker,v_start,v_end,v_contract)
        THEN RAISE EXCEPTION 'SLOT_TAKEN'; END IF;
    INSERT INTO job_schedule(job_id,starts_at,ends_at) VALUES(p_job,v_start,v_end)
        ON CONFLICT (job_id) DO UPDATE SET starts_at=excluded.starts_at,ends_at=excluded.ends_at;
    RETURN v_contract;
END $$;

-- 2. Đảo đổi quà khóa dòng quà trước ví quỹ, cùng chiều với tb.redeem: ví thành viên, quà, ví quỹ.
DO $$ DECLARE old text; new text; BEGIN
    old := pg_get_functiondef('tb.reverse_command(uuid,uuid,uuid,text)'::regprocedure);
    new := replace(old,'    INSERT INTO command(request_id,action,actor_id,arguments)',
        '    IF o.action=''REDEEM'' THEN PERFORM FROM reward WHERE id=(o.arguments->>''reward'')::uuid FOR UPDATE; END IF;
    INSERT INTO command(request_id,action,actor_id,arguments)');
    IF new=old THEN RAISE EXCEPTION 'REVERSE_PATCH_FAILED'; END IF;
    EXECUTE new;
END $$;
