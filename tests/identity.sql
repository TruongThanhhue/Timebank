SET LOCAL plpgsql.check_asserts = on;
DO $test$
BEGIN
    ASSERT (SELECT count(*)=1 FROM tb.member_profile WHERE display_name='Tùng V8'
        AND preferred_skill='java' AND preferred_mode='ONLINE' AND show_employer AND bio='');
    ASSERT (SELECT label='Java (V8)' FROM tb.skill WHERE code='java');
    ASSERT NOT has_table_privilege('tb_app_test','tb.wallet','UPDATE');
    ASSERT NOT has_column_privilege('tb_app_test','tb.account','active','UPDATE');
    ASSERT NOT has_table_privilege('tb_app_test','tb.skill','INSERT');
    ASSERT NOT has_table_privilege('tb_chatbot','tb.account','SELECT');
    ASSERT NOT has_table_privilege('tb_chatbot','tb.password_reset_token','SELECT');
    RAISE NOTICE 'PASS V8 -> V9, permissions';
END $test$;
-- Gây lỗi có kiểm soát ở bước cuối đăng ký để chứng minh rollback cả ví và tài khoản.
CREATE FUNCTION tb.test_reject_profile() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF EXISTS (SELECT FROM tb.account WHERE id=NEW.member_id AND email='rollback@example.test') THEN
        RAISE EXCEPTION 'TEST_PROFILE_REJECTED';
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER test_reject_profile BEFORE INSERT ON tb.member_profile
    FOR EACH ROW EXECUTE FUNCTION tb.test_reject_profile();

-- Kiểm tra tệp và bản ghi cùng hoàn tác nếu bước ghi nhật ký không thành công.
CREATE FUNCTION tb.test_reject_file_audit() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.action = 'UPLOAD' AND EXISTS (
        SELECT FROM tb.credential_document WHERE id = NEW.document_id AND title = 'TEST_AUDIT_ROLLBACK'
    ) THEN
        RAISE EXCEPTION 'TEST_AUDIT_REJECTED';
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER test_reject_file_audit BEFORE INSERT ON tb.credential_access_log
    FOR EACH ROW EXECUTE FUNCTION tb.test_reject_file_audit();

INSERT INTO tb.skill(code,label) SELECT 'test-'||n,'Kỹ năng '||n FROM generate_series(1,31) n;
