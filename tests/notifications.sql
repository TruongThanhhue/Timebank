\set ON_ERROR_STOP 1
BEGIN;
\ir old-limit.sql
SET LOCAL plpgsql.check_asserts=on;
SET LOCAL search_path=pg_catalog,tb,pg_temp;
-- Chính sách thử của tests/old-limit.sql cho phép tạo hai hợp đồng qua lại mà không cần nạp tiền.
CREATE FUNCTION pg_temp.person(mail text) RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE p uuid:=gen_random_uuid();
BEGIN
    INSERT INTO member VALUES(p);
    INSERT INTO member_profile(member_id,display_name) VALUES(p,'F15');
    INSERT INTO account(id,email,password_hash) VALUES(p,mail,'x');
    RETURN p;
END $$;
CREATE FUNCTION pg_temp.work(a uuid,b uuid) RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE j uuid; c uuid;
BEGIN
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price)
        VALUES (a,'Việc F15','Mô tả','java','ONLINE',0,20) RETURNING id INTO j;
    PERFORM apply_for_job(b,j);
    c:=hold(gen_random_uuid(),a,j,b,NULL);
    PERFORM progress(gen_random_uuid(),b,c,'START');
    PERFORM submit_file(gen_random_uuid(),b,c,'xong');
    RETURN c;
END $$;

DO $$
DECLARE
    a uuid:=pg_temp.person('f.15.test@gmail.com'); b uuid:=pg_temp.person('f15test+two@googlemail.com');
    admin uuid:=pg_temp.person('f15admin@example.test'); x uuid:=pg_temp.person('a.b@campus.test');
    y uuid:=pg_temp.person('ab@campus.test'); c uuid; booking_id uuid:=gen_random_uuid();
    t timestamptz:=date_bin('15 minutes',statement_timestamp(),timestamptz '2000-01-01')+interval '15 minutes';
BEGIN
    UPDATE account SET role='ADMIN' WHERE id=admin;
    ASSERT NOT EXISTS(SELECT FROM clone_hints(a)), 'thành viên thấy email';
    ASSERT EXISTS(SELECT FROM clone_hints(admin) WHERE mailbox='f15test@gmail.com' AND members @> ARRAY[a,b]),'Gmail';
    ASSERT NOT EXISTS(SELECT FROM clone_hints(admin) WHERE members @> ARRAY[x,y]),'khác dấu chấm ngoài Gmail';

    INSERT INTO booking(id,requester_id,recipient_id,title,skill_code,work_mode,starts_at,ends_at,status,created_at,updated_at)
        VALUES (booking_id,a,b,'Học nhóm','java','ONLINE',t,t+interval '1 hour','PENDING',now(),now());
    INSERT INTO booking_event VALUES(booking_id,0,a,'CREATE','PENDING',t,t+interval '1 hour',now());
    ASSERT EXISTS(SELECT FROM notification WHERE category='SCHEDULE' AND member_id=b AND body LIKE 'Lời mời%');
    PERFORM send_reminders();
    ASSERT NOT EXISTS(SELECT FROM notification WHERE reminder_key LIKE '%'||booking_id||'%'),'chưa chốt lịch';
    UPDATE booking SET status='CONFIRMED' WHERE id=booking_id;
    PERFORM send_reminders(); PERFORM send_reminders();
    ASSERT (SELECT count(*)=2 AND count(DISTINCT member_id)=2 FROM notification
            WHERE reminder_key LIKE '%'||booking_id||'%'),'nhắc cả hai, đúng một lần';

    c:=pg_temp.work(a,b);
    ASSERT EXISTS (SELECT FROM notification WHERE member_id=a AND category='WALLET' AND body LIKE '%−20%');
    UPDATE escrow SET submitted_at=now()-interval '47 hours' WHERE contract_id=c;
    PERFORM send_reminders(); PERFORM send_reminders();
    ASSERT (SELECT count(*)=2 AND count(DISTINCT member_id)=2 FROM notification WHERE reminder_key LIKE '%'||c||'%'),'nhắc hạn';
    PERFORM finish(gen_random_uuid(),a,c,'ACCEPT');
    ASSERT NOT EXISTS(SELECT FROM risk_pairs(admin) WHERE a IN(member_a,member_b)), 'chỉ thuê một chiều';
    c:=pg_temp.work(b,a);
    UPDATE escrow SET submitted_at=now()-interval '47 hours' WHERE contract_id=c;
    PERFORM open_dispute(gen_random_uuid(),a,c,'Đề nghị kiểm tra lại bài nộp');
    PERFORM send_reminders();
    ASSERT NOT EXISTS(SELECT FROM notification WHERE reminder_key LIKE '%'||c||'%'),'đóng băng không nhắc';
    c:=pg_temp.work(b,a);
    PERFORM finish(gen_random_uuid(),b,c,'ACCEPT');
    ASSERT EXISTS(SELECT FROM risk_pairs(admin) WHERE member_a=least(a,b) AND member_b=greatest(a,b)
        AND contracts=2 AND a_hired=1 AND b_hired=1 AND volume=40),'hai chiều 30 ngày';
    ASSERT NOT EXISTS(SELECT FROM suspects(b)) AND NOT EXISTS(SELECT FROM risk_pairs(a)), 'không lộ cho USER';
    UPDATE account SET role='USER' WHERE id=admin;
    ASSERT NOT EXISTS (SELECT FROM clone_hints(admin)) AND NOT EXISTS (SELECT FROM risk_pairs(admin)),'đã hạ quyền';
    ASSERT NOT has_table_privilege('tb_backend','tb.notification','UPDATE,INSERT,DELETE');
END $$;
ROLLBACK;
\echo PASS F15 inbox, reminders, wallet, bilateral contracts, mailbox rules, permissions
