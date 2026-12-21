-- PR07: phân quyền USER/ADMIN. Nâng cấp từ V9; giữ nguyên tài khoản, ví, hồ sơ hiện có.
-- Dấu phiên (tb.account.session_stamp) và hàm tb.rotate_session_stamp() đã có từ V9; V10 chỉ tái sử dụng.

ALTER TABLE tb.account
    ADD COLUMN role varchar(20) NOT NULL DEFAULT 'USER',
    ADD CONSTRAINT account_role_check CHECK (role IN ('USER', 'ADMIN'));

-- Tài khoản mới luôn là USER, kể cả khi mã ứng dụng có lỗi. Quyền ADMIN chỉ cấp bằng UPDATE
-- (ops/promote-admin.sql do chủ sở hữu migration chạy). Tài khoản ứng dụng không có quyền
-- INSERT hay UPDATE cột role; xem ops/grants.sql.
CREATE FUNCTION tb.account_new_must_be_user() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog, pg_temp AS $$
BEGIN
    IF NEW.role <> 'USER' THEN
        RAISE EXCEPTION 'tài khoản mới chỉ được tạo với vai trò USER' USING ERRCODE = 'check_violation';
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER account_new_must_be_user BEFORE INSERT ON tb.account
FOR EACH ROW EXECUTE FUNCTION tb.account_new_must_be_user();

-- Đổi vai trò làm mọi JWT đang lưu hành của tài khoản đó mất hiệu lực (cùng cơ chế với đổi mật khẩu).
CREATE TRIGGER invalidate_sessions_on_role_change BEFORE UPDATE OF role ON tb.account
FOR EACH ROW WHEN (OLD.role IS DISTINCT FROM NEW.role)
EXECUTE FUNCTION tb.rotate_session_stamp();
