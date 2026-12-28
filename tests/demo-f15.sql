-- Tài khoản và dữ liệu minh họa. Chỉ dùng trên PostgreSQL tạm của tools/identity.ps1 -DemoF15.
SET LOCAL search_path=pg_catalog,tb,pg_temp;
CREATE FUNCTION pg_temp.f15_user(mail text, display text) RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE p uuid:=gen_random_uuid();
BEGIN
    INSERT INTO member VALUES(p);
    INSERT INTO member_profile(member_id,display_name) VALUES(p,display);
    INSERT INTO account(id,email,password_hash) VALUES(p,mail,'$2a$10$rhFV9k/RmvzFRzG6idqup.fp3cE50z4QcnosfVK6Meq0NwlKTPaxS');
    PERFORM confirm_email(p);
    RETURN p;
END $$;
CREATE FUNCTION pg_temp.f15_paid(boss uuid,worker uuid,caption text,cost bigint) RETURNS void LANGUAGE plpgsql AS $$
DECLARE j uuid; c uuid;
BEGIN
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price)
    VALUES(boss,caption,'Bài tập thực hành','java','ONLINE',0,cost) RETURNING id INTO j;
    PERFORM apply_for_job(worker,j);
    c:=hold(gen_random_uuid(),boss,j,worker,NULL);
    PERFORM progress(gen_random_uuid(),worker,c,'START');
    PERFORM submit_file(gen_random_uuid(),worker,c,'Bài tập');
    PERFORM finish(gen_random_uuid(),boss,c,'ACCEPT');
END $$;
DO $$
DECLARE
    mai uuid:=pg_temp.f15_user('mai@demo.test','Nguyễn Chi Mai');
    bao uuid:=pg_temp.f15_user('bao@demo.test','Trần Gia Bảo');
    admin uuid:=pg_temp.f15_user('admin@demo.test','Quản trị viên');
    gom uuid:=pg_temp.f15_user('gom@demo.test','Lê Gom Xu');
    j uuid; room uuid;
    t timestamptz:=date_bin('15 minutes',statement_timestamp(),timestamptz '2000-01-01')+interval '15 minutes';
BEGIN
    PERFORM pg_temp.f15_user('mai+lop@demo.test','Mai Lớp Java');
    UPDATE account SET role='ADMIN' WHERE id=admin;
    PERFORM pg_temp.f15_paid(mai,bao,'Ôn lập trình hướng đối tượng',25);
    PERFORM pg_temp.f15_paid(bao,mai,'Thực hành Java Swing',35);
    PERFORM read_inbox(mai,(SELECT max(id) FROM notification WHERE member_id=mai));
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price,max_applicants,deadline)
        VALUES(mai,'Hướng dẫn Java cơ bản','Ôn tập trước kỳ thi','java','ONLINE',0,30,3,now()+interval '3 days') RETURNING id INTO j;
    room:=reserve_job_application(bao,j,0,'Mình có thể hỗ trợ.');
    PERFORM apply_for_job(bao,j);
    INSERT INTO negotiation_message(room_id,sender_id,body,hours,price,starts_at,status)
        VALUES(room,bao,'Đề xuất học nhóm',2,30,t+interval '2 days','PENDING');
    INSERT INTO booking(id,requester_id,recipient_id,title,skill_code,work_mode,starts_at,ends_at,status,created_at,updated_at)
        VALUES(gen_random_uuid(),mai,bao,'Thực hành Java cùng Bảo','java','ONLINE',t,t+interval '1 hour','CONFIRMED',now(),now());
    FOR i IN 1..3 LOOP -- ba tài khoản tiêu gần hết xu chào mừng cho cùng một người
        PERFORM pg_temp.f15_paid(pg_temp.f15_user('phu'||i||'@demo.test','Tài khoản phụ '||i),gom,'Việc nhỏ số '||i,45);
    END LOOP;
    PERFORM send_reminders();
    PERFORM scan_risks();
END $$;
