-- Nối một thành viên có từ V7 (chưa có tài khoản đăng nhập) với email của họ. Chạy bằng chủ sở hữu migration.
--
--   Xem ai chưa có tài khoản:
--     SELECT m.id, p.display_name FROM tb.member m LEFT JOIN tb.member_profile p ON p.member_id=m.id
--      WHERE NOT EXISTS (SELECT FROM tb.account a WHERE a.id=m.id);
--   Nối từng người, sau khi đã hỏi chính họ dùng email nào:
--     psql -X -1 -v ON_ERROR_STOP=1 -v member=<id> -v email=an@congty.vn -f ops/link-member.sql
--
-- '!' không phải mã băm nên chưa ai đăng nhập được. Người đó bấm "Quên mật khẩu" để nhận thư và tự đặt mật khẩu.
INSERT INTO tb.account(id,email,password_hash) VALUES (:'member', lower(:'email'), '!');
INSERT INTO tb.member_profile(member_id,display_name) VALUES (:'member','Thành viên') ON CONFLICT (member_id) DO NOTHING;
