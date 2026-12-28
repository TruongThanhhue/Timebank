-- F10: hàm xếp hạng tb.rankings, quyền của ứng dụng, giao dịch chỉ đọc. Mọi dữ liệu được hoàn tác ở cuối.
\set ON_ERROR_STOP 1
BEGIN;
SET LOCAL plpgsql.check_asserts = on;
SET LOCAL search_path = pg_catalog,tb,pg_temp;

INSERT INTO member VALUES('eeeeeeee-0000-4000-8000-0000000000aa');
INSERT INTO member_profile(member_id,display_name) VALUES('eeeeeeee-0000-4000-8000-0000000000aa','Chủ tin');
INSERT INTO account(id,email,password_hash) VALUES('eeeeeeee-0000-4000-8000-0000000000aa','chu@assistant.test','x');
CREATE FUNCTION pg_temp.job(p_title text,p_skill text DEFAULT 'java',p_deadline timestamptz DEFAULT now()+interval '1 day') RETURNS uuid LANGUAGE sql AS $$
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price,max_applicants,deadline)
    VALUES('eeeeeeee-0000-4000-8000-0000000000aa',p_title,'Mô tả',p_skill,'ONLINE',0,10,5,p_deadline) RETURNING id $$;
-- Tìm bằng các từ, từ một âm tiết không dấu cách thì nhẹ như Speller.units. p_vector để trống là không dùng nhánh vector.
CREATE FUNCTION pg_temp.find(p_kind text,p_jobs uuid[],p_units text[],p_model text DEFAULT NULL,p_vector real[] DEFAULT NULL)
RETURNS TABLE(branch text,ref uuid,score float8) LANGUAGE sql AS $$
    SELECT * FROM rankings(p_kind,p_jobs,array_to_string(p_units,' '),p_units,
        ARRAY(SELECT CASE WHEN u ~ '^[^aeiouy ]*[aeiouy]+[^aeiouy ]*$' THEN 0.2 ELSE 1 END FROM unnest(p_units) WITH ORDINALITY x(u,n) ORDER BY n),p_model,p_vector) $$;
-- Các tin đứng đầu một nhánh, nối bằng dấu |
CREATE FUNCTION pg_temp.top(p_branch text,p_jobs uuid[],VARIADIC p_units text[]) RETURNS text LANGUAGE sql AS $$
    SELECT coalesce(string_agg(j.title,'|' ORDER BY r.score DESC),'') FROM pg_temp.find('JOB',p_jobs,p_units) r JOIN job j ON j.id=r.ref WHERE r.branch=p_branch $$;

DO $$ DECLARE java uuid := pg_temp.job('Dạy Java'); poster uuid := pg_temp.job('Vẽ áp phích','design'); python uuid := pg_temp.job('Dạy Python','python');
    late uuid := pg_temp.job('Dạy Java gấp','java',now()+interval '1 day'); chart uuid := pg_temp.job('Vẽ sơ đồ','excel'); al uuid[]; doc uuid; rev uuid;
BEGIN
    al := ARRAY[java,poster,python,late];

    -- 1. Trùng từ, kể cả từ gần nghĩa của kỹ năng. Từ hiếm nặng hơn từ có ở nhiều tin.
    ASSERT pg_temp.top('TEXT',ARRAY[java,poster,python],'java')='Dạy Java','trùng chữ';
    ASSERT pg_temp.top('TEXT',ARRAY[java,python],'day','java')='Dạy Java','chỉ trùng từ chung "dạy" thì không đủ';
    ASSERT pg_temp.top('TEXT',al,'poster')='Vẽ áp phích','gần nghĩa: poster là việc thiết kế, dù tin không có chữ poster';
    ASSERT pg_temp.top('TEXT',ARRAY[java,python],'minh','can','nguoi','biet','java','de','hoc','cuoi','ky')='Dạy Java','câu dài vẫn phải ra';
    UPDATE job SET description='Có cả phần vẽ sơ đồ' WHERE id=python;
    ASSERT (SELECT max(score) FILTER (WHERE ref=chart)=2*max(score) FILTER (WHERE ref=python) FROM pg_temp.find('JOB',ARRAY[chart,python],ARRAY['so do'])),'trùng ở mô tả chỉ được nửa điểm';

    -- 2. Lọc trước, xếp hạng sau: tin ngoài danh sách không bao giờ lọt vào, dù trùng hoàn toàn.
    ASSERT pg_temp.top('TEXT',ARRAY[poster],'java')='','tin bị lọc vẫn hiện';
    ASSERT NOT EXISTS (SELECT FROM pg_temp.find('JOB','{}',ARRAY['java'])),'danh sách trống';
    ASSERT NOT EXISTS (SELECT FROM pg_temp.find('JOB',NULL,ARRAY['java'])),'quên truyền danh sách thì không ra tin nào';
    UPDATE job SET deadline=now()-interval '1 second' WHERE id=late;
    UPDATE search_doc SET published=false WHERE job_id=python;
    ASSERT pg_temp.top('TEXT',al,'python')='','tin đã ẩn';

    -- 3. Không trùng gì thì không trả gì. Chỉ nêu cấu hình thì trả mọi tin đã lọc.
    ASSERT NOT EXISTS (SELECT FROM pg_temp.find('JOB',al,ARRAY['nau','an','nau an'])),'việc không có trong hệ thống';
    ASSERT NOT EXISTS (SELECT FROM pg_temp.find('FAQ',NULL,ARRAY['thoi','tiet','thoi tiet'])),'câu ngoài phạm vi';
    ASSERT NOT EXISTS (SELECT FROM pg_temp.find('FAQ',NULL,'{}')),'câu toàn từ đệm';
    ASSERT (SELECT count(*)=1 FROM pg_temp.find('FAQ',NULL,ARRAY['tranh chap','khieu nai','phan xu','bung keo','phi san'])),'kém quá nửa mục đứng đầu thì bỏ';
    ASSERT pg_temp.top('ALL',ARRAY[java,poster],VARIADIC '{}')<>'' AND pg_temp.top('ALL',ARRAY[java,poster],'tim','viec','tim viec')<>'','chỉ có cấu hình';
    ASSERT pg_temp.top('ALL',ARRAY[java,poster],'java')='','có mô tả thì phải xếp theo mô tả';

    -- 4. Nhánh vector chỉ so các vector cùng mô hình, cùng số chiều. Nội dung đổi thì vector cũ bị bỏ.
    SELECT id,revision INTO doc,rev FROM search_doc WHERE job_id=java;
    ASSERT save_embedding(doc,rev,'thu',ARRAY[1,0]::real[]),'lưu vector';
    ASSERT (SELECT array_agg(ref)=ARRAY[java] AND min(score)>0.9 FROM pg_temp.find('JOB',al,ARRAY['x'],'thu',ARRAY[1,0.1]::real[]) WHERE branch='MEANING'),'gần nghĩa theo vector';
    ASSERT NOT EXISTS (SELECT FROM pg_temp.find('JOB',al,ARRAY['x'],'thu',ARRAY[1,1.6]::real[])),'không đủ gần (cosine 0,53)';
    ASSERT NOT EXISTS (SELECT FROM pg_temp.find('JOB',al,ARRAY['x'],'thu',ARRAY[1,0,0]::real[])),'khác số chiều';
    ASSERT NOT EXISTS (SELECT FROM pg_temp.find('JOB',al,ARRAY['x'],'khac',ARRAY[1,0]::real[])),'khác mô hình';
    UPDATE job SET description='Mô tả mới' WHERE id=java;
    ASSERT NOT save_embedding(doc,rev,'thu',ARRAY[1,0]::real[]),'vector của nội dung cũ';
    ASSERT NOT EXISTS (SELECT FROM pg_temp.find('JOB',al,ARRAY['x'],'thu',ARRAY[1,0]::real[]) WHERE branch='MEANING'),'vector cũ phải bị bỏ';
END $$;

-- 5. Hướng dẫn: đủ mục, mỗi mục đọc được trong khung chat.
DO $$ BEGIN
    ASSERT (SELECT count(*) FROM help_doc)>=22 AND (SELECT max(length(body)) FROM help_doc)<=400,'hướng dẫn dài quá thì khó đọc trên điện thoại';
    ASSERT NOT EXISTS (SELECT FROM help_doc WHERE body ILIKE '%thấu chi 100%'),'luật cũ';
    ASSERT (SELECT bool_and(terms<>'') FROM skill WHERE code IN ('java','python','web-design','design','english','ielts','math','excel','cv','video','photography','guitar')),'kỹ năng nào cũng có từ gần nghĩa';
END $$;

-- 6. Quyền: ứng dụng chỉ đọc hướng dẫn đã duyệt, không đọc chỉ mục, không sửa được hướng dẫn và từ điển.
DO $$ DECLARE t text; BEGIN
    ASSERT has_table_privilege('tb_backend','help_doc','SELECT') AND has_table_privilege('tb_backend','dictionary','SELECT'),'quyền đọc';
    ASSERT NOT has_table_privilege('tb_backend','search_doc','SELECT'),'không đọc thẳng chỉ mục';
    ASSERT normalize_query('làm bánh')='lam banh','từ đệm của F10 không được làm đổi tìm kiếm của F02';
    FOREACH t IN ARRAY ARRAY['help_doc','dictionary','alias','filler','search_doc','skill'] LOOP
        ASSERT NOT has_table_privilege('tb_backend',t,'INSERT') AND NOT has_table_privilege('tb_backend',t,'UPDATE') AND NOT has_table_privilege('tb_backend',t,'DELETE'),t;
    END LOOP;
    ASSERT NOT EXISTS (SELECT FROM pg_proc,aclexplode(proacl) WHERE oid='rankings(text,uuid[],text,text[],float8[],text,real[])'::regprocedure AND grantee=0),'PUBLIC không được gọi';
END $$;
SET LOCAL ROLE tb_backend;
DO $$ BEGIN ASSERT EXISTS (SELECT FROM tb.rankings('FAQ',NULL,'ky quy',ARRAY['ky quy'],ARRAY[1.0],NULL,NULL)),'ứng dụng phải tìm được hướng dẫn'; END $$;
-- Khóa 4: trong giao dịch chỉ đọc, PostgreSQL từ chối cả những lệnh mà ứng dụng bình thường được phép ghi.
SET LOCAL transaction_read_only = on;
DO $$ BEGIN
    INSERT INTO tb.job_invite(job_id,worker_id) SELECT id,employer_id FROM tb.job LIMIT 1;
    RAISE 'SHOULD_FAIL';
EXCEPTION WHEN read_only_sql_transaction THEN NULL; END $$;
ROLLBACK;
\echo PASS F10 assistant: ranking, filters, vectors, grants
