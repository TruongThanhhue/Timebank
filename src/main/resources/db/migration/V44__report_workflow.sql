INSERT INTO tb.schema_version VALUES (44);

-- F08. Giữ khóa nghiệp vụ V32 cho các lời gọi từ ví, kể cả gửi lại cùng khóa.
ALTER TABLE tb.report DROP CONSTRAINT report_pkey,
    ADD COLUMN id uuid DEFAULT gen_random_uuid() PRIMARY KEY,
    ADD UNIQUE(contract_id,reporter_id,kind);
ALTER TABLE tb.report ALTER COLUMN contract_id DROP NOT NULL,
    ADD COLUMN target_id uuid REFERENCES tb.member,
    ADD COLUMN booking_id uuid REFERENCES tb.booking,
    ADD COLUMN job_id uuid REFERENCES tb.job,
    ADD COLUMN category text NOT NULL DEFAULT 'OTHER'
        CHECK(category IN ('NO_SHOW','HARASSMENT','FRAUD','PAYMENT_DISPUTE','MISREPRESENTATION','OTHER')),
    ADD COLUMN status text NOT NULL DEFAULT 'SUBMITTED'
        CHECK(status IN ('SUBMITTED','UNDER_REVIEW','NEED_MORE_INFO','RESOLVED','REJECTED','WITHDRAWN')),
    ADD COLUMN reviewer_id uuid REFERENCES tb.member,
    ADD COLUMN revision integer NOT NULL DEFAULT 0,
    ADD COLUMN updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    ADD CHECK (num_nonnulls(contract_id,booking_id,job_id)<=1),
    ADD CHECK (kind='REPORT' OR contract_id IS NOT NULL),
    ADD CHECK (target_id<>reporter_id AND reviewer_id NOT IN (reporter_id,target_id));

UPDATE tb.report r SET target_id=CASE WHEN r.reporter_id=c.employer_id THEN c.worker_id ELSE c.employer_id END,
    category=CASE WHEN kind='DISPUTE' THEN 'PAYMENT_DISPUTE' ELSE 'OTHER' END,updated_at=r.created_at
    FROM tb.contract c WHERE c.id=r.contract_id;
ALTER TABLE tb.report ALTER COLUMN target_id SET NOT NULL;
CREATE INDEX report_owner ON tb.report(reporter_id,created_at DESC);
CREATE INDEX report_queue ON tb.report(status,updated_at DESC);
CREATE UNIQUE INDEX report_active ON tb.report(reporter_id,
    (CASE WHEN booking_id IS NOT NULL THEN 'booking' WHEN job_id IS NOT NULL THEN 'job' ELSE 'member' END),
    coalesce(booking_id,job_id,target_id))
    WHERE contract_id IS NULL AND status IN ('SUBMITTED','UNDER_REVIEW','NEED_MORE_INFO');

CREATE TABLE tb.report_event (
    report_id uuid NOT NULL REFERENCES tb.report, revision integer NOT NULL,
    actor_id uuid NOT NULL REFERENCES tb.member, previous text, status text NOT NULL,
    note text NOT NULL, created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY(report_id,revision));
CREATE TRIGGER report_event_fixed BEFORE UPDATE OR DELETE ON tb.report_event
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();
CREATE TABLE tb.report_image (
    report_id uuid NOT NULL, revision integer NOT NULL, nonce bytea NOT NULL CHECK(length(nonce)=12),
    content bytea NOT NULL CHECK(length(content) BETWEEN 17 AND 5242896),
    PRIMARY KEY(report_id,revision),
    FOREIGN KEY(report_id,revision) REFERENCES tb.report_event);
INSERT INTO tb.report_event(report_id,revision,actor_id,status,note,created_at)
    SELECT id,0,reporter_id,status,reason,created_at FROM tb.report;
UPDATE tb.report r SET reviewer_id=x.admin_id,status='RESOLVED',revision=1,updated_at=x.created_at
    FROM tb.ruling x WHERE x.contract_id=r.contract_id AND r.kind='DISPUTE';
INSERT INTO tb.report_event(report_id,revision,actor_id,previous,status,note,created_at)
    SELECT r.id,1,x.admin_id,'SUBMITTED',r.status,x.reason,x.created_at
    FROM tb.report r JOIN tb.ruling x ON x.contract_id=r.contract_id WHERE r.kind='DISPUTE';

-- Máy chủ xác định đối phương. Không tin mã người bị tố cáo do trình duyệt tự khai.
CREATE FUNCTION tb.report_subject() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    IF NEW.contract_id IS NOT NULL THEN
        SELECT CASE WHEN employer_id=NEW.reporter_id THEN worker_id ELSE employer_id END INTO NEW.target_id
            FROM contract WHERE id=NEW.contract_id AND NEW.reporter_id IN (employer_id,worker_id);
    ELSIF NEW.booking_id IS NOT NULL THEN
        SELECT CASE WHEN requester_id=NEW.reporter_id THEN recipient_id ELSE requester_id END INTO NEW.target_id
            FROM booking WHERE id=NEW.booking_id AND NEW.reporter_id IN (requester_id,recipient_id);
    ELSIF NEW.job_id IS NOT NULL THEN
        SELECT employer_id INTO NEW.target_id FROM job WHERE id=NEW.job_id;
    ELSIF NOT EXISTS (SELECT FROM account WHERE id=NEW.target_id AND active) THEN
        NEW.target_id:=NULL;
    END IF;
    IF NEW.target_id IS NULL THEN RAISE EXCEPTION 'UNKNOWN_SUBJECT' USING ERRCODE='F0801'; END IF;
    IF NEW.target_id=NEW.reporter_id THEN RAISE EXCEPTION 'SELF_REPORT' USING ERRCODE='F0802'; END IF;
    IF NEW.kind='DISPUTE' THEN
        NEW.category:='PAYMENT_DISPUTE';
    ELSE
        PERFORM pg_advisory_xact_lock(hashtextextended(NEW.reporter_id::text,808));
        IF (SELECT count(*) FROM report WHERE reporter_id=NEW.reporter_id AND kind='REPORT'
            AND created_at>clock_timestamp()-interval '24 hours')>=5 THEN
            RAISE EXCEPTION 'REPORT_LIMIT' USING ERRCODE='F0803';
        END IF;
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER report_target BEFORE INSERT ON tb.report FOR EACH ROW EXECUTE FUNCTION tb.report_subject();
CREATE FUNCTION tb.report_submitted() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    INSERT INTO report_event(report_id,revision,actor_id,status,note)
        VALUES(NEW.id,0,NEW.reporter_id,NEW.status,NEW.reason);
    RETURN NEW;
END $$;
CREATE TRIGGER report_created AFTER INSERT ON tb.report FOR EACH ROW EXECUTE FUNCTION tb.report_submitted();

-- Đồng bộ cả phán quyết do API ví cũ tạo. Chỉ đóng tranh chấp tài chính của hợp đồng.
CREATE FUNCTION tb.report_ruled() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE r report;
BEGIN
    FOR r IN SELECT * FROM report WHERE contract_id=NEW.contract_id AND kind='DISPUTE' FOR UPDATE LOOP
        IF r.reviewer_id IS NOT NULL AND r.reviewer_id<>NEW.admin_id OR r.status='NEED_MORE_INFO'
            THEN RAISE EXCEPTION 'CASE_BUSY'; END IF;
        UPDATE report SET status='RESOLVED',reviewer_id=NEW.admin_id,revision=revision+1,updated_at=NEW.created_at
            WHERE id=r.id;
        INSERT INTO report_event(report_id,revision,actor_id,previous,status,note)
            VALUES(r.id,r.revision+1,NEW.admin_id,r.status,'RESOLVED',NEW.reason);
        INSERT INTO notification(member_id,body) VALUES(r.reporter_id,'Đã phân xử tranh chấp '||left(r.id::text,8)||'.');
    END LOOP;
    RETURN NEW;
END $$;
CREATE TRIGGER report_ruling AFTER INSERT ON tb.ruling FOR EACH ROW EXECUTE FUNCTION tb.report_ruled();

-- Khóa hàng và so phiên bản để hai quản trị viên không thể cùng nhận/ra quyết định.
CREATE FUNCTION tb.change_report(p_id uuid,p_actor uuid,p_revision integer,p_action text,p_note text,p_award bigint)
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE r report; next_status text; owner_action boolean:=p_action IN ('WITHDRAW','SUPPLEMENT');
BEGIN
    SELECT * INTO r FROM report WHERE id=p_id FOR UPDATE;
    IF NOT FOUND THEN RAISE EXCEPTION 'UNKNOWN_CASE' USING ERRCODE='F0801'; END IF;
    IF owner_action THEN
        IF p_actor IS DISTINCT FROM r.reporter_id THEN RAISE EXCEPTION 'UNKNOWN_CASE' USING ERRCODE='F0801'; END IF;
    ELSIF p_actor IN (r.reporter_id,r.target_id) OR
        NOT EXISTS (SELECT FROM account WHERE id=p_actor AND active AND role='ADMIN') OR
        (r.reviewer_id IS NOT NULL AND r.reviewer_id<>p_actor) THEN
        RAISE EXCEPTION 'FORBIDDEN' USING ERRCODE='F0804';
    END IF;
    IF r.revision IS DISTINCT FROM p_revision THEN RAISE EXCEPTION 'STALE' USING ERRCODE='F0805'; END IF;
    IF p_action='CLAIM' AND r.status='SUBMITTED' THEN
        next_status:='UNDER_REVIEW'; p_note:='Quản trị viên đã tiếp nhận.';
    ELSIF p_action='WITHDRAW' AND r.status='SUBMITTED' AND r.kind='REPORT' THEN
        next_status:='WITHDRAWN'; p_note:='Người gửi đã rút đơn.';
    ELSIF p_action='SUPPLEMENT' AND r.status='NEED_MORE_INFO' THEN
        next_status:='UNDER_REVIEW';
    ELSIF r.status='UNDER_REVIEW' AND p_actor=r.reviewer_id THEN
        IF p_action='REQUEST_INFO' THEN next_status:='NEED_MORE_INFO';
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
REVOKE ALL ON FUNCTION tb.change_report(uuid,uuid,integer,text,text,bigint),tb.report_subject(),
    tb.report_submitted(),tb.report_ruled() FROM PUBLIC;
