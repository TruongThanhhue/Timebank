INSERT INTO tb.schema_version VALUES (48);

-- F15. Giữ nguyên nội dung thông báo đã có từ V19.
ALTER TABLE tb.notification
    ADD COLUMN read_at timestamptz,
    ADD COLUMN category text NOT NULL DEFAULT 'GENERAL'
        CHECK (category IN ('GENERAL','WALLET','JOBS','CHAT','SCHEDULE','ESCROW','REWARD','REVIEW','REPORT','CREDENTIAL','RISK')),
    ADD COLUMN ref_id uuid, -- nơi nút Mở dẫn tới: mã tin ở JOBS, mã đơn ứng tuyển (cũng là phòng chat) ở CHAT, ESCROW, WALLET
    ADD COLUMN reminder_key text;
CREATE INDEX inbox_page ON tb.notification(member_id,id DESC);
CREATE INDEX inbox_unread ON tb.notification(member_id,id DESC) WHERE read_at IS NULL;
CREATE UNIQUE INDEX inbox_once ON tb.notification(member_id,reminder_key) WHERE reminder_key IS NOT NULL;

-- Nguồn V19, V37, V38, V42 và V43 vẫn ghi đúng hai cột. Phân nhóm theo phần mở đầu cố định.
CREATE FUNCTION tb.notice_group(msg text) RETURNS text
LANGUAGE sql IMMUTABLE SET search_path=pg_catalog,pg_temp AS $$
    SELECT CASE WHEN msg LIKE 'Ví của bạn%' THEN 'WALLET'
        WHEN msg LIKE 'Bạn có tin nhắn%' THEN 'CHAT'
        WHEN msg LIKE 'Lịch hẹn %' THEN 'SCHEDULE'
        WHEN msg LIKE 'Phiếu quà %' THEN 'REWARD'
        WHEN msg LIKE 'Việc "%' OR msg LIKE 'Người làm đã nộp%' OR msg LIKE 'Bạn đã nộp%' THEN 'ESCROW'
        WHEN msg LIKE 'Bạn được mời nhận việc%' OR msg LIKE 'Người bạn chọn%' OR msg LIKE 'Người thuê đã bỏ chọn%' THEN 'JOBS'
        WHEN msg LIKE 'Đối tác đã đánh giá%' THEN 'REVIEW'                        -- F07
        WHEN msg LIKE 'Đơn %' OR msg LIKE 'Đã phân xử tranh chấp%' THEN 'REPORT'  -- F08
        ELSE 'GENERAL' END
$$;
-- Tin có từ trước F15 coi như đã đọc, để chuông không hiện một số lớn ngay lần đăng nhập đầu.
UPDATE tb.notification SET category=tb.notice_group(body),read_at=created_at;
CREATE FUNCTION tb.label_notice() RETURNS trigger LANGUAGE plpgsql SECURITY DEFINER
SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    NEW.category:=notice_group(NEW.body);
    RETURN NEW;
END $$;
CREATE TRIGGER label_notice BEFORE INSERT ON tb.notification FOR EACH ROW
    WHEN (NEW.category='GENERAL') EXECUTE FUNCTION tb.label_notice();

-- PostgreSQL gộp các tín hiệu giống nhau trong một giao dịch và chỉ phát sau COMMIT.
-- Nội dung tin, email và số dư không đi qua kênh này.
CREATE FUNCTION tb.inbox_changed() RETURNS trigger LANGUAGE plpgsql SECURITY DEFINER
SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    PERFORM pg_notify('tb_inbox',NEW.member_id::text);
    RETURN NEW;
END $$;
CREATE TRIGGER inbox_changed AFTER INSERT OR UPDATE OF id,read_at ON tb.notification
    FOR EACH ROW EXECUTE FUNCTION tb.inbox_changed();

CREATE FUNCTION tb.read_notice(p uuid,n bigint) RETURNS boolean LANGUAGE plpgsql SECURITY DEFINER
SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    UPDATE notification SET read_at=statement_timestamp() WHERE member_id=p AND id=n AND read_at IS NULL;
    RETURN FOUND OR EXISTS (SELECT FROM notification WHERE member_id=p AND id=n);
END $$;
-- Chỉ đánh dấu đến tin mới nhất đã hiển thị. Tin đến sau khi mở hộp thư vẫn chưa đọc.
CREATE FUNCTION tb.read_inbox(p uuid,through_id bigint) RETURNS bigint LANGUAGE sql SECURITY DEFINER
SET search_path=pg_catalog,tb,pg_temp AS $$
    WITH changed AS (
        UPDATE notification SET read_at=statement_timestamp()
        WHERE member_id=p AND id<=through_id AND read_at IS NULL RETURNING id
    ) SELECT count(*) FROM changed
$$;

-- V22 đã gắn trigger vào sổ cái. Thêm số tiền, chiều biến động và tên việc, không nhân đôi bút toán.
CREATE OR REPLACE FUNCTION tb.notify_transfer() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE label text; title text; room uuid;
BEGIN
    label:=CASE NEW.reason WHEN 'HOLD' THEN 'Ký quỹ' WHEN 'PAYOUT' THEN 'Tiền công'
        WHEN 'FEE' THEN 'Phí dịch vụ' WHEN 'REFUND' THEN 'Hoàn ký quỹ' WHEN 'PENALTY' THEN 'Phạt hủy việc'
        WHEN 'REDEEM' THEN 'Đổi quà' WHEN 'WELCOME' THEN 'Xác minh email'
        WHEN 'REVERSAL' THEN 'Hoàn giao dịch' ELSE 'Giao dịch ví' END;
    SELECT j.title,s.id INTO title,room FROM command m JOIN contract c ON c.id=m.contract_id JOIN job j ON j.id=c.job_id
        LEFT JOIN job_submission s ON s.job_id=c.job_id AND s.worker_id=c.worker_id WHERE m.request_id=NEW.request_id;
    INSERT INTO notification(member_id,category,ref_id,body)
        SELECT member_id,'WALLET',room,label||' · '||CASE WHEN id=NEW.debit_id THEN '−' ELSE '+' END||NEW.amount||' TimeCoin'
               ||coalesce(' · '||title,'')
        FROM wallet WHERE id IN (NEW.debit_id,NEW.credit_id) AND member_id IS NOT NULL;
    RETURN NEW;
END $$;

-- V37 mới báo khi nộp bài, tranh chấp và tự giải ngân. Thêm ký quỹ, bắt đầu, hủy và trả việc.
CREATE OR REPLACE FUNCTION tb.notify_escrow() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE c contract; t text; room uuid; due text; boss text; worker text;
BEGIN
    SELECT * INTO c FROM contract WHERE id=NEW.contract_id;
    SELECT '"'||title||'"' INTO t FROM job WHERE id=c.job_id;
    SELECT id INTO room FROM job_submission WHERE job_id=c.job_id AND worker_id=c.worker_id;
    IF NEW.state='HELD' THEN
        worker:='Người thuê đã ký quỹ '||c.amount||' TimeCoin cho việc '||t||'. Bạn xem giờ làm ở mục Ký quỹ.';
    ELSIF NEW.state='STARTED' THEN
        boss:='Người làm đã bắt đầu việc '||t||'.';
    ELSIF NEW.state IN ('CANCELLED','REFUNDED') THEN
        IF EXISTS (SELECT FROM command WHERE contract_id=c.id AND action IN ('CANCEL','REFUND') AND actor_id=c.employer_id)
        THEN worker:='Người thuê đã hủy việc '||t||', tiền ký quỹ được hoàn cho họ.';
        ELSE boss:='Người làm đã hủy việc '||t||', bạn được hoàn tiền ký quỹ.'; END IF;
    ELSIF NEW.state='SUBMITTED' THEN
        IF can_auto_release(c.id) THEN -- để NULL nếu khoản này phải duyệt tay
            due:=to_char((NEW.submitted_at+interval '48 hours') AT TIME ZONE 'Asia/Ho_Chi_Minh','HH24:MI DD/MM/YYYY');
        END IF;
        boss:='Người làm đã nộp kết quả việc '||t||'. '||coalesce('Hãy xem trước '||due||', quá hạn sẽ tự giải ngân.',
            'Khoản này cần bạn duyệt, không tự giải ngân.');
        worker:='Bạn đã nộp kết quả việc '||t||'. '||coalesce('Người thuê duyệt trước '||due||', quá hạn sẽ tự giải ngân.',
            'Khoản này chờ người thuê duyệt, không tự giải ngân.');
    ELSIF NEW.state='FROZEN' THEN
        boss:='Việc '||t||' đang tranh chấp, tiền bị đóng băng chờ quản trị viên.';
        worker:=boss;
    ELSIF NEW.state='RELEASED' AND EXISTS (SELECT FROM command WHERE contract_id=c.id AND action='AUTO_RELEASE') THEN
        boss:='Việc '||t||' đã tự giải ngân vì quá 48 giờ không duyệt.';
        worker:='Việc '||t||' đã tự giải ngân, tiền công đã vào ví.';
    END IF;
    INSERT INTO notification(member_id,category,ref_id,body)
        SELECT who,'ESCROW',room,msg FROM (VALUES(c.employer_id,boss),(c.worker_id,worker)) v(who,msg) WHERE msg IS NOT NULL;
    RETURN NEW;
END $$;
CREATE TRIGGER notify_held AFTER INSERT ON tb.escrow FOR EACH ROW EXECUTE FUNCTION tb.notify_escrow();

-- Báo đúng phía bên kia, không sao chép nội dung chat vào hộp thư.
CREATE FUNCTION tb.notify_negotiation() RETURNS trigger LANGUAGE plpgsql SECURITY DEFINER
SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE boss uuid; worker uuid; title text; recipient uuid; msg text;
BEGIN
    SELECT j.employer_id,s.worker_id,j.title INTO STRICT boss,worker,title
        FROM job_submission s JOIN job j ON j.id=s.job_id WHERE s.id=NEW.room_id;
    IF TG_OP='UPDATE' THEN
        IF NEW.status IS DISTINCT FROM 'ACCEPTED' OR OLD.status IS NOT DISTINCT FROM NEW.status THEN RETURN NEW; END IF;
        recipient:=NEW.sender_id;
        msg:='Đề xuất của bạn đã được chấp nhận';
    ELSE
        recipient:=CASE NEW.sender_id WHEN worker THEN boss ELSE worker END;
        msg:=CASE WHEN NEW.status IS NULL THEN 'Bạn có tin nhắn mới' ELSE 'Bạn có đề xuất mới' END;
    END IF;
    -- Nhắn liên tục thì đẩy tin chưa đọc của phòng này lên đầu, không thêm dòng mới.
    IF msg='Bạn có tin nhắn mới' THEN
        UPDATE notification SET id=DEFAULT,created_at=clock_timestamp()
            WHERE member_id=recipient AND category='CHAT' AND ref_id=NEW.room_id AND read_at IS NULL AND body LIKE msg||'%';
        IF FOUND THEN RETURN NEW; END IF;
    END IF;
    INSERT INTO notification(member_id,category,ref_id,body) VALUES(recipient,'CHAT',NEW.room_id,msg||' · '||title);
    RETURN NEW;
END $$;
CREATE TRIGGER notice_chat AFTER INSERT OR UPDATE OF status ON tb.negotiation_message
    FOR EACH ROW EXECUTE FUNCTION tb.notify_negotiation();

CREATE FUNCTION tb.notify_application() RETURNS trigger LANGUAGE plpgsql SECURITY DEFINER
SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    -- V42 đã báo khi rút hoặc bỏ chọn đơn ACCEPTED.
    IF TG_OP='UPDATE' AND (OLD.status<>'SUBMITTED' OR NEW.status=OLD.status) THEN RETURN NEW; END IF;
    INSERT INTO notification(member_id,category,ref_id,body)
        SELECT CASE WHEN NEW.status IN ('SUBMITTED','WITHDRAWN') THEN employer_id ELSE NEW.worker_id END,'JOBS',id,
        CASE NEW.status WHEN 'SUBMITTED' THEN 'Có đơn ứng tuyển mới'
            WHEN 'WITHDRAWN' THEN 'Ứng viên đã rút đơn'
            WHEN 'ACCEPTED' THEN 'Bạn đã được chọn'
            ELSE 'Đơn ứng tuyển đã khép lại' END||' · '||title
        FROM job WHERE id=NEW.job_id;
    RETURN NEW;
END $$;
CREATE TRIGGER notice_application AFTER INSERT OR UPDATE OF status ON tb.job_submission
    FOR EACH ROW EXECUTE FUNCTION tb.notify_application();

CREATE FUNCTION tb.notify_booking() RETURNS trigger LANGUAGE plpgsql SECURITY DEFINER
SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE label text;
BEGIN
    -- Khi đóng tài khoản, V42 đã ghi thông báo hủy riêng.
    IF NOT EXISTS(SELECT FROM account WHERE id=NEW.actor_id AND active) THEN RETURN NEW; END IF;
    label:=CASE NEW.action WHEN 'CREATE' THEN 'Lời mời đặt lịch' WHEN 'ACCEPT' THEN 'Đã xác nhận lịch'
        WHEN 'REJECT' THEN 'Lời mời đã bị từ chối' WHEN 'CANCEL' THEN 'Đối tác đã hủy lịch'
        WHEN 'RESCHEDULE' THEN 'Đối tác muốn đổi giờ' WHEN 'ACCEPT_CHANGE' THEN 'Đã chốt giờ mới'
        WHEN 'REJECT_CHANGE' THEN 'Giữ nguyên giờ cũ' WHEN 'COMPLETE' THEN 'Đối tác đã xác nhận hoàn thành' END;
    IF label IS NOT NULL THEN
        INSERT INTO notification(member_id,category,body)
        SELECT CASE NEW.actor_id WHEN b.requester_id THEN b.recipient_id ELSE b.requester_id END,
            'SCHEDULE',label||' · '||b.title FROM booking b WHERE b.id=NEW.booking_id;
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER notice_booking AFTER INSERT ON tb.booking_event FOR EACH ROW EXECUTE FUNCTION tb.notify_booking();

-- Quản trị viên biết ngay khi có đơn tố cáo hoặc tranh chấp mới. Người trong cuộc không nhận tin này.
CREATE FUNCTION tb.notify_report() RETURNS trigger LANGUAGE plpgsql SECURITY DEFINER
SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    INSERT INTO notification(member_id,category,ref_id,body)
        SELECT id,'REPORT',NEW.id,CASE NEW.kind WHEN 'DISPUTE' THEN 'Có tranh chấp mới cần phân xử.' ELSE 'Có đơn tố cáo mới cần xem.' END
        FROM account WHERE role='ADMIN' AND active AND id NOT IN (NEW.reporter_id,NEW.target_id);
    RETURN NEW;
END $$;
CREATE TRIGGER notice_report AFTER INSERT ON tb.report FOR EACH ROW EXECUTE FUNCTION tb.notify_report();

CREATE FUNCTION tb.notify_credential() RETURNS trigger LANGUAGE plpgsql SECURITY DEFINER
SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    INSERT INTO notification(member_id,category,ref_id,body)
        SELECT d.owner_id,'CREDENTIAL',d.id,'Chứng chỉ "'||d.title||'" '||
            CASE WHEN NEW.evidence_ok AND NEW.image_ok THEN 'đã được duyệt.' ELSE 'cần chỉnh sửa. Bạn xem góp ý ở mục Chứng chỉ của tôi.' END
        FROM redaction_version v JOIN credential_document d ON d.id=v.document_id WHERE v.id=NEW.version_id;
    RETURN NEW;
END $$;
CREATE TRIGGER notice_credential AFTER INSERT ON tb.redaction_decision FOR EACH ROW EXECUTE FUNCTION tb.notify_credential();

-- Hai máy chạy cùng lúc vẫn chỉ ghi một lần cho mỗi người, sự kiện và mốc giờ.
CREATE INDEX notice_upcoming ON tb.booking(starts_at) WHERE status IN ('CONFIRMED','RESCHEDULE_PENDING');
CREATE INDEX notice_start ON tb.job_schedule(starts_at);
CREATE INDEX notice_due ON tb.escrow(submitted_at) WHERE state='SUBMITTED';
CREATE FUNCTION tb.send_reminders() RETURNS bigint LANGUAGE sql SECURITY DEFINER
SET search_path=pg_catalog,tb,pg_temp SET timezone='Asia/Ho_Chi_Minh' AS $$
    WITH due AS (
        SELECT b.id,b.requester_id a,b.recipient_id b,b.starts_at at_time,'SCHEDULE' category,
               'Sắp đến giờ hẹn · '||b.title label,NULL::uuid ref
        FROM booking b
        WHERE b.status IN ('CONFIRMED','RESCHEDULE_PENDING')
          AND b.starts_at>statement_timestamp() AND b.starts_at<=statement_timestamp()+interval '15 minutes'
        UNION ALL
        SELECT c.id,c.employer_id,c.worker_id,t.starts_at,'ESCROW','Sắp đến giờ làm · '||j.title,s.id
        FROM job_schedule t JOIN contract c ON c.job_id=t.job_id JOIN escrow e ON e.contract_id=c.id AND e.state='HELD'
        JOIN job j ON j.id=c.job_id LEFT JOIN job_submission s ON s.job_id=c.job_id AND s.worker_id=c.worker_id
        WHERE t.starts_at>statement_timestamp() AND t.starts_at<=statement_timestamp()+interval '15 minutes'
        UNION ALL
        SELECT c.id,c.employer_id,c.worker_id,e.submitted_at+interval '48 hours','ESCROW','Sắp tự giải ngân · '||j.title,s.id
        FROM escrow e JOIN contract c ON c.id=e.contract_id JOIN job j ON j.id=c.job_id
        LEFT JOIN job_submission s ON s.job_id=c.job_id AND s.worker_id=c.worker_id
        WHERE e.state='SUBMITTED' AND e.submitted_at>statement_timestamp()-interval '48 hours'
          AND e.submitted_at<=statement_timestamp()-interval '46 hours' AND can_auto_release(c.id)
    ), added AS (
        INSERT INTO notification(member_id,category,ref_id,body,reminder_key)
        SELECT recipient,category,ref,label||' · '||to_char(at_time,'HH24:MI DD/MM/YYYY')||' (giờ Việt Nam)',
            category||'/'||id||'/'||extract(epoch FROM at_time)
        FROM due d CROSS JOIN LATERAL unnest(ARRAY[d.a,d.b]) recipient
        ORDER BY category,id,recipient
        ON CONFLICT DO NOTHING RETURNING id
    ) SELECT count(*) FROM added
$$;

-- Cùng quy tắc hộp thư với xác minh F01 (V30). Không gộp hai địa chỉ ngoài Gmail chỉ vì dấu chấm.
CREATE OR REPLACE FUNCTION tb.clone_hints(p_admin uuid) RETURNS TABLE(mailbox text,members uuid[])
LANGUAGE sql STABLE SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
    SELECT tb.mailbox(email),array_agg(id ORDER BY id)
    FROM account WHERE EXISTS (SELECT FROM account WHERE id=p_admin AND role='ADMIN' AND active)
    GROUP BY 1 HAVING count(*)>1 AND NOT bool_or(id=p_admin)
$$;

-- Mỗi lần giải ngân thành công chỉ có một lệnh quyết toán. Loại hủy, hoàn, tranh chấp và hợp đồng chưa xong.
CREATE INDEX notice_settled ON tb.command(created_at,contract_id) WHERE action IN ('ACCEPT','AUTO_RELEASE');
CREATE VIEW tb.recent_deal AS
    SELECT c.id,c.employer_id,c.worker_id,c.amount,m.created_at AS paid_at
    FROM tb.contract c JOIN tb.command m ON m.contract_id=c.id AND m.action IN ('ACCEPT','AUTO_RELEASE')
    WHERE m.created_at>statement_timestamp()-interval '30 days';

CREATE FUNCTION tb.risk_pairs(p_admin uuid)
RETURNS TABLE(member_a uuid,member_b uuid,contracts bigint,a_hired bigint,b_hired bigint,volume numeric,latest timestamptz)
LANGUAGE sql STABLE SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
    SELECT least(employer_id,worker_id),greatest(employer_id,worker_id),count(*),
           count(*) FILTER(WHERE employer_id<worker_id),count(*) FILTER(WHERE employer_id>worker_id),
           sum(amount),max(paid_at)
    FROM recent_deal WHERE p_admin NOT IN (employer_id,worker_id) AND EXISTS (SELECT FROM account WHERE id=p_admin AND role='ADMIN' AND active)
    GROUP BY 1,2 HAVING count(DISTINCT employer_id)=2
$$;
CREATE OR REPLACE FUNCTION tb.suspects(p_admin uuid) RETURNS TABLE(member_a uuid,member_b uuid,contracts bigint)
LANGUAGE sql STABLE SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
    SELECT member_a,member_b,contracts FROM risk_pairs(p_admin)
$$;

-- Dấu hiệu gian lận trong 30 ngày. Chỉ để quản trị viên rà soát, không tự khóa ai.
--   PAIR   hai người thuê qua lại                      REPEAT  A thuê B từ 10 lần
--   RING   A thuê B, B thuê C, C thuê A, mỗi chiều từ 2 lần
--   FUNNEL từ 3 người cùng dồn ít nhất 80% số xu đã chi cho một người (đứng đầu mảng members)
--   CLONE  nhiều tài khoản chung một hộp thư
CREATE FUNCTION tb.risk_signals() RETURNS TABLE(kind text,subject text,members uuid[],contracts uuid[],volume numeric)
LANGUAGE sql STABLE SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
    WITH edge AS MATERIALIZED (
        SELECT employer_id a,worker_id b,count(*) n,sum(amount) paid,array_agg(id ORDER BY id) ids,
               sum(sum(amount)) OVER (PARTITION BY employer_id) spent
        FROM recent_deal GROUP BY 1,2
    ), funnel AS (
        SELECT b,array_agg(a ORDER BY a) payers,sum(paid) paid FROM edge WHERE paid>=0.8*spent GROUP BY b HAVING count(*)>=3
    )
    SELECT 'PAIR',x.a||'/'||x.b,ARRAY[x.a,x.b],x.ids||y.ids,x.paid+y.paid
        FROM edge x JOIN edge y ON y.a=x.b AND y.b=x.a WHERE x.a<x.b
    UNION ALL
    SELECT 'REPEAT',a||'/'||b,ARRAY[a,b],ids,paid FROM edge WHERE n>=10
    UNION ALL
    SELECT 'RING',x.a||'/'||y.a||'/'||z.a,ARRAY[x.a,y.a,z.a],x.ids||y.ids||z.ids,x.paid+y.paid+z.paid
        FROM edge x JOIN edge y ON y.a=x.b JOIN edge z ON z.a=y.b AND z.b=x.a
        WHERE x.a<y.a AND x.a<z.a AND least(x.n,y.n,z.n)>=2 -- bắt đầu từ mã nhỏ nhất để mỗi vòng chỉ ra một dòng
    UNION ALL
    SELECT 'FUNNEL',f.b::text,f.b||f.payers,ARRAY(SELECT id FROM recent_deal WHERE worker_id=f.b AND employer_id=ANY(f.payers) ORDER BY id),f.paid
        FROM funnel f
    UNION ALL
    SELECT 'CLONE',mailbox(email),array_agg(id ORDER BY id),'{}',0 FROM account GROUP BY 2 HAVING count(*)>1
$$;

-- Cảnh báo lưu lại theo UML: mới, đã xem, bỏ qua kèm lý do.
CREATE TABLE tb.risk_alert (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(), kind text NOT NULL, subject text NOT NULL,
    members uuid[] NOT NULL, contracts uuid[] NOT NULL, volume numeric NOT NULL,
    state text NOT NULL DEFAULT 'NEW' CHECK (state IN ('NEW','ACKNOWLEDGED','DISMISSED')),
    found_at timestamptz NOT NULL, reviewer_id uuid REFERENCES tb.member, reviewed_at timestamptz, reason text,
    UNIQUE (kind,subject), CHECK (state='NEW' OR reviewer_id IS NOT NULL),
    CHECK (state<>'DISMISSED' OR length(btrim(reason)) BETWEEN 10 AND 500));

-- Cảnh báo đã xử lý chỉ mở lại khi có thêm người, hoặc số hợp đồng mới nhiều bằng số đã xem. Nhờ vậy không báo lại hằng ngày.
CREATE FUNCTION tb.scan_risks() RETURNS bigint LANGUAGE plpgsql SECURITY DEFINER
SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE v_now timestamptz:=clock_timestamp(); v_new bigint;
BEGIN
    INSERT INTO risk_alert AS a(kind,subject,members,contracts,volume,found_at)
        SELECT s.*,v_now FROM risk_signals() s ORDER BY s.kind,s.subject
        ON CONFLICT (kind,subject) DO UPDATE SET members=excluded.members,contracts=excluded.contracts,volume=excluded.volume,
            state='NEW',found_at=CASE a.state WHEN 'NEW' THEN a.found_at ELSE v_now END
        WHERE CASE WHEN a.state='NEW' THEN (a.members,a.contracts) IS DISTINCT FROM (excluded.members,excluded.contracts)
            WHEN a.kind='CLONE' THEN NOT excluded.members <@ a.members
            ELSE (SELECT count(*) FROM unnest(excluded.contracts) x WHERE x<>ALL(a.contracts))>=cardinality(a.contracts) END;
    SELECT count(*) INTO v_new FROM risk_alert WHERE found_at=v_now;
    INSERT INTO notification(member_id,category,body)
        SELECT u.id,'RISK','Có '||count(*)||' dấu hiệu gian lận mới cần kiểm tra.'
        FROM account u JOIN risk_alert r ON r.found_at=v_now AND u.id<>ALL(r.members)
        WHERE u.role='ADMIN' AND u.active GROUP BY u.id;
    RETURN v_new;
END $$;

-- Quản trị viên không thấy và không tự xử lý cảnh báo về chính mình.
CREATE FUNCTION tb.risk_alerts(p_admin uuid) RETURNS jsonb LANGUAGE sql STABLE SECURITY DEFINER
SET search_path=pg_catalog,tb,pg_temp AS $$
    SELECT coalesce(jsonb_agg(jsonb_build_object('id',a.id,'kind',a.kind,'state',a.state,'volume',a.volume::text,'foundAt',a.found_at,
        'mailbox',CASE a.kind WHEN 'CLONE' THEN a.subject END,'reason',a.reason,'reviewer',
        (SELECT display_name FROM member_profile WHERE member_id=a.reviewer_id),'total',cardinality(a.contracts),
        'members',(SELECT jsonb_agg(jsonb_build_object('id',u.id,'name',p.display_name,'active',u.active) ORDER BY n)
            FROM unnest(a.members) WITH ORDINALITY m(id,n) JOIN account u ON u.id=m.id JOIN member_profile p ON p.member_id=m.id),
        'contracts',(SELECT jsonb_agg(jsonb_build_object('title',j.title,'amount',c.amount,'from',f.display_name,'to',t.display_name,
                'at',c.signed_at) ORDER BY c.signed_at DESC)
            FROM (SELECT * FROM contract WHERE id=ANY(a.contracts) ORDER BY signed_at DESC LIMIT 20) c
            JOIN job j ON j.id=c.job_id JOIN member_profile f ON f.member_id=c.employer_id JOIN member_profile t ON t.member_id=c.worker_id)
        ) ORDER BY a.state='NEW' DESC,a.found_at DESC,a.id),'[]')
    FROM (SELECT * FROM risk_alert WHERE p_admin<>ALL(members)
          AND EXISTS (SELECT FROM account WHERE id=p_admin AND role='ADMIN' AND active)
          ORDER BY state='NEW' DESC,found_at DESC,id LIMIT 200) a
$$;
CREATE FUNCTION tb.review_alert(p_admin uuid,p_id uuid,p_state text,p_reason text) RETURNS boolean
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    UPDATE risk_alert SET state=p_state,reason=p_reason,reviewer_id=p_admin,reviewed_at=clock_timestamp()
        WHERE id=p_id AND p_admin<>ALL(members) AND (state='NEW' OR state='ACKNOWLEDGED' AND p_state='DISMISSED')
          AND EXISTS (SELECT FROM account WHERE id=p_admin AND role='ADMIN' AND active);
    RETURN FOUND;
END $$;

REVOKE ALL ON FUNCTION tb.notice_group(text),tb.label_notice(),tb.inbox_changed(),tb.read_notice(uuid,bigint),
    tb.read_inbox(uuid,bigint),tb.notify_negotiation(),tb.notify_application(),tb.notify_booking(),
    tb.notify_report(),tb.notify_credential(),tb.send_reminders(),tb.risk_pairs(uuid),tb.risk_signals(),tb.scan_risks(),
    tb.risk_alerts(uuid),tb.review_alert(uuid,uuid,text,text) FROM PUBLIC;
