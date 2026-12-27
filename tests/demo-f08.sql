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
