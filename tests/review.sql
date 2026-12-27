\set ON_ERROR_STOP 1
-- V31, V32: đúng phiên bản, OTP, bằng chứng thật, phạt thu một phần. Kết thúc bằng ROLLBACK.
BEGIN;
\ir old-limit.sql
SET LOCAL search_path = pg_catalog,tb,pg_temp;
DO $$
DECLARE a uuid:=gen_random_uuid(); b uuid:=gen_random_uuid(); j uuid; c uuid; k uuid:=gen_random_uuid(); otp text;
BEGIN
    INSERT INTO member VALUES(a),(b);
    INSERT INTO member_profile(member_id,display_name) VALUES(a,'Chủ'),(b,'Thợ');
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price)
        SELECT a,'V','M',code,'ONLINE',0,50 FROM skill LIMIT 1 RETURNING id INTO j;
    PERFORM apply_for_job(b,j);
    BEGIN PERFORM hold(k,a,j,b,'mã lạ'); RAISE 'SHOULD_FAIL'; EXCEPTION WHEN raise_exception THEN ASSERT SQLERRM='TERMS_CHANGED',SQLERRM; END;
    ASSERT NOT EXISTS (SELECT FROM contract WHERE job_id=j),'phiên bản lạ không giữ tiền';
    c := hold(k,a,j,b,NULL);
    ASSERT hold(k,a,j,b,NULL)=c,'gửi lại cùng khóa';
    PERFORM progress(gen_random_uuid(),b,c,'START');
    BEGIN PERFORM progress(gen_random_uuid(),b,c,'SUBMIT',gen_random_uuid()); RAISE 'SHOULD_FAIL';
    EXCEPTION WHEN raise_exception THEN ASSERT SQLERRM='EVIDENCE_REQUIRED',SQLERRM; END;
    -- Bản ghi cũ đã nộp với mã giả: quá 48 giờ cũng không tự trả tiền.
    UPDATE escrow SET state='SUBMITTED',submitted_at=now()-interval '49 hours',evidence_id=gen_random_uuid() WHERE contract_id=c;
    ASSERT NOT EXISTS (SELECT FROM release_due() r WHERE r=c),'không có bằng chứng';
    INSERT INTO evidence_file VALUES(gen_random_uuid(),c,sha256('x'),'x');
    ASSERT EXISTS (SELECT FROM release_due() r WHERE r=c),'có bằng chứng thì tự trả';
    -- Ví -98, phạt 5: chỉ thu được 2.
    INSERT INTO account(id,email,password_hash,email_verified_at) VALUES(b,'tho@review.test','x',now());
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price)
        SELECT b,'V','M',code,'ONLINE',0,146 FROM skill LIMIT 1 RETURNING id INTO j;
    PERFORM apply_for_job(a,j); PERFORM hold(gen_random_uuid(),b,j,a,NULL);
    ASSERT (SELECT balance FROM wallet WHERE member_id=b)=-98,'ví -98';
    INSERT INTO member SELECT k; INSERT INTO member_profile(member_id,display_name) VALUES(k,'Chủ 2');
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price)
        SELECT k,'V','M',code,'ONLINE',0,50 FROM skill LIMIT 1 RETURNING id INTO j;
    PERFORM apply_for_job(b,j); c := hold(gen_random_uuid(),k,j,b,NULL);
    PERFORM progress(gen_random_uuid(),b,c,'START'); PERFORM finish(gen_random_uuid(),b,c,'CANCEL');
    ASSERT (SELECT penalty_due=5 AND penalty_paid=2 FROM escrow WHERE contract_id=c),'thu một phần';

    -- OTP: chỉ cấp khi đang làm, mã rỗng là mã sai, gửi lại cùng khóa vẫn đúng.
    k := gen_random_uuid(); INSERT INTO member VALUES(k); INSERT INTO member_profile(member_id,display_name) VALUES(k,'Chủ 3');
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price)
        SELECT k,'V','M',code,'OFFLINE',0,50 FROM skill LIMIT 1 RETURNING id INTO j;
    PERFORM apply_for_job(b,j); c := hold(gen_random_uuid(),k,j,b,NULL);
    BEGIN PERFORM issue_otp(k,c); RAISE 'SHOULD_FAIL'; EXCEPTION WHEN raise_exception THEN ASSERT SQLERRM='OTP_NOT_ALLOWED',SQLERRM; END;
    ASSERT use_checkin(gen_random_uuid(),b,c,issue_checkin(k,c));
    otp := issue_otp(k,c); a := gen_random_uuid();
    ASSERT NOT use_otp(a,b,c,NULL) AND NOT use_otp(a,b,c,''),'mã rỗng';
    ASSERT (SELECT state='STARTED' FROM escrow WHERE contract_id=c),'mã sai không nộp được';
    ASSERT use_otp(a,b,c,otp) AND use_otp(a,b,c,otp),'gửi lại cùng khóa';
    ASSERT NOT use_otp(gen_random_uuid(),b,c,otp),'mã chỉ dùng một lần';

    -- Đã tố cáo trước thì lý do tranh chấp vẫn được giữ. Cùng khóa mà đổi lý do thì báo lỗi.
    PERFORM report_contract(c,k,'Lý do tố cáo ban đầu');
    a := gen_random_uuid();
    PERFORM open_dispute(a,k,c,'Lý do tranh chấp mới'); PERFORM open_dispute(a,k,c,'Lý do tranh chấp mới');
    ASSERT (SELECT count(*) FROM report WHERE contract_id=c)=2,'giữ cả hai lý do';
    BEGIN PERFORM open_dispute(a,k,c,'Lý do khác hẳn đi'); RAISE 'SHOULD_FAIL';
    EXCEPTION WHEN raise_exception THEN ASSERT SQLERRM='IDEMPOTENCY_CONFLICT',SQLERRM; END;
END $$;
ROLLBACK;
