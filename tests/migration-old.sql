-- Dữ liệu kiểu V7/V8 cho tests/migration.ps1: a2 đã nhận xu của a1 và đang có một ca còn giữ xu của a3. Chỉ chạy trên cụm tạm.
INSERT INTO tb.skill(code,label) VALUES ('java','Java cũ') ON CONFLICT DO NOTHING;
INSERT INTO tb.member(id) SELECT ('00000000-0000-4000-8000-0000000000a'||n)::uuid FROM generate_series(1,3) n;
INSERT INTO tb.job(id,employer_id,title,description,skill_code,required_level,work_mode,price) VALUES
    ('00000000-0000-4000-8000-0000000000b1','00000000-0000-4000-8000-0000000000a1','Tin cũ 1','Mô tả','java',0,'ONLINE',20),
    ('00000000-0000-4000-8000-0000000000b3','00000000-0000-4000-8000-0000000000a3','Tin cũ 3','Mô tả','java',0,'ONLINE',20);
SELECT tb.apply_for_job('00000000-0000-4000-8000-0000000000a2',id) FROM tb.job;
DO $$
DECLARE
    a1 uuid := '00000000-0000-4000-8000-0000000000a1';
    a2 uuid := '00000000-0000-4000-8000-0000000000a2';
    a3 uuid := '00000000-0000-4000-8000-0000000000a3';
    c uuid;
BEGIN
    c := tb.hold(gen_random_uuid(),a1,'00000000-0000-4000-8000-0000000000b1',a2);
    PERFORM tb.progress(gen_random_uuid(),a2,c,'START');
    PERFORM tb.progress(gen_random_uuid(),a2,c,'SUBMIT',gen_random_uuid());
    PERFORM tb.finish(gen_random_uuid(),a1,c,'ACCEPT');
    PERFORM tb.hold(gen_random_uuid(),a3,'00000000-0000-4000-8000-0000000000b3',a2);
END $$;
