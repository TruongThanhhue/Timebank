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
