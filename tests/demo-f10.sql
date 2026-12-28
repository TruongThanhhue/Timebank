-- Dữ liệu giả. Chỉ nạp vào cụm PostgreSQL tạm của tools/identity.ps1 -DemoF10.
SET LOCAL TIME ZONE 'Asia/Ho_Chi_Minh';
DO $$
DECLARE
    ha uuid := (SELECT id FROM tb.account WHERE email='ha@demo.test');
    nam uuid := (SELECT id FROM tb.account WHERE email='nam@demo.test');
    an_id uuid := gen_random_uuid();
    morning timestamptz := (current_date+1)+time '09:00';
    evening timestamptz := (current_date+1)+time '19:00';
BEGIN
    INSERT INTO tb.member(id) VALUES(an_id);
    INSERT INTO tb.member_profile(member_id,display_name) VALUES(an_id,'Trần Minh An');
    INSERT INTO tb.account(id,email,password_hash) SELECT an_id,'an@demo.test',password_hash FROM tb.account WHERE id=nam;
    PERFORM tb.confirm_email(an_id);
    UPDATE tb.member_profile SET show_employer=true WHERE member_id=ha;
    UPDATE tb.member_profile SET preferred_skill='java',preferred_mode='ONLINE' WHERE member_id=nam;
    INSERT INTO tb.member_skill(member_id,skill_code,self_declared_level) VALUES(ha,'java',2),(nam,'java',1);
    INSERT INTO tb.availability(member_id,starts_at,ends_at) VALUES
        (nam,evening,evening+interval '2 hours'),(an_id,morning,morning+interval '2 hours'),
        (ha,evening,evening+interval '1 hour');
    PERFORM tb.assistant_offer(ha,'java','Kèm Java cơ bản','ONLINE',25,true,true);
    PERFORM tb.assistant_slot(ha,id,evening,evening+interval '1 hour') FROM tb.job
        WHERE employer_id=ha AND title IN ('Ôn Java OOP cuối kỳ','Học Python cho người mới');
    PERFORM tb.assistant_slot(ha,id,evening+interval '1 hour',evening+interval '2 hours') FROM tb.job
        WHERE employer_id=ha AND title='Làm poster cho đêm nhạc';
    PERFORM tb.assistant_slot(ha,id,morning,morning+interval '1 hour') FROM tb.job
        WHERE employer_id=ha AND title IN ('Sửa lỗi bài tập lớn Java Swing','Dạy Spring Boot cơ bản');
END $$;
