-- Chạy bằng chủ sở hữu migration trên cụm tạm của tools/identity.ps1, sau tests/identity.sql.
-- Kiểm tra V10 ở tầng cơ sở dữ liệu và tạo tài khoản quản trị mẫu cho IdentityHttpTest.
SET LOCAL plpgsql.check_asserts = on;

-- Tài khoản quản trị mẫu (mật khẩu TrangThai123, băm BCrypt). Tạo bằng USER rồi nâng quyền như quy trình thật.
INSERT INTO tb.member(id) VALUES
    ('aaaaaaaa-0000-4000-8000-000000000001'),
    ('aaaaaaaa-0000-4000-8000-000000000002'),
    ('aaaaaaaa-0000-4000-8000-000000000003');
INSERT INTO tb.account(id, email, password_hash) VALUES
    ('aaaaaaaa-0000-4000-8000-000000000001','admin1@example.test','$2a$10$rhFV9k/RmvzFRzG6idqup.fp3cE50z4QcnosfVK6Meq0NwlKTPaxS'),
    ('aaaaaaaa-0000-4000-8000-000000000002','admin2@example.test','$2a$10$rhFV9k/RmvzFRzG6idqup.fp3cE50z4QcnosfVK6Meq0NwlKTPaxS'),
    ('aaaaaaaa-0000-4000-8000-000000000003','admin3@example.test','$2a$10$rhFV9k/RmvzFRzG6idqup.fp3cE50z4QcnosfVK6Meq0NwlKTPaxS');
INSERT INTO tb.member_profile(member_id, display_name) VALUES
    ('aaaaaaaa-0000-4000-8000-000000000001','Quản trị 1'),
    ('aaaaaaaa-0000-4000-8000-000000000002','Quản trị 2'),
    ('aaaaaaaa-0000-4000-8000-000000000003','Quản trị 3');

-- Thành viên đã kiếm được 48 TimeCoin, cùng mật khẩu, cho frontend/reward-check.cjs (F05).
INSERT INTO tb.member(id) VALUES ('aaaaaaaa-0000-4000-8000-000000000005');
INSERT INTO tb.account(id, email, password_hash) VALUES
    ('aaaaaaaa-0000-4000-8000-000000000005','f05@example.test','$2a$10$rhFV9k/RmvzFRzG6idqup.fp3cE50z4QcnosfVK6Meq0NwlKTPaxS');
INSERT INTO tb.member_profile(member_id, display_name) VALUES ('aaaaaaaa-0000-4000-8000-000000000005','Phạm Gia Hân');
SELECT tb.test_earn('aaaaaaaa-0000-4000-8000-000000000005');
-- Người thuê và người làm vừa xong một hợp đồng, cùng mật khẩu, cho frontend/ratings-check.cjs (F07).
INSERT INTO tb.member(id) VALUES ('aaaaaaaa-0000-4000-8000-000000000006'),('aaaaaaaa-0000-4000-8000-000000000007');
INSERT INTO tb.account(id, email, password_hash) VALUES
    ('aaaaaaaa-0000-4000-8000-000000000006','f07-thue@example.test','$2a$10$rhFV9k/RmvzFRzG6idqup.fp3cE50z4QcnosfVK6Meq0NwlKTPaxS'),
    ('aaaaaaaa-0000-4000-8000-000000000007','f07-lam@example.test','$2a$10$rhFV9k/RmvzFRzG6idqup.fp3cE50z4QcnosfVK6Meq0NwlKTPaxS');
INSERT INTO tb.member_profile(member_id, display_name) VALUES
    ('aaaaaaaa-0000-4000-8000-000000000006','Trần Hải Đăng'),
    ('aaaaaaaa-0000-4000-8000-000000000007','Lê Thu Hà');
SELECT tb.test_finished('aaaaaaaa-0000-4000-8000-000000000006','aaaaaaaa-0000-4000-8000-000000000007',0);

-- Người thuê đã xác minh email nên có 50 coin để đăng tin, cùng mật khẩu, cho các kịch bản trong frontend.
INSERT INTO tb.member(id) SELECT ('aaaaaaaa-0000-4000-8000-0000000001'||to_char(n,'FM00'))::uuid FROM generate_series(1,20) n;
INSERT INTO tb.account(id, email, password_hash) SELECT ('aaaaaaaa-0000-4000-8000-0000000001'||to_char(n,'FM00'))::uuid,
    'thue'||n||'@example.test','$2a$10$rhFV9k/RmvzFRzG6idqup.fp3cE50z4QcnosfVK6Meq0NwlKTPaxS' FROM generate_series(1,20) n;
INSERT INTO tb.member_profile(member_id, display_name)
    SELECT id,'Người thuê '||substr(email,5,length(email)-17) FROM tb.account WHERE email LIKE 'thue%@example.test';
SELECT tb.confirm_email(id) FROM tb.account WHERE email LIKE 'thue%@example.test';
DELETE FROM tb.notification WHERE member_id IN (SELECT id FROM tb.account WHERE email LIKE 'thue%@example.test'); -- hộp thư trống như người mới

-- Stable jobs for the signed skill HTTP/JDBC tests.
INSERT INTO tb.job(id,employer_id,title,description,skill_code,required_level,work_mode,price)
    SELECT ('bbbbbbbb-1111-4000-8000-00000000000'||n)::uuid,
        CASE WHEN n=1 THEN 'aaaaaaaa-0000-4000-8000-000000000002'::uuid
             ELSE 'aaaaaaaa-0000-4000-8000-000000000001'::uuid END,'PR10','Demo','java',n,'ONLINE',10
    FROM generate_series(1,3) n;

-- Hai bên của một hợp đồng đã nộp bài, cùng mật khẩu, cho phần tranh chấp trong frontend/disputes-check.cjs (F08).
INSERT INTO tb.member(id) VALUES ('aaaaaaaa-0000-4000-8000-000000000008'),('aaaaaaaa-0000-4000-8000-000000000009');
INSERT INTO tb.account(id, email, password_hash) VALUES
    ('aaaaaaaa-0000-4000-8000-000000000008','f08-thue@example.test','$2a$10$rhFV9k/RmvzFRzG6idqup.fp3cE50z4QcnosfVK6Meq0NwlKTPaxS'),
    ('aaaaaaaa-0000-4000-8000-000000000009','f08-lam@example.test','$2a$10$rhFV9k/RmvzFRzG6idqup.fp3cE50z4QcnosfVK6Meq0NwlKTPaxS');
INSERT INTO tb.member_profile(member_id, display_name) VALUES
    ('aaaaaaaa-0000-4000-8000-000000000008','Đỗ Quang Minh'),
    ('aaaaaaaa-0000-4000-8000-000000000009','Vũ Thị Lan');
SELECT tb.test_submitted('aaaaaaaa-0000-4000-8000-000000000008','aaaaaaaa-0000-4000-8000-000000000009');
INSERT INTO tb.negotiation_message(room_id,sender_id,body)
    SELECT id,worker_id,'Bài còn thiếu phần kết, tối nay tôi gửi thêm.' FROM tb.job_submission
    WHERE worker_id='aaaaaaaa-0000-4000-8000-000000000009';

-- CHỈ CHO CỤM THỬ (không nằm trong migration): để IdentityHttpTest mô phỏng ops/promote-admin.sql
-- giữa chừng (TC13) mà không phải cấp cho tài khoản ứng dụng quyền UPDATE cột role.
CREATE FUNCTION tb.test_set_role(p_email text, p_role text) RETURNS integer
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog, pg_temp AS $$
DECLARE n integer;
BEGIN
    UPDATE tb.account SET role = p_role WHERE email = p_email;
    GET DIAGNOSTICS n = ROW_COUNT;
    RETURN n;
END $$;
REVOKE ALL ON FUNCTION tb.test_set_role(text, text) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION tb.test_set_role(text, text) TO tb_app_test;

DO $test$
DECLARE
    s0 uuid; s1 uuid; s2 uuid; s3 uuid; r text; st uuid;
BEGIN
    -- Nâng cấp từ V9: tài khoản có sẵn thành USER và vẫn nguyên dữ liệu
    ASSERT (SELECT role = 'USER' FROM tb.account WHERE email = 'legacy@example.test');
    ASSERT NOT EXISTS (SELECT FROM tb.account WHERE role NOT IN ('USER','ADMIN'));

    -- Ứng dụng (tb_backend) chỉ đọc vai trò, không ghi và không đổi dấu phiên
    ASSERT has_column_privilege('tb_app_test','tb.account','role','SELECT');
    ASSERT NOT has_column_privilege('tb_app_test','tb.account','role','UPDATE');
    ASSERT NOT has_column_privilege('tb_app_test','tb.account','role','INSERT');
    ASSERT NOT has_column_privilege('tb_app_test','tb.account','session_stamp','UPDATE');

    -- Tài khoản mới không thể là ADMIN, dù chèn bằng chủ sở hữu bảng
    BEGIN
        INSERT INTO tb.member(id) VALUES ('bbbbbbbb-0000-4000-8000-000000000001');
        INSERT INTO tb.account(id,email,password_hash,role)
        VALUES ('bbbbbbbb-0000-4000-8000-000000000001','evil@example.test','x','ADMIN');
        ASSERT false, 'chèn tài khoản ADMIN phải bị chặn';
    EXCEPTION WHEN check_violation THEN NULL;
    END;
    -- Vai trò ngoài USER/ADMIN bị CHECK chặn
    BEGIN
        UPDATE tb.account SET role = 'ROOT' WHERE email = 'legacy@example.test';
        ASSERT false, 'vai trò lạ phải bị chặn';
    EXCEPTION WHEN check_violation THEN NULL;
    END;

    -- Tài khoản ứng dụng không tự nâng quyền được (cả UPDATE lẫn INSERT)
    SET LOCAL ROLE tb_app_test;
    BEGIN
        UPDATE tb.account SET role = 'ADMIN' WHERE email = 'admin1@example.test';
        ASSERT false, 'ứng dụng không được UPDATE role';
    EXCEPTION WHEN insufficient_privilege THEN NULL;
    END;
    RESET ROLE;

    -- Dấu phiên chỉ xoay khi vai trò thực sự đổi (cùng truy vấn với SessionRegistry.activeSession)
    UPDATE tb.account SET role = 'USER' WHERE email = 'admin1@example.test';
    SELECT session_stamp INTO s0 FROM tb.account WHERE email = 'admin1@example.test';
    UPDATE tb.account SET role = 'ADMIN' WHERE email = 'admin1@example.test';
    SELECT session_stamp INTO s1 FROM tb.account WHERE email = 'admin1@example.test';
    ASSERT s0 IS DISTINCT FROM s1, 'nâng quyền phải đổi dấu phiên';
    UPDATE tb.account SET role = 'ADMIN' WHERE email = 'admin1@example.test';
    SELECT session_stamp INTO s2 FROM tb.account WHERE email = 'admin1@example.test';
    ASSERT s1 = s2, 'gán lại cùng vai trò không đổi dấu phiên';
    UPDATE tb.account SET role = 'USER' WHERE email = 'admin1@example.test';
    SELECT session_stamp, role INTO s3, r FROM tb.account WHERE email = 'admin1@example.test' AND active;
    ASSERT s3 IS DISTINCT FROM s2 AND r = 'USER', 'hạ quyền đổi dấu phiên, vai trò mới có hiệu lực ngay';
    UPDATE tb.account SET role = 'ADMIN' WHERE email = 'admin1@example.test';

    -- Cơ chế đổi mật khẩu của V9 vẫn hoạt động song song
    SELECT session_stamp INTO s0 FROM tb.account WHERE email = 'admin2@example.test';
    UPDATE tb.account SET password_hash = password_hash || 'x' WHERE email = 'admin2@example.test';
    SELECT session_stamp INTO st FROM tb.account WHERE email = 'admin2@example.test';
    ASSERT s0 IS DISTINCT FROM st;
    UPDATE tb.account SET password_hash = '$2a$10$rhFV9k/RmvzFRzG6idqup.fp3cE50z4QcnosfVK6Meq0NwlKTPaxS' WHERE email = 'admin2@example.test';

    UPDATE tb.account SET role = 'ADMIN' WHERE email IN ('admin2@example.test', 'admin3@example.test');
    ASSERT (SELECT count(*) = 3 FROM tb.account WHERE role = 'ADMIN');
    ASSERT NOT has_function_privilege('tb_backend', 'tb.test_set_role(text,text)', 'EXECUTE');
    RAISE NOTICE 'PASS V10: vai trò mặc định, quyền tối thiểu, dấu phiên xoay khi đổi vai trò';
END $test$;
