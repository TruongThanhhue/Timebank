\set ON_ERROR_STOP 1
-- F02: cặp được ghép thì nộp đơn được thật, tìm chịu lỗi gõ, giờ rảnh chung, lời mời, quyền. Kết thúc bằng ROLLBACK.
BEGIN;
SET LOCAL plpgsql.check_asserts = on;
SET LOCAL search_path = pg_catalog,tb,pg_temp;
-- Chứng thực thật cần chữ ký của F11. Ở đây thay view bằng bảng tạm, ROLLBACK sẽ trả lại.
CREATE TABLE tb.fake_verified (id uuid,member_id uuid,skill_code text,level smallint,expires_at timestamptz);
CREATE OR REPLACE VIEW tb.verified_skill AS SELECT * FROM tb.fake_verified;
INSERT INTO skill VALUES('m-java','Lập trình Java','Test'),('m-logo','Thiết kế logo','Test');

CREATE FUNCTION pg_temp.person(p_name text,p_active boolean DEFAULT true) RETURNS uuid LANGUAGE sql AS $$
    WITH m AS (INSERT INTO member DEFAULT VALUES RETURNING id),
         a AS (INSERT INTO account(id,email,password_hash,active) SELECT id,id||'@matching.test','x',p_active FROM m)
    INSERT INTO member_profile(member_id,display_name) SELECT id,p_name FROM m RETURNING member_id
$$;
-- Nộp đơn thật qua cổng của F12 rồi hoàn tác. true: được nhận.
CREATE FUNCTION pg_temp.can_apply(p_worker uuid,p_job uuid) RETURNS boolean LANGUAGE plpgsql AS $$
BEGIN
    PERFORM reserve_job_application(p_worker,p_job,(SELECT revision FROM job WHERE id=p_job),'thử');
    PERFORM apply_for_job(p_worker,p_job);
    RAISE EXCEPTION SQLSTATE 'TB000';
EXCEPTION WHEN SQLSTATE 'TB000' THEN RETURN true; WHEN raise_exception OR SQLSTATE 'P1203' OR SQLSTATE 'P1202'
    OR SQLSTATE 'P1204' OR SQLSTATE 'P1205' THEN RETURN false;
END $$;

DO $$
DECLARE p uuid[]; j uuid[]; x uuid; w uuid; n integer; good integer:=0; pairs integer:=0;
BEGIN
    -- 1. 12 người, 30 tin ngẫu nhiên: đang mở, đã đóng, hết hạn, hết suất, đã chọn người, cần chứng thực, đã nộp đơn.
    PERFORM setseed(0.38);
    INSERT INTO proof_permit VALUES(pg_current_xact_id());       -- cho phép thử việc chuyên môn
    FOR n IN 1..12 LOOP p[n] := pg_temp.person('Người '||n); END LOOP;
    INSERT INTO fake_verified SELECT gen_random_uuid(),m,'m-java',1+floor(random()*3),now()+interval '1 year' FROM unnest(p) m WHERE random()<0.5;
    FOR n IN 1..30 LOOP
        INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price,max_applicants,deadline,open)
        VALUES(p[1+floor(random()*12)],'Việc '||n,'M','m-java','ONLINE',greatest(0,floor(random()*6)-2),20,1+floor(random()*2),
               now()+CASE WHEN random()<0.15 THEN interval '-1 h' ELSE interval '1 day' END,random()>0.1) RETURNING id INTO x;
        j[n] := x;
        FOR w IN SELECT m FROM unnest(p) m WHERE random()<0.12 AND m<>(SELECT employer_id FROM job WHERE id=x) LOOP
            BEGIN                                               -- đơn nộp hôm qua để không chạm hạn mức 5 đơn một ngày
                INSERT INTO job_submission(job_id,worker_id,message,status,submitted_at) VALUES(x,w,'cũ','SUBMITTED',now()-interval '1 day');
                PERFORM apply_for_job(w,x);
                IF random()<0.4 THEN UPDATE job_submission SET status=(ARRAY['ACCEPTED','REJECTED','WITHDRAWN'])[1+floor(random()*3)] WHERE job_id=x AND worker_id=w; END IF;
            EXCEPTION WHEN raise_exception OR SQLSTATE 'P1207' OR unique_violation THEN NULL; END;
        END LOOP;
    END LOOP;
    FOR n IN 1..30 LOOP FOREACH w IN ARRAY p LOOP
        pairs := pairs+1;
        IF pg_temp.can_apply(w,j[n]) THEN good := good+1; END IF;
        ASSERT pg_temp.can_apply(w,j[n]) = EXISTS(SELECT FROM match_pair WHERE job_id=j[n] AND worker_id=w),
            format('lệch với F12: người %s, tin %s, %s',array_position(p,w),n,(SELECT state FROM job_board WHERE id=j[n]));
    END LOOP; END LOOP;
    ASSERT good BETWEEN 50 AND pairs-50,format('dữ liệu thử quá lệch: %s/%s',good,pairs);
    RAISE NOTICE 'PASS F02 cặp ghép trùng khớp luật nộp đơn: %/% cặp nộp được',good,pairs;

    -- 2. Tài khoản đã khóa, cả hai phía, không xuất hiện.
    w := pg_temp.person('Bị khóa',false);
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price,max_applicants,deadline)
        VALUES(w,'Tin của người bị khóa','M','m-java','ONLINE',0,20,5,now()+interval '1 day') RETURNING id INTO x;
    ASSERT NOT EXISTS(SELECT FROM match_pair WHERE worker_id=w OR job_id=x),'tài khoản khóa';
END $$;

DO $$
DECLARE boss uuid:=pg_temp.person('Chủ'); w uuid:=pg_temp.person('Thợ'); x uuid; logo uuid; near uuid[]; q text; n bigint;
BEGIN
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price,max_applicants,deadline)
        VALUES(boss,'Gia sư môn Java buổi tối','Ôn kế thừa và đa hình','m-java','ONLINE',0,30,5,now()+interval '1 day') RETURNING id INTO x;
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price,max_applicants,deadline)
        VALUES(boss,'Vẽ biểu trưng câu lạc bộ','Cần bộ nhận diện','m-logo','ONLINE',0,30,5,now()+interval '1 day') RETURNING id INTO logo;
    -- 3. Tìm: đúng, bỏ dấu, đảo từ, gõ sai, dính chữ, theo mô tả, theo tên kỹ năng, có từ đệm. Chuỗi rỗng và chuỗi vô nghĩa không trả gì.
    FOREACH q IN ARRAY ARRAY['Gia sư Java','gia su java','java gia sư','gia su jvaa','giasu java','đa hình','lap trinh java',
            'tôi cần hỏi đa hình là gì'] LOOP
        ASSERT x IN (SELECT find_jobs(q,w)) AND logo NOT IN (SELECT find_jobs(q,w)),'tìm: '||q;
    END LOOP;
    -- Tin thứ hai cũng là gia sư: đủ từ thì chỉ ra tin Java, không kéo theo tin gần giống.
    UPDATE job SET title='Gia sư vẽ biểu trưng' WHERE id=logo;
    ASSERT logo IN (SELECT find_jobs('gia su',w)) AND logo NOT IN (SELECT find_jobs('gia su java',w)),'đủ từ được ưu tiên';
    ASSERT NOT EXISTS(SELECT find_jobs('',w)) AND NOT EXISTS(SELECT find_jobs(NULL,w)) AND NOT EXISTS(SELECT find_jobs('qzxwv',w)),'tìm vô nghĩa';
    -- Thêm tin trùng khít câu gõ sai mà tôi không nộp được (của tôi, đã đóng): kết quả phải giữ nguyên.
    SELECT array_agg(f ORDER BY f) INTO near FROM find_jobs('gia su jvaa',w) f;
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price,max_applicants,deadline,open)
        SELECT o,'Gia su jvaa','Trùng khít câu gõ sai','m-java','ONLINE',0,30,5,now()+interval '1 day',v FROM (VALUES(w,true),(boss,false)) t(o,v);
    ASSERT x=ANY(near) AND near=(SELECT array_agg(f ORDER BY f) FROM find_jobs('gia su jvaa',w) f),'tin không nộp được che mất tin gần giống';

    -- 4. Giờ rảnh chung: cần cả hai cùng rảnh ít nhất một giờ trong 14 ngày tới.
    ASSERT NOT EXISTS(SELECT free_with(boss,ARRAY[w])),'chưa khai lịch';
    INSERT INTO availability(member_id,starts_at,ends_at) VALUES(boss,now()+interval '1 day',now()+interval '1 day 3 h'),
        (w,now()+interval '1 day 2 h 30 min',now()+interval '1 day 5 h');
    ASSERT NOT EXISTS(SELECT free_with(boss,ARRAY[w])),'mới chung 30 phút';
    INSERT INTO availability(member_id,starts_at,ends_at) VALUES(w,now()+interval '1 day',now()+interval '1 day 1 h');
    ASSERT w IN (SELECT free_with(boss,ARRAY[w])) AND boss IN (SELECT free_with(w,ARRAY[boss])),'chung đủ một giờ';

    -- 5. Lời mời báo đúng người, đúng một lần.
    SELECT count(*) INTO n FROM notification WHERE member_id=w;
    INSERT INTO job_invite(job_id,worker_id) VALUES(x,w);
    ASSERT (SELECT count(*) FROM notification WHERE member_id=w)=n+1,'báo lời mời';
    ASSERT (SELECT invited FROM match_pair WHERE job_id=x AND worker_id=w),'đánh dấu đã mời';
END $$;

-- 6. free_with tính một lần cho cả nhóm, kết quả phải trùng với cách hỏi F04 từng cặp. Lịch ngẫu nhiên, có cả giờ bận.
DO $$ DECLARE p uuid[]; a uuid; t timestamptz; yes integer:=0; no integer:=0; expect uuid[]; BEGIN
    PERFORM setseed(0.14);
    FOR n IN 1..20 LOOP
        p[n] := pg_temp.person('Lịch '||n);
        FOR k IN 1..6 LOOP
            t := date_trunc('hour',now())+(floor(random()*98)-2)*interval '5 h';  -- từ 10 giờ trước tới 20 ngày sau
            INSERT INTO availability(member_id,starts_at,ends_at,busy)
                VALUES(p[n],t,t+(1+floor(random()*12))*interval '15 min',random()<0.3) ON CONFLICT DO NOTHING;
        END LOOP;
    END LOOP;
    FOREACH a IN ARRAY p LOOP
        SELECT coalesce(array_agg(o ORDER BY o),'{}') INTO expect FROM unnest(p) o WHERE EXISTS (
            SELECT FROM scheduling_common_free(a,o,now(),now()+interval '14 days',NULL) WHERE ends_at-starts_at>=interval '1 hour');
        ASSERT expect=(SELECT coalesce(array_agg(o ORDER BY o),'{}') FROM free_with(a,p) o),'lệch với F04';
        yes := yes+cardinality(expect); no := no+20-cardinality(expect);
    END LOOP;
    ASSERT yes>20 AND no>20,format('dữ liệu thử quá lệch: %s có, %s không',yes,no);
END $$;

-- 7. Quyền tối thiểu của ứng dụng.
DO $$ BEGIN
    ASSERT has_table_privilege('tb_backend','tb.match_pair','SELECT') AND has_function_privilege('tb_backend','tb.find_jobs(text,uuid)','EXECUTE')
        AND has_function_privilege('tb_backend','tb.free_with(uuid,uuid[])','EXECUTE');
    ASSERT NOT has_table_privilege('tb_backend','tb.search_doc','SELECT'),'không đọc thẳng chỉ mục';
    ASSERT NOT has_table_privilege('tb_backend','tb.job_invite','DELETE') AND NOT has_table_privilege('tb_backend','tb.job_invite','UPDATE'),'không sửa lời mời';
    ASSERT NOT has_table_privilege('tb_chatbot','tb.match_pair','SELECT') AND NOT has_function_privilege('tb_chatbot','tb.find_jobs(text,uuid)','EXECUTE')
        AND NOT has_function_privilege('tb_chatbot','tb.free_with(uuid,uuid[])','EXECUTE');
END $$;
ROLLBACK;
