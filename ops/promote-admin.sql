-- Cấp hoặc thu hồi quyền ADMIN. Chạy bằng chủ sở hữu migration (tài khoản quản trị CSDL),
-- KHÔNG chạy bằng tài khoản ứng dụng thuộc tb_backend. Không ghi email vào mã nguồn: truyền qua biến psql.
--
--   Admin đầu tiên (tài khoản phải đã đăng ký và đang hoạt động):
--     psql -X -v ON_ERROR_STOP=1 -v email=admin@congty.vn -v role=ADMIN -f ops/promote-admin.sql
--   Hạ về USER:
--     psql -X -v ON_ERROR_STOP=1 -v email=admin@congty.vn -v role=USER  -f ops/promote-admin.sql
--
-- Kết quả phải có đúng một dòng; không có dòng nào nghĩa là email chưa đăng ký hoặc đã bị khóa.
-- Trigger invalidate_sessions_on_role_change tự đổi dấu phiên: người đó cần đăng nhập lại.
UPDATE tb.account
   SET role = :'role'
 WHERE email = lower(:'email') AND active
RETURNING id, email, role;
