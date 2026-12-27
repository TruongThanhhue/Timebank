-- Chỉ chạy trong cụm tạm của identity.ps1 -Demo -DemoF08.
INSERT INTO tb.member(id) VALUES ('aaaaaaaa-0000-4000-8000-000000000001'),('aaaaaaaa-0000-4000-8000-000000000002');
INSERT INTO tb.account(id, email, password_hash) VALUES
    ('aaaaaaaa-0000-4000-8000-000000000001','admin1@example.test','$2a$10$rhFV9k/RmvzFRzG6idqup.fp3cE50z4QcnosfVK6Meq0NwlKTPaxS'),
    ('aaaaaaaa-0000-4000-8000-000000000002','binh@example.test','$2a$10$rhFV9k/RmvzFRzG6idqup.fp3cE50z4QcnosfVK6Meq0NwlKTPaxS');
INSERT INTO tb.member_profile(member_id, display_name) VALUES
    ('aaaaaaaa-0000-4000-8000-000000000001','Quản trị 1'),
    ('aaaaaaaa-0000-4000-8000-000000000002','Nguyễn Văn Bình');
UPDATE tb.account SET role='ADMIN' WHERE email='admin1@example.test';
INSERT INTO tb.job(employer_id,title,description,skill_code,required_level,work_mode,price,posted_at,deadline,max_applicants)
VALUES('aaaaaaaa-0000-4000-8000-000000000002','Hướng dẫn Java OOP trực tuyến',
    'Cần hướng dẫn về kế thừa và xử lý ngoại lệ trong Java.', 'java',0,'ONLINE',30,now(),now()+interval '1 day',2);

-- Hợp đồng 50 TimeCoin đã nộp bài giữa Bình (thuê) và Lan (làm), có sẵn chat, để thử tranh chấp.
INSERT INTO tb.member(id) VALUES ('aaaaaaaa-0000-4000-8000-000000000003');
INSERT INTO tb.account(id, email, password_hash) VALUES
    ('aaaaaaaa-0000-4000-8000-000000000003','lan@example.test','$2a$10$rhFV9k/RmvzFRzG6idqup.fp3cE50z4QcnosfVK6Meq0NwlKTPaxS');
INSERT INTO tb.member_profile(member_id, display_name) VALUES ('aaaaaaaa-0000-4000-8000-000000000003','Vũ Thị Lan');
DO $$
DECLARE binh uuid:='aaaaaaaa-0000-4000-8000-000000000002'; lan uuid:='aaaaaaaa-0000-4000-8000-000000000003';
    j uuid; room uuid; c uuid;
BEGIN
    PERFORM tb.confirm_email(binh);
    INSERT INTO tb.job(employer_id,title,description,skill_code,required_level,work_mode,price)
        VALUES(binh,'Viết báo cáo môn Java','Báo cáo 5 trang, có phần kết luận.','java',0,'ONLINE',50) RETURNING id INTO j;
    PERFORM tb.apply_for_job(lan,j);
    INSERT INTO tb.job_submission(job_id,worker_id,message,status,submitted_at)
        VALUES(j,lan,'Tôi nhận việc này.','ACCEPTED',now()) RETURNING id INTO room;
    c:=tb.hold(gen_random_uuid(),binh,j,lan);
    PERFORM tb.progress(gen_random_uuid(),lan,c,'START');
    INSERT INTO tb.negotiation_message(room_id,sender_id,body) VALUES
        (room,binh,'Bạn nhớ viết đủ phần kết luận nhé.'),(room,lan,'Phần kết luận tôi gửi trong tệp.');
    PERFORM tb.submit_file(gen_random_uuid(),lan,c,convert_to('Báo cáo Java. Phần kết luận: ...','UTF8'));
END $$;
