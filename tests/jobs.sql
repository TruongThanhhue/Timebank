-- Run inside tests/scenarios.sql. No rows are kept after the parent ROLLBACK.
DO $jobs$
DECLARE
    employer uuid:=gen_random_uuid();
    worker uuid:=gen_random_uuid();
    vacancy uuid:=gen_random_uuid();
    receipt uuid;
BEGIN
    INSERT INTO tb.member VALUES(employer),(worker);
    INSERT INTO tb.member_profile(member_id,display_name) VALUES(employer,'Chủ tin'),(worker,'Ứng viên');
    INSERT INTO tb.job(id,employer_id,title,description,skill_code,work_mode,required_level,price,max_applicants,deadline)
        VALUES(vacancy,employer,'F12','Nhu cầu','java','ONLINE',0,20,1,clock_timestamp()-interval '1 minute');
    ASSERT (SELECT state='EXPIRED' FROM tb.job_board WHERE id=vacancy);
    BEGIN
        PERFORM tb.reserve_job_application(worker,vacancy,0,'Gửi trễ');
        RAISE EXCEPTION 'expired job accepted';
    EXCEPTION WHEN SQLSTATE 'P1203' THEN NULL; END;
    UPDATE tb.job SET deadline=clock_timestamp()+interval '1 day' WHERE id=vacancy;
    BEGIN
        PERFORM tb.apply_for_job(worker,vacancy);
        RAISE EXCEPTION 'skipped intake';
    EXCEPTION WHEN SQLSTATE 'P1207' THEN NULL; END;
    receipt:=tb.reserve_job_application(worker,vacancy,0,'Đơn mẫu');
    PERFORM tb.apply_for_job(worker,vacancy);
    ASSERT NOT (SELECT published FROM tb.search_doc WHERE job_id=vacancy);
    BEGIN
        PERFORM tb.hold(gen_random_uuid(),employer,vacancy,worker);
        RAISE EXCEPTION 'unselected application reached escrow';
    EXCEPTION WHEN SQLSTATE 'P1207' THEN NULL; END;
    UPDATE tb.job_submission SET status='ACCEPTED' WHERE id=receipt;
    ASSERT (SELECT count(*)=2 FROM tb.job_application_event WHERE submission_id=receipt);
    ASSERT NOT EXISTS (SELECT FROM tb.contract WHERE job_id=vacancy);
    PERFORM tb.hold(gen_random_uuid(),employer,vacancy,worker);
    ASSERT EXISTS (SELECT FROM tb.contract WHERE job_id=vacancy AND worker_id=worker);
    ASSERT (SELECT state='FILLED' FROM tb.job_board WHERE id=vacancy);
    ASSERT NOT has_table_privilege('tb_backend','tb.job_submission','INSERT');
    ASSERT NOT has_table_privilege('tb_backend','tb.job_submission','DELETE');
    ASSERT NOT has_function_privilege('tb_chatbot','tb.reserve_job_application(uuid,uuid,integer,text)','EXECUTE');
    RAISE NOTICE 'PASS F12 expiry, application gate, F13 handoff and role isolation';
END $jobs$;

-- No update fires when a deadline passes. The index can still say "published".
DO $discovery$
DECLARE
    owner_id uuid:=gen_random_uuid();
    viewer uuid:=gen_random_uuid();
    expired uuid:=gen_random_uuid();
    boundary uuid:=gen_random_uuid();
    live uuid:=gen_random_uuid();
    legacy uuid:=gen_random_uuid();
    filters jsonb:='{"skill":"expiry-test","sort":"CHEAP","count":1}';
    reply jsonb;
    kind text;
BEGIN
    INSERT INTO tb.member VALUES(owner_id),(viewer);
    INSERT INTO tb.member_profile(member_id,display_name,show_employer)
        VALUES(owner_id,'Chủ tin gợi ý',true),(viewer,'Người tìm việc',false);
    INSERT INTO tb.skill(code,label) VALUES('expiry-test','Kiểm tra hạn');
    INSERT INTO tb.job(id,employer_id,skill_code,title,description,work_mode,required_level,price,max_applicants,deadline)
    VALUES
        (expired,owner_id,'expiry-test','Java cũ','A','ONLINE',0,1,1,statement_timestamp()-interval '1 minute'),
        (boundary,owner_id,'expiry-test','Java đúng hạn','B','ONLINE',0,2,1,statement_timestamp()),
        (live,owner_id,'expiry-test','Java mới','C','ONLINE',0,3,1,statement_timestamp()+interval '1 day'),
        (legacy,owner_id,'expiry-test','Java V1','D','ONLINE',0,4,NULL,NULL);

    ASSERT (SELECT count(*)=2 FROM tb.search_doc WHERE job_id IN (expired,boundary) AND published);
    ASSERT (SELECT count(*)=2 FROM tb.job_board WHERE id IN (expired,boundary) AND state='EXPIRED');
    -- Expired rows are cheaper. Removing them after LIMIT would lose the live result.
    ASSERT (SELECT source_id FROM tb.search('','JOB','expiry-test',p_limit=>1))=live,
        'expired job displaced a live search result';
    ASSERT (SELECT count(*)=2 AND bool_and(source_id IN (live,legacy))
        FROM tb.search('Java','JOB','expiry-test'));
    reply:=tb.tool_reply('Việc đến 2 TC',
        '{"choices":[{"message":{"tool_calls":[{"type":"function","function":{
          "name":"suggest_jobs","arguments":"{\"keywords\":\"\",\"skill\":\"expiry-test\",\"mode\":null,\"max_price\":2}"}}]}}]}');
    ASSERT reply->>'status'='NO_MATCH', 'assistant suggested an expired job';
    FOREACH kind IN ARRAY ARRAY['JOB','EMPLOYER'] LOOP
        reply:=tb.match_suggestions(viewer,kind,filters,NULL,NULL);
        ASSERT reply #>> '{sources,0,source_id}'=live::text, 'expired recommendation: '||kind;
    END LOOP;
    reply:=tb.match_suggestions(viewer,'JOB',filters||'{"offset":1}',NULL,NULL);
    ASSERT reply #>> '{sources,0,source_id}'=legacy::text;
    ASSERT tb.match_suggestions(viewer,'JOB',filters||'{"max_price":2}',NULL,NULL)->>'status'='NO_MATCH';
    ASSERT NOT EXISTS (SELECT FROM tb.embedding_queue q JOIN tb.search_doc d USING(id)
        WHERE d.job_id IN (expired,boundary));
    ASSERT EXISTS (SELECT FROM tb.embedding_queue q JOIN tb.search_doc d USING(id) WHERE d.job_id=live);
    RAISE NOTICE 'PASS F12 expiry before search, matching, employer selection, pagination and indexing';
END $discovery$;
