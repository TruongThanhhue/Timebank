INSERT INTO tb.schema_version VALUES (49);

-- 1. Vị trí nơi làm việc. numeric(6,3) tự làm tròn còn 3 số lẻ (khoảng 110 m), không lưu đúng số nhà.
ALTER TABLE tb.job
    ADD COLUMN latitude numeric(6,3) CHECK (latitude BETWEEN -90 AND 90),
    ADD COLUMN longitude numeric(6,3) CHECK (longitude BETWEEN -180 AND 180),
    ADD CONSTRAINT job_place CHECK ((latitude IS NULL)=(longitude IS NULL) AND (latitude IS NULL OR work_mode='OFFLINE'));
CREATE INDEX job_nearby ON tb.job(latitude) WHERE open AND latitude IS NOT NULL;
CREATE OR REPLACE VIEW tb.job_board AS -- như V16, thêm hai cột cuối
SELECT j.id,j.employer_id,j.title,j.description,j.skill_code,k.label AS skill_name,j.work_mode,
    j.required_level,j.price,j.max_applicants,j.deadline,j.posted_at,j.revision,
    p.display_name AS owner_name,c.pending,c.total,
    CASE WHEN c.selected THEN 'FILLED' WHEN NOT j.open THEN 'CLOSED'
         WHEN j.deadline<=statement_timestamp() THEN 'EXPIRED'
         WHEN c.pending>=j.max_applicants THEN 'FULL' ELSE 'OPEN' END AS state,j.latitude,j.longitude
FROM tb.job j JOIN tb.skill k ON k.code=j.skill_code
JOIN tb.member_profile p ON p.member_id=j.employer_id
CROSS JOIN LATERAL (
    SELECT count(*) FILTER (WHERE status='SUBMITTED') AS pending,
        count(*) AS total, bool_or(status='ACCEPTED') AS selected
    FROM tb.job_submission WHERE job_id=j.id
) c WHERE j.deadline IS NOT NULL;

-- 2. Đổi email: email mới nằm chờ ở new_email tới khi chủ hộp thư mới bấm liên kết.
ALTER TABLE tb.account ADD COLUMN new_email varchar(254) CHECK (new_email=lower(new_email));
ALTER TABLE tb.password_reset_token DROP CONSTRAINT password_reset_token_kind_check,
    ADD CONSTRAINT password_reset_token_kind_check CHECK (kind IN ('RESET','VERIFY','EMAIL'));
-- Quà chào mừng: mỗi hộp thư một lần (V30) và mỗi tài khoản một lần, nên đổi email không nhận thêm coin.
CREATE OR REPLACE FUNCTION tb.confirm_email(p_member uuid) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE v_key uuid := gen_random_uuid(); v_email text; v_had boolean;
BEGIN
    UPDATE account SET email_verified_at=coalesce(email_verified_at,clock_timestamp()),
        active=active OR closed_at IS NOT NULL,closed_at=NULL WHERE id=p_member RETURNING email INTO v_email;
    IF NOT FOUND THEN RAISE EXCEPTION 'FORBIDDEN'; END IF;
    v_had:=EXISTS (SELECT FROM welcome WHERE member_id=p_member);
    INSERT INTO welcome VALUES(mailbox(v_email),p_member) ON CONFLICT DO NOTHING;
    IF NOT FOUND OR v_had THEN RETURN; END IF; -- hộp thư này hoặc tài khoản này đã nhận quà
    INSERT INTO command(request_id,action,actor_id,arguments) VALUES(v_key,'WELCOME',p_member,'{}');
    INSERT INTO transfer(request_id,reason,debit_id,credit_id,amount)
        SELECT v_key,'WELCOME',m.id,w.id,50 FROM wallet m,wallet w WHERE m.kind='MINT' AND w.member_id=p_member;
END $$;
CREATE FUNCTION tb.change_email(p_member uuid) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    UPDATE account SET email=new_email,new_email=NULL,email_verified_at=clock_timestamp()
        WHERE id=p_member AND active AND new_email IS NOT NULL;
    IF NOT FOUND THEN RAISE EXCEPTION 'FORBIDDEN'; END IF;
    PERFORM confirm_email(p_member);
    INSERT INTO notification(member_id,body) VALUES(p_member,'Email đăng nhập của bạn đã được đổi.');
END $$;

-- 3. Giờ bận tự động. held=true: đã ký quỹ. held=false: hai bên đã chốt đề xuất, chưa ký quỹ.
-- Không chép sang tb.availability, nên thỏa thuận đổi hoặc hủy thì giờ bận tự đổi theo.
CREATE FUNCTION tb.work_slots(p_member uuid)
RETURNS TABLE(job_id uuid,starts_at timestamptz,ends_at timestamptz,held boolean)
LANGUAGE sql STABLE SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
    SELECT c.job_id,s.starts_at,s.ends_at,true
    FROM contract c JOIN escrow e ON e.contract_id=c.id JOIN job_schedule s ON s.job_id=c.job_id
    WHERE p_member IN (c.worker_id,c.employer_id) AND e.closed_at IS NULL
    UNION ALL
    SELECT j.id,m.starts_at,m.starts_at+m.hours*interval '1 hour',false
    FROM (SELECT id FROM job_submission WHERE worker_id=p_member
          UNION ALL SELECT x.id FROM job y JOIN job_submission x ON x.job_id=y.id
                    WHERE y.employer_id=p_member AND y.deadline IS NOT NULL) mine
    JOIN job_submission s ON s.id=mine.id AND s.status IN ('SUBMITTED','ACCEPTED')
    JOIN job j ON j.id=s.job_id AND j.open
    JOIN negotiation_message m ON m.room_id=s.id AND m.status='ACCEPTED' AND m.starts_at IS NOT NULL
$$;
CREATE FUNCTION tb.work_calendar(p_member uuid)
RETURNS TABLE(title text,starts_at timestamptz,ends_at timestamptz,held boolean)
LANGUAGE sql STABLE SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
    SELECT j.title,w.starts_at,w.ends_at,w.held FROM work_slots(p_member) w JOIN job j ON j.id=w.job_id
    WHERE w.ends_at>now() ORDER BY w.starts_at
$$;
CREATE OR REPLACE FUNCTION tb.scheduling_free(p_member uuid,p_except uuid) RETURNS tstzmultirange
LANGUAGE sql STABLE SET search_path=pg_catalog,tb,pg_temp AS $$
    WITH slots AS (
        SELECT busy,tstzrange(greatest(starts_at,statement_timestamp()),ends_at) AS span
        FROM availability WHERE member_id=p_member AND ends_at>statement_timestamp()
        UNION ALL
        SELECT true,tstzrange(starts_at,ends_at) FROM work_slots(p_member) WHERE ends_at>statement_timestamp()
        UNION ALL
        SELECT true,tstzrange(starts_at,ends_at)
        FROM booking WHERE p_member IN(requester_id,recipient_id)
          AND status IN ('CONFIRMED','RESCHEDULE_PENDING') AND id IS DISTINCT FROM p_except
          AND ends_at>statement_timestamp()
    )
    SELECT coalesce(range_agg(span) FILTER(WHERE NOT busy),'{}'::tstzmultirange)
         - coalesce(range_agg(span) FILTER(WHERE busy),'{}'::tstzmultirange) FROM slots
$$;
CREATE OR REPLACE FUNCTION tb.contract_busy(p_member uuid,p_start timestamptz,p_end timestamptz) RETURNS boolean
LANGUAGE sql STABLE SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
    SELECT EXISTS (SELECT FROM work_slots(p_member) WHERE starts_at<p_end AND ends_at>p_start)
$$;
-- Gọi trước khi chốt đề xuất: cả hai phải rảnh. Khóa lịch cùng khóa với F04 và tb.hold nên hai lần chốt phải xếp hàng.
CREATE FUNCTION tb.can_agree(p_room uuid,p_offer bigint) RETURNS boolean
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE r record;
BEGIN
    SELECT s.job_id,ARRAY[j.employer_id,s.worker_id] AS people,m.starts_at,m.starts_at+m.hours*interval '1 hour' AS ends_at INTO r
        FROM job_submission s JOIN job j ON j.id=s.job_id JOIN negotiation_message m ON m.room_id=s.id
        WHERE s.id=p_room AND m.id=p_offer;
    PERFORM scheduling_lock(r.people[1],r.people[2]);
    RETURN NOT EXISTS (SELECT FROM unnest(r.people) AS p(id) WHERE is_busy(p.id,r.starts_at,r.ends_at,p_room) -- mã phòng không trùng mã hợp đồng nào
        OR EXISTS (SELECT FROM work_slots(p.id) w WHERE w.job_id<>r.job_id AND w.starts_at<r.ends_at AND w.ends_at>r.starts_at));
END $$;

-- 4. Xử phạt. Tiền phạt từ đơn tố cáo về người tố cáo, từ cảnh báo gian lận về quỹ. Mỗi dòng là bằng chứng ai phạt, vì sao.
CREATE TABLE tb.penalty (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    member_id uuid NOT NULL REFERENCES tb.member(id),
    admin_id uuid NOT NULL REFERENCES tb.member(id),
    report_id uuid REFERENCES tb.report(id),
    alert_id uuid REFERENCES tb.risk_alert(id),
    coins bigint NOT NULL CHECK (coins BETWEEN 0 AND 100),
    stars numeric(2,1) NOT NULL CHECK (stars IN (0,0.5,1,2)),
    locked boolean NOT NULL,
    reason text NOT NULL CHECK (length(btrim(reason)) BETWEEN 10 AND 1000),
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK (num_nonnulls(report_id,alert_id)=1),
    CHECK (admin_id<>member_id)
);
CREATE INDEX penalty_member ON tb.penalty(member_id);
CREATE INDEX penalty_alert ON tb.penalty(alert_id);
CREATE TRIGGER immutable_penalty BEFORE UPDATE OR DELETE ON tb.penalty FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();

ALTER TABLE tb.command DROP CONSTRAINT command_action_check, DROP CONSTRAINT command_contract_check,
    ADD CONSTRAINT command_action_check CHECK (action IN ('HOLD','START','SUBMIT','DISPUTE','ACCEPT','AUTO_RELEASE',
        'REFUND','CANCEL','RESOLVE','REDEEM','TOPUP','REVERSE','WELCOME','FINE')),
    ADD CONSTRAINT command_contract_check CHECK ((action IN ('REDEEM','TOPUP','REVERSE','WELCOME','FINE'))=(contract_id IS NULL));
ALTER TABLE tb.transfer DROP CONSTRAINT transfer_reason_check,
    ADD CONSTRAINT transfer_reason_check CHECK (reason IN ('HOLD','PAYOUT','FEE','REFUND','PENALTY','REDEEM','TOPUP','REVERSAL','WELCOME','FINE'));
CREATE OR REPLACE FUNCTION tb.notify_transfer() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE label text; title text; room uuid;
BEGIN
    label:=CASE NEW.reason WHEN 'HOLD' THEN 'Ký quỹ' WHEN 'PAYOUT' THEN 'Tiền công'
        WHEN 'FEE' THEN 'Phí dịch vụ' WHEN 'REFUND' THEN 'Hoàn ký quỹ' WHEN 'PENALTY' THEN 'Phạt hủy việc'
        WHEN 'REDEEM' THEN 'Đổi quà' WHEN 'WELCOME' THEN 'Xác minh email' WHEN 'FINE' THEN 'Phạt vi phạm'
        WHEN 'REVERSAL' THEN 'Hoàn giao dịch' ELSE 'Giao dịch ví' END;
    SELECT j.title,s.id INTO title,room FROM command m JOIN contract c ON c.id=m.contract_id JOIN job j ON j.id=c.job_id
        LEFT JOIN job_submission s ON s.job_id=c.job_id AND s.worker_id=c.worker_id WHERE m.request_id=NEW.request_id;
    INSERT INTO notification(member_id,category,ref_id,body)
        SELECT member_id,'WALLET',room,label||' · '||CASE WHEN id=NEW.debit_id THEN '−' ELSE '+' END||NEW.amount||' TimeCoin'
               ||coalesce(' · '||title,'')
        FROM wallet WHERE id IN (NEW.debit_id,NEW.credit_id) AND member_id IS NOT NULL;
    RETURN NEW;
END $$;
-- Điểm uy tín = trung bình sao trừ sao bị phạt, thấp nhất là 1.
CREATE OR REPLACE VIEW tb.reputation AS
SELECT ratee_id AS member_id,count(*)::integer AS ratings,
    greatest(1,avg(stars)-coalesce((SELECT sum(x.stars) FROM tb.penalty x WHERE x.member_id=newest.ratee_id),0))::double precision AS stars,role
FROM (SELECT DISTINCT ON (ratee_id,role,rater_id) ratee_id,role,stars FROM tb.rating_board WHERE visible
      ORDER BY ratee_id,role,rater_id,created_at DESC) newest
GROUP BY ratee_id,role;

-- Phần dọn dẹp tách ra từ tb.close_account (V42) để chủ tự hủy và quản trị viên khóa cùng dùng.
CREATE FUNCTION tb.stop_account(p_member uuid) RETURNS void
LANGUAGE plpgsql SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE b booking%ROWTYPE;
BEGIN
    UPDATE job SET open=false WHERE employer_id=p_member AND open;
    UPDATE job_submission s SET status=CASE j.employer_id WHEN p_member THEN 'REJECTED' ELSE 'WITHDRAWN' END
        FROM job j WHERE j.id=s.job_id AND p_member IN (j.employer_id,s.worker_id)
          AND (s.status='SUBMITTED' OR s.status='ACCEPTED' AND NOT EXISTS (SELECT FROM contract WHERE job_id=j.id));

    -- Mở lại tài khoản thì chia sẻ cũ không tự chạy lại, chủ phải bật lại. Cùng khóa với V14 nên không sót lần bật vừa xong.
    PERFORM pg_advisory_xact_lock(hashtextextended(p_member::text,1411));
    INSERT INTO profile_consent(document_id,owner_id,version_id,proof_id,proof_seq,change_no,enabled)
        SELECT document_id,owner_id,version_id,proof_id,proof_seq,change_no+1,false
        FROM (SELECT DISTINCT ON (document_id) * FROM profile_consent WHERE owner_id=p_member
              ORDER BY document_id,change_no DESC) latest WHERE enabled;

    PERFORM scheduling_lock(p_member,p_member); -- cùng khóa với F04, không ai kịp gửi thêm lời mời
    FOR b IN SELECT * FROM booking WHERE p_member IN (requester_id,recipient_id) AND starts_at>clock_timestamp()
        AND status IN ('PENDING','CONFIRMED','RESCHEDULE_PENDING')
    LOOP
        UPDATE booking SET status='CANCELLED',version=b.version+1,updated_at=clock_timestamp(),
            change_author=NULL,change_start=NULL,change_end=NULL WHERE id=b.id;
        INSERT INTO booking_event VALUES(b.id,b.version+1,p_member,'CANCEL','CANCELLED',b.starts_at,b.ends_at,clock_timestamp());
        INSERT INTO notification(member_id,body) VALUES(
            CASE p_member WHEN b.requester_id THEN b.recipient_id ELSE b.requester_id END,
            'Lịch hẹn "'||b.title||'" đã hủy vì đối tác ngừng dùng tài khoản.');
    END LOOP;
END $$;
CREATE OR REPLACE FUNCTION tb.close_account(p_member uuid) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    UPDATE account SET active=false,closed_at=clock_timestamp() WHERE id=p_member AND active;
    IF NOT FOUND THEN RAISE EXCEPTION 'FORBIDDEN'; END IF;
    IF (SELECT balance FROM wallet WHERE member_id=p_member)<0 THEN RAISE EXCEPTION 'DEBT_OPEN'; END IF;
    IF EXISTS (SELECT FROM contract c JOIN escrow e ON e.contract_id=c.id
               WHERE p_member IN (c.employer_id,c.worker_id) AND e.closed_at IS NULL)
        THEN RAISE EXCEPTION 'ESCROW_OPEN'; END IF;
    PERFORM stop_account(p_member);
END $$;

-- Phạt một người. Khóa là active=false và closed_at=NULL, nên Quên mật khẩu không tự mở lại được như khi chủ tự hủy.
CREATE FUNCTION tb.punish(p_admin uuid,p_member uuid,p_report uuid,p_alert uuid,p_coins bigint,p_stars numeric,p_lock boolean,p_reason text)
RETURNS void LANGUAGE plpgsql SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE v_key uuid:=gen_random_uuid(); v_from wallet; v_to uuid;
BEGIN
    INSERT INTO penalty(member_id,admin_id,report_id,alert_id,coins,stars,locked,reason)
        VALUES(p_member,p_admin,p_report,p_alert,p_coins,p_stars,p_lock,p_reason);
    IF p_lock THEN
        UPDATE account SET active=false,closed_at=NULL WHERE id=p_member AND role='USER';
        IF NOT FOUND THEN RAISE EXCEPTION 'ADMIN_ACCOUNT' USING ERRCODE='F4902'; END IF;
        PERFORM stop_account(p_member);
    END IF;
    IF p_coins>0 THEN -- sau bước khóa, vì tb.hold cũng khóa tài khoản trước rồi mới khóa ví
        SELECT id INTO STRICT v_to FROM wallet WHERE CASE WHEN p_report IS NULL THEN kind='TREASURY'
            ELSE member_id=(SELECT reporter_id FROM report WHERE id=p_report) END;
        PERFORM FROM wallet WHERE id=v_to OR member_id=p_member ORDER BY kind='TREASURY',id FOR NO KEY UPDATE; -- cùng thứ tự với tb.stamp_transfer
        SELECT * INTO STRICT v_from FROM wallet WHERE member_id=p_member;
        IF v_from.balance<p_coins THEN RAISE EXCEPTION 'FINE_OVER_BALANCE' USING ERRCODE='F4901'; END IF; -- không phạt thành nợ
        INSERT INTO command(request_id,action,actor_id,arguments)
            VALUES(v_key,'FINE',p_admin,jsonb_build_object('report',p_report,'alert',p_alert));
        INSERT INTO transfer(request_id,reason,debit_id,credit_id,amount) VALUES(v_key,'FINE',v_from.id,v_to,p_coins);
    END IF;
    INSERT INTO notification(member_id,body) VALUES(p_member,'Quản trị viên '||CASE WHEN p_coins=0 AND p_stars=0 AND NOT p_lock
        THEN 'nhắc nhở bạn vì có dấu hiệu vi phạm quy định.'
        ELSE 'đã xử phạt tài khoản của bạn vì vi phạm quy định: '||concat_ws(', ',
            CASE WHEN p_coins>0 THEN 'trừ '||p_coins||' TimeCoin' END,
            CASE WHEN p_stars>0 THEN 'trừ '||replace(trim_scale(p_stars)::text,'.',',')||' sao uy tín' END,
            CASE WHEN p_lock THEN 'khóa tài khoản' END)||'.' END);
END $$;
CREATE FUNCTION tb.unlock_account(p_admin uuid,p_member uuid) RETURNS boolean
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    UPDATE account SET active=true WHERE id=p_member AND NOT active AND closed_at IS NULL
        AND EXISTS (SELECT FROM account WHERE id=p_admin AND active AND role='ADMIN');
    IF NOT FOUND THEN RETURN false; END IF;
    INSERT INTO notification(member_id,body) VALUES(p_member,'Quản trị viên đã mở khóa tài khoản của bạn.');
    RETURN true;
END $$;

-- F08: duyệt đơn tố cáo có thể kèm phạt. Ba tham số cuối có giá trị mặc định nên cách gọi cũ vẫn chạy.
DROP FUNCTION tb.change_report(uuid,uuid,integer,text,text,bigint);
CREATE FUNCTION tb.change_report(p_id uuid,p_actor uuid,p_revision integer,p_action text,p_note text,p_award bigint,
    p_fine bigint DEFAULT 0,p_stars numeric DEFAULT 0,p_lock boolean DEFAULT false) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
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
    IF (p_fine,p_stars,p_lock) IS DISTINCT FROM (0,0,false) THEN
        IF r.kind<>'REPORT' OR next_status<>'RESOLVED' THEN RAISE EXCEPTION 'UNEXPECTED_FINE' USING ERRCODE='F0807'; END IF;
        PERFORM punish(p_actor,r.target_id,r.id,NULL,p_fine,p_stars,p_lock,p_note);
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

-- F15: cảnh báo có thêm trạng thái HANDLED (đã xử lý). Mỗi cảnh báo có thể có nhiều người bị xử lý.
ALTER TABLE tb.risk_alert DROP CONSTRAINT risk_alert_state_check,
    ADD CONSTRAINT risk_alert_state_check CHECK (state IN ('NEW','ACKNOWLEDGED','DISMISSED','HANDLED'));
CREATE FUNCTION tb.handle_alert(p_admin uuid,p_id uuid,p_member uuid,p_coins bigint,p_stars numeric,p_lock boolean,p_reason text)
RETURNS boolean LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    UPDATE risk_alert a SET state='HANDLED',reviewer_id=p_admin,reviewed_at=clock_timestamp()
        WHERE id=p_id AND p_admin<>ALL(members) AND p_member=ANY(members) AND state<>'DISMISSED'
          AND EXISTS (SELECT FROM account WHERE id=p_admin AND role='ADMIN' AND active)
          AND NOT EXISTS (SELECT FROM penalty WHERE alert_id=a.id AND member_id=p_member AND created_at>a.found_at); -- bấm hai lần không phạt hai lần
    IF NOT FOUND THEN RETURN false; END IF;
    PERFORM punish(p_admin,p_member,NULL,p_id,p_coins,p_stars,p_lock,p_reason);
    RETURN true;
END $$;
CREATE OR REPLACE FUNCTION tb.risk_alerts(p_admin uuid) RETURNS jsonb
LANGUAGE sql STABLE SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
    SELECT coalesce(jsonb_agg(jsonb_build_object('id',a.id,'kind',a.kind,'state',a.state,'volume',a.volume::text,'foundAt',a.found_at,
        'mailbox',CASE a.kind WHEN 'CLONE' THEN a.subject END,'reason',a.reason,'reviewer',
        (SELECT display_name FROM member_profile WHERE member_id=a.reviewer_id),'total',cardinality(a.contracts),
        'members',(SELECT jsonb_agg(jsonb_build_object('id',u.id,'name',p.display_name,'active',u.active,'coins',greatest(0,w.balance),
                'admin',u.role='ADMIN','handled',EXISTS (SELECT FROM penalty x WHERE x.alert_id=a.id AND x.member_id=u.id AND x.created_at>a.found_at)) ORDER BY n)
            FROM unnest(a.members) WITH ORDINALITY m(id,n) JOIN account u ON u.id=m.id JOIN member_profile p ON p.member_id=m.id
            JOIN wallet w ON w.member_id=m.id),
        'penalties',(SELECT coalesce(jsonb_agg(jsonb_build_object('name',p.display_name,'coins',x.coins,'stars',x.stars,'locked',x.locked,
                'reason',x.reason,'at',x.created_at) ORDER BY x.created_at),'[]')
            FROM penalty x JOIN member_profile p ON p.member_id=x.member_id WHERE x.alert_id=a.id),
        'contracts',(SELECT jsonb_agg(jsonb_build_object('title',j.title,'amount',c.amount,'from',f.display_name,'to',t.display_name,
                'at',c.signed_at) ORDER BY c.signed_at DESC)
            FROM (SELECT * FROM contract WHERE id=ANY(a.contracts) ORDER BY signed_at DESC LIMIT 20) c
            JOIN job j ON j.id=c.job_id JOIN member_profile f ON f.member_id=c.employer_id JOIN member_profile t ON t.member_id=c.worker_id)
        ) ORDER BY a.state='NEW' DESC,a.found_at DESC,a.id),'[]')
    FROM (SELECT * FROM risk_alert WHERE p_admin<>ALL(members)
          AND EXISTS (SELECT FROM account WHERE id=p_admin AND role='ADMIN' AND active)
          ORDER BY state='NEW' DESC,found_at DESC,id LIMIT 200) a
$$;

-- 5. Đang trực tuyến: trình duyệt báo mỗi phút khi trang đang mở. Khác với account.active (tài khoản có bị khóa không).
CREATE TABLE tb.presence (
    member_id uuid PRIMARY KEY REFERENCES tb.account(id) ON DELETE CASCADE,
    online boolean NOT NULL,
    seen_at timestamptz NOT NULL
);

-- 6. Số giờ thật đã trao đổi: việc đã giải ngân và lịch hẹn cả hai xác nhận xong.
CREATE FUNCTION tb.traded_hours(p_member uuid) RETURNS numeric
LANGUAGE sql STABLE SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
    SELECT round(coalesce(sum(extract(epoch FROM ends_at-starts_at)),0)/3600,1) FROM (
        SELECT s.starts_at,s.ends_at FROM contract c JOIN escrow e ON e.contract_id=c.id AND e.state='RELEASED'
            JOIN job_schedule s ON s.job_id=c.job_id WHERE p_member IN (c.worker_id,c.employer_id)
        UNION ALL
        SELECT starts_at,ends_at FROM booking WHERE status='COMPLETED' AND p_member IN (requester_id,recipient_id)) done
$$;

-- 7. Hướng dẫn của trợ lý nói đúng chỗ và luật mới.
UPDATE tb.search_doc d SET body=replace(d.body,t.old,t.new) FROM (VALUES
('Hủy tài khoản thế nào?','Vào Hồ sơ, bấm Hủy tài khoản.','Vào Cài đặt, bấm Hủy tài khoản.'),
('Nhận 50 coin chào mừng thế nào?','Vào Hồ sơ, bấm Gửi email xác minh rồi mở','Vào Cài đặt, bấm Gửi email xác minh rồi mở'),
('Đăng tin tìm người làm thế nào?','Đăng tối đa 10 tin','Số TimeCoin không được vượt số dư ví. Đăng tối đa 10 tin'),
('Thương lượng giá và giờ làm ở đâu?','Bên kia bấm Chấp nhận là chốt.','Bên kia bấm Chấp nhận là chốt, lịch của hai bên tự ghi giờ bận.'),
('Điểm uy tín là gì?','Xem ở phần','Bị quản trị viên phạt thì điểm bị trừ. Xem ở phần')) t(title,old,new)
WHERE d.kind='FAQ' AND d.title=t.title;

REVOKE ALL ON FUNCTION tb.change_email(uuid),tb.work_slots(uuid),tb.work_calendar(uuid),tb.can_agree(uuid,bigint),tb.stop_account(uuid),
    tb.punish(uuid,uuid,uuid,uuid,bigint,numeric,boolean,text),tb.unlock_account(uuid,uuid),
    tb.change_report(uuid,uuid,integer,text,text,bigint,bigint,numeric,boolean),
    tb.handle_alert(uuid,uuid,uuid,bigint,numeric,boolean,text),tb.traded_hours(uuid) FROM PUBLIC;
