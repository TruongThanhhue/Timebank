-- Chỉ chạy trên cụm tạm do tools/identity.ps1 tạo.
INSERT INTO tb.skill(code, label) VALUES ('java','Java (V8)');
INSERT INTO tb.member VALUES ('11111111-1111-4111-8111-111111111111');
INSERT INTO tb.account(id, email, password_hash, active)
VALUES ('11111111-1111-4111-8111-111111111111','legacy@example.test','fixture',false);
INSERT INTO tb.member_profile(member_id,display_name,preferred_skill,preferred_mode,show_employer)
VALUES ('11111111-1111-4111-8111-111111111111','Tùng V8','java','ONLINE',true);
