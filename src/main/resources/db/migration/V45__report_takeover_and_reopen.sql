INSERT INTO tb.schema_version VALUES (45);

-- Nâng cấp V44 tại chỗ. Có cả bản thử nghiệm đã dùng chỉ mục riêng cho DISPUTE.
-- Không xóa hồ sơ, lịch sử, ảnh hoặc phán quyết. Ví vẫn gửi lại được cùng mã tranh chấp.
ALTER TABLE tb.report DROP CONSTRAINT IF EXISTS report_contract_id_reporter_id_kind_key;
DROP INDEX tb.report_active;
CREATE UNIQUE INDEX IF NOT EXISTS report_dispute ON tb.report(contract_id,reporter_id) WHERE kind='DISPUTE';
CREATE UNIQUE INDEX report_active ON tb.report(reporter_id,
    (CASE WHEN contract_id IS NOT NULL THEN 'contract' WHEN booking_id IS NOT NULL THEN 'booking'
          WHEN job_id IS NOT NULL THEN 'job' ELSE 'member' END),
    coalesce(contract_id,booking_id,job_id,target_id))
    WHERE kind='REPORT' AND status IN ('SUBMITTED','UNDER_REVIEW','NEED_MORE_INFO');

-- Đơn mới, hoặc người đang giữ đơn không còn là quản trị viên, hoặc 48 giờ không ai động tới thì quản trị viên khác được nhận.
-- Thiếu luật này, người giữ đơn nghỉ là tiền ký quỹ bị đóng băng mãi.
CREATE OR REPLACE FUNCTION tb.can_claim(r tb.report) RETURNS boolean
LANGUAGE sql STABLE SET search_path=pg_catalog,tb,pg_temp AS $$
    SELECT r.status='SUBMITTED' OR r.status IN ('UNDER_REVIEW','NEED_MORE_INFO') AND (
        r.updated_at<clock_timestamp()-interval '48 hours'
        OR NOT EXISTS (SELECT FROM account WHERE id=r.reviewer_id AND active AND role='ADMIN'))
$$;

-- Đồng bộ cả phán quyết do API ví cũ tạo. Chỉ đóng tranh chấp tài chính của hợp đồng.
CREATE OR REPLACE FUNCTION tb.report_ruled() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE r report;
BEGIN
    FOR r IN SELECT * FROM report WHERE contract_id=NEW.contract_id AND kind='DISPUTE' FOR UPDATE LOOP
        IF r.reviewer_id<>NEW.admin_id AND NOT can_claim(r) THEN RAISE EXCEPTION 'CASE_BUSY'; END IF;
        UPDATE report SET status='RESOLVED',reviewer_id=NEW.admin_id,revision=revision+1,updated_at=NEW.created_at
            WHERE id=r.id;
        INSERT INTO report_event(report_id,revision,actor_id,previous,status,note)
            VALUES(r.id,r.revision+1,NEW.admin_id,r.status,'RESOLVED',NEW.reason);
        INSERT INTO notification(member_id,body)
            SELECT member,'Đã phân xử tranh chấp '||left(r.id::text,8)||'. Người làm nhận '||NEW.award||' TimeCoin.'
            FROM unnest(ARRAY[r.reporter_id,r.target_id]) member;
    END LOOP;
    RETURN NEW;
END $$;

-- Khóa hàng và so phiên bản để hai quản trị viên không thể cùng nhận/ra quyết định.
CREATE OR REPLACE FUNCTION tb.change_report(p_id uuid,p_actor uuid,p_revision integer,p_action text,p_note text,p_award bigint)
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE r report; next_status text; owner_action boolean:=p_action IN ('WITHDRAW','SUPPLEMENT');
BEGIN
    -- Khóa ký quỹ trước, khóa đơn sau, cùng thứ tự với tb.admin_resolve để hai đường phân xử không chờ nhau.
    PERFORM FROM escrow e JOIN report x USING(contract_id) WHERE x.id=p_id AND x.kind='DISPUTE' FOR UPDATE OF e;
    SELECT * INTO r FROM report WHERE id=p_id FOR UPDATE;
    IF NOT FOUND THEN RAISE EXCEPTION 'UNKNOWN_CASE' USING ERRCODE='F0801'; END IF;
    IF owner_action THEN
        IF p_actor IS DISTINCT FROM r.reporter_id THEN RAISE EXCEPTION 'UNKNOWN_CASE' USING ERRCODE='F0801'; END IF;
    ELSIF p_actor IN (r.reporter_id,r.target_id) OR
        NOT EXISTS (SELECT FROM account WHERE id=p_actor AND active AND role='ADMIN') OR
        (r.reviewer_id<>p_actor AND NOT (p_action='CLAIM' AND can_claim(r))) THEN
        RAISE EXCEPTION 'FORBIDDEN' USING ERRCODE='F0804';
    END IF;
    IF r.revision IS DISTINCT FROM p_revision THEN RAISE EXCEPTION 'STALE' USING ERRCODE='F0805'; END IF;
    IF p_action='CLAIM' AND r.reviewer_id IS DISTINCT FROM p_actor AND can_claim(r) THEN
        -- Nhận thay thì giữ nguyên trạng thái, nên người gửi vẫn bổ sung được.
        next_status:=CASE r.status WHEN 'SUBMITTED' THEN 'UNDER_REVIEW' ELSE r.status END;
        p_note:='Quản trị viên đã tiếp nhận.';
    ELSIF p_action='WITHDRAW' AND r.status='SUBMITTED' AND r.kind='REPORT' THEN
        next_status:='WITHDRAWN'; p_note:='Người gửi đã rút đơn.';
    ELSIF p_action='SUPPLEMENT' AND r.status='NEED_MORE_INFO' THEN
        next_status:='UNDER_REVIEW';
    ELSIF r.status IN ('UNDER_REVIEW','NEED_MORE_INFO') AND p_actor=r.reviewer_id THEN
        -- Người gửi không bổ sung thì vẫn kết luận được, nếu không tiền ký quỹ bị đóng băng mãi.
        IF p_action='REQUEST_INFO' AND r.status='UNDER_REVIEW' THEN next_status:='NEED_MORE_INFO';
        ELSIF p_action='REJECT' AND r.kind='REPORT' THEN next_status:='REJECTED';
        ELSIF p_action='RESOLVE' THEN next_status:='RESOLVED';
        END IF;
    END IF;
    IF next_status IS NULL THEN RAISE EXCEPTION 'INVALID_STEP' USING ERRCODE='F0805'; END IF;
    IF p_note IS NULL OR length(btrim(p_note)) NOT BETWEEN 10 AND 1000 THEN
        RAISE EXCEPTION 'INVALID_NOTE' USING ERRCODE='F0806';
    END IF;
    IF r.kind='DISPUTE' AND next_status='RESOLVED' THEN
        IF p_award IS NULL OR p_award NOT BETWEEN 0 AND (SELECT amount FROM contract WHERE id=r.contract_id)
            THEN RAISE EXCEPTION 'INVALID_AWARD' USING ERRCODE='F0807'; END IF;
        PERFORM admin_resolve(gen_random_uuid(),p_actor,r.contract_id,p_award,p_note);
        RETURN;
    END IF;
    IF p_award IS NOT NULL THEN RAISE EXCEPTION 'UNEXPECTED_AWARD' USING ERRCODE='F0807'; END IF;
    UPDATE report SET status=next_status,revision=revision+1,updated_at=clock_timestamp(),
        reviewer_id=CASE WHEN p_action='CLAIM' THEN p_actor ELSE reviewer_id END WHERE id=r.id;
    INSERT INTO report_event(report_id,revision,actor_id,previous,status,note)
        VALUES(r.id,r.revision+1,p_actor,r.status,next_status,p_note);
    IF NOT owner_action THEN
        INSERT INTO notification(member_id,body) VALUES(r.reporter_id,'Đơn '||left(r.id::text,8)||' '||
            CASE next_status WHEN 'NEED_MORE_INFO' THEN 'cần bổ sung thông tin.'
            WHEN 'UNDER_REVIEW' THEN 'đã được tiếp nhận.' WHEN 'REJECTED' THEN 'đã bị từ chối.'
            ELSE 'đã được xử lý.' END);
    END IF;
END $$;
REVOKE ALL ON FUNCTION tb.can_claim(tb.report),tb.report_ruled(),
    tb.change_report(uuid,uuid,integer,text,text,bigint) FROM PUBLIC;
