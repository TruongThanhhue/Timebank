\set ON_ERROR_STOP 1
-- F14 (P2 & H11):
-- 1. View tb.contract_submission_time giữ đúng mốc nộp khi duyệt thủ công / mất lịch; 47h/49h.
-- 2. tb.use_otp: gửi lại cùng mã sai cùng khóa chỉ tính 1 lượt; đổi mã cùng khóa báo IDEMPOTENCY_CONFLICT;
--    5 lượt sai độc lập vẫn khóa mã; mã hết hạn bị từ chối; không lưu OTP dạng rõ.
-- 3. Việc trực tuyến không xác nhận được bằng OTP, kể cả với khóa của lần nộp tệp.
BEGIN;
\ir old-limit.sql
SET LOCAL plpgsql.check_asserts = on;
SET LOCAL search_path = pg_catalog,tb,pg_temp;

CREATE FUNCTION pg_temp.held(p_start timestamptz, p_mode text DEFAULT 'ONLINE') RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE boss uuid:=gen_random_uuid(); w uuid:=gen_random_uuid(); j uuid; room uuid;
BEGIN
    INSERT INTO member VALUES(boss),(w);
    INSERT INTO member_profile(member_id,display_name) VALUES(boss,'Chủ F14'),(w,'Thợ F14');
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price)
    SELECT boss,'Việc F14','M',code,p_mode,0,50 FROM skill LIMIT 1 RETURNING id INTO j;
    PERFORM apply_for_job(w,j);
    INSERT INTO job_submission(job_id,worker_id,message,status,submitted_at)
    VALUES(j,w,'Nhận','ACCEPTED',now()) RETURNING id INTO room;
    INSERT INTO negotiation_message(room_id,sender_id,body,hours,price,starts_at,status)
    VALUES(room,w,'Đề xuất',2,50,p_start,'ACCEPTED');
    PERFORM sign_terms(room);
    RETURN hold(gen_random_uuid(),boss,j,w,(SELECT terms_hash FROM escrow_board WHERE job_id=j));
END $$;

CREATE FUNCTION pg_temp.c(p uuid) RETURNS contract LANGUAGE sql AS 'SELECT * FROM contract WHERE id=p';

DO $$
DECLARE
    early_manual uuid;
    missing_slot uuid;
    disputed uuid;
    timed_ok uuid;
    unsubmitted uuid;
    offline_ok uuid;
    offline_lock uuid;
    offline_exp uuid;
    online uuid;
    before_f14 uuid;
    x uuid;
    k1 uuid;
    k2 uuid;
    v_otp text;
    v_wrong text;
    t timestamptz := now() + interval '7 days';
    t_49 timestamptz := now() - interval '49 hours';
    t_47 timestamptz := now() - interval '47 hours';
BEGIN
    -- 1. Hồ sơ chưa nộp (HELD) có submitted_at = NULL trong view
    unsubmitted := pg_temp.held(t);
    ASSERT (SELECT submitted_at IS NULL FROM contract_submission_time WHERE contract_id=unsubmitted),
        'chưa nộp không có giờ nộp';

    -- 2. Tạo 4 hợp đồng ONLINE đã nộp tệp
    early_manual := pg_temp.held(t + interval '3 hours');
    missing_slot := pg_temp.held(t + interval '6 hours');
    disputed     := pg_temp.held(t + interval '9 hours');
    timed_ok     := pg_temp.held(t + interval '12 hours');

    FOREACH x IN ARRAY ARRAY[early_manual, missing_slot, disputed, timed_ok] LOOP
        UPDATE job_schedule SET starts_at=now()-interval '1 second',ends_at=now()+interval '1 hour'
        WHERE job_id=(pg_temp.c(x)).job_id;
        PERFORM progress(gen_random_uuid(),(pg_temp.c(x)).worker_id,x,'START');
        PERFORM submit_file(gen_random_uuid(),(pg_temp.c(x)).worker_id,x,'Bài nộp F14');
    END LOOP;

    -- early_manual: giờ bắt đầu dời sau mốc nộp, đã qua 49 giờ
    UPDATE job_schedule SET starts_at=now()+interval '7 days',ends_at=now()+interval '7 days 2 hours'
    WHERE job_id=(pg_temp.c(early_manual)).job_id;
    UPDATE escrow SET submitted_at=t_49 WHERE contract_id=early_manual;

    -- missing_slot: mất dòng lịch của hợp đồng vốn có lịch, đã qua 49 giờ
    DELETE FROM job_schedule WHERE job_id=(pg_temp.c(missing_slot)).job_id;
    UPDATE escrow SET submitted_at=t_49 WHERE contract_id=missing_slot;

    -- disputed: mở tranh chấp, đã qua 49 giờ
    UPDATE job_schedule SET starts_at=now()-interval '50 hours',ends_at=now()-interval '48 hours'
    WHERE job_id=(pg_temp.c(disputed)).job_id;
    UPDATE escrow SET submitted_at=t_49 WHERE contract_id=disputed;
    PERFORM open_dispute(gen_random_uuid(),(pg_temp.c(disputed)).employer_id,disputed,'Tranh chấp cần kiểm tra lại kết quả');

    -- timed_ok: hợp lệ nhưng mới nộp 47 giờ
    UPDATE job_schedule SET starts_at=now()-interval '48 hours',ends_at=now()-interval '46 hours'
    WHERE job_id=(pg_temp.c(timed_ok)).job_id;
    UPDATE escrow SET submitted_at=t_47 WHERE contract_id=timed_ok;

    -- View mới vẫn giữ đúng mốc nộp thật cho cả 2 hồ sơ duyệt tay, trong khi escrow_board ẩn submitted_at
    ASSERT (SELECT submitted_at = t_49 FROM contract_submission_time WHERE contract_id=early_manual),
        'duyệt tay vẫn giữ giờ nộp thật';
    ASSERT (SELECT submitted_at = t_49 FROM contract_submission_time WHERE contract_id=missing_slot),
        'mất lịch vẫn giữ giờ nộp thật';
    ASSERT (SELECT submitted_at IS NULL FROM escrow_board WHERE contract_id=early_manual),
        'escrow_board ẩn hạn tự trả của duyệt tay';
    ASSERT (SELECT submitted_at IS NULL FROM escrow_board WHERE contract_id=missing_slot),
        'escrow_board ẩn hạn tự trả của mất lịch';
    ASSERT NOT can_auto_release(early_manual) AND NOT can_auto_release(missing_slot);
    ASSERT can_auto_release(timed_ok);

    -- Sau 49 giờ với duyệt tay & tranh chấp, và 47 giờ với hồ sơ hợp lệ: KHÔNG hồ sơ nào được tự trả
    ASSERT NOT EXISTS (SELECT FROM release_due() AS d(id)
                       WHERE d.id IN (early_manual, missing_slot, disputed, timed_ok)),
        'không tự trả hồ sơ duyệt tay, tranh chấp hoặc mới 47 giờ';
    ASSERT (SELECT count(*)=3 FROM escrow WHERE contract_id IN (early_manual, missing_slot, timed_ok) AND state='SUBMITTED');
    ASSERT (SELECT state='FROZEN' FROM escrow WHERE contract_id=disputed);

    -- Đưa timed_ok sang 49 giờ: tự trả đúng một lần (50 - 4% phí = 48), không trả lần hai
    UPDATE job_schedule SET starts_at=now()-interval '50 hours',ends_at=now()-interval '48 hours'
    WHERE job_id=(pg_temp.c(timed_ok)).job_id;
    UPDATE escrow SET submitted_at=t_49 WHERE contract_id=timed_ok;
    ASSERT EXISTS (SELECT FROM release_due() AS d(id) WHERE d.id=timed_ok), 'đủ 49 giờ phải tự trả';
    ASSERT NOT EXISTS (SELECT FROM release_due() AS d(id) WHERE d.id=timed_ok), 'không được tự trả lần hai';
    ASSERT (SELECT state='RELEASED' FROM escrow WHERE contract_id=timed_ok);
    ASSERT (SELECT balance=48 FROM wallet WHERE member_id=(pg_temp.c(timed_ok)).worker_id), 'nhận 48 sau phí 4%';
    ASSERT (SELECT balance=0 FROM wallet WHERE member_id=(pg_temp.c(early_manual)).worker_id);
    ASSERT (SELECT balance=0 FROM wallet WHERE member_id=(pg_temp.c(missing_slot)).worker_id);

    -- 3. H11: OTP idempotency
    -- 3a. Lặp cùng mã sai cùng khóa 5 lần chỉ tính 1 lượt; đổi mã cùng khóa báo IDEMPOTENCY_CONFLICT; mã đúng khóa mới đạt
    offline_ok := pg_temp.held(t + interval '15 hours', 'OFFLINE');
    UPDATE job_schedule SET starts_at=now()-interval '1 second',ends_at=now()+interval '1 hour'
    WHERE job_id=(pg_temp.c(offline_ok)).job_id;
    ASSERT use_checkin(gen_random_uuid(),(pg_temp.c(offline_ok)).worker_id,offline_ok,
        issue_checkin((pg_temp.c(offline_ok)).employer_id,offline_ok));
    v_otp := issue_otp((pg_temp.c(offline_ok)).employer_id, offline_ok);
    v_wrong := CASE WHEN v_otp = '000000' THEN '111111' ELSE '000000' END;
    k1 := gen_random_uuid();
    FOR i IN 1..5 LOOP
        ASSERT NOT use_otp(k1, (pg_temp.c(offline_ok)).worker_id, offline_ok, v_wrong), 'lần lặp sai vẫn trả false';
    END LOOP;
    ASSERT (SELECT attempts = 1 FROM otp WHERE contract_id = offline_ok), 'lặp cùng khóa chỉ tính đúng 1 lượt';
    BEGIN
        PERFORM use_otp(k1, (pg_temp.c(offline_ok)).worker_id, offline_ok, '222222');
        RAISE 'SHOULD_FAIL';
    EXCEPTION WHEN raise_exception THEN
        ASSERT SQLERRM = 'IDEMPOTENCY_CONFLICT', 'đổi mã cùng khóa phải báo IDEMPOTENCY_CONFLICT: ' || SQLERRM;
    END;
    k2 := gen_random_uuid();
    ASSERT use_otp(k2, (pg_temp.c(offline_ok)).worker_id, offline_ok, v_otp), 'nhập mã đúng với khóa mới phải thành công';
    ASSERT use_otp(k2, (pg_temp.c(offline_ok)).worker_id, offline_ok, v_otp), 'gửi lại lần đúng cùng khóa trả true';
    BEGIN
        PERFORM use_otp(k2, (pg_temp.c(offline_ok)).worker_id, offline_ok, v_wrong);
        RAISE 'SHOULD_FAIL';
    EXCEPTION WHEN raise_exception THEN
        ASSERT SQLERRM = 'IDEMPOTENCY_CONFLICT', 'đổi mã cùng khóa sau khi đã nộp phải báo IDEMPOTENCY_CONFLICT';
    END;

    -- 3b. 5 lượt sai độc lập với 5 khóa khác nhau vẫn khóa mã
    offline_lock := pg_temp.held(t + interval '18 hours', 'OFFLINE');
    UPDATE job_schedule SET starts_at=now()-interval '1 second',ends_at=now()+interval '1 hour'
    WHERE job_id=(pg_temp.c(offline_lock)).job_id;
    ASSERT use_checkin(gen_random_uuid(),(pg_temp.c(offline_lock)).worker_id,offline_lock,
        issue_checkin((pg_temp.c(offline_lock)).employer_id,offline_lock));
    v_otp := issue_otp((pg_temp.c(offline_lock)).employer_id, offline_lock);
    v_wrong := CASE WHEN v_otp = '999999' THEN '888888' ELSE '999999' END;
    FOR i IN 1..5 LOOP
        ASSERT NOT use_otp(gen_random_uuid(), (pg_temp.c(offline_lock)).worker_id, offline_lock, v_wrong);
    END LOOP;
    ASSERT (SELECT attempts = 5 FROM otp WHERE contract_id = offline_lock), '5 khóa độc lập phải đạt 5 lượt';
    ASSERT NOT use_otp(gen_random_uuid(), (pg_temp.c(offline_lock)).worker_id, offline_lock, v_otp), 'khóa mã sau 5 lượt sai';

    -- 3c. Mã hết hạn vẫn bị từ chối
    offline_exp := pg_temp.held(t + interval '21 hours', 'OFFLINE');
    UPDATE job_schedule SET starts_at=now()-interval '1 second',ends_at=now()+interval '1 hour'
    WHERE job_id=(pg_temp.c(offline_exp)).job_id;
    ASSERT use_checkin(gen_random_uuid(),(pg_temp.c(offline_exp)).worker_id,offline_exp,
        issue_checkin((pg_temp.c(offline_exp)).employer_id,offline_exp));
    v_otp := issue_otp((pg_temp.c(offline_exp)).employer_id, offline_exp);
    UPDATE otp SET expires_at = now() - interval '1 second' WHERE contract_id = offline_exp;
    ASSERT NOT use_otp(gen_random_uuid(), (pg_temp.c(offline_exp)).worker_id, offline_exp, v_otp), 'mã hết hạn bị từ chối';

    -- 3d. Việc trực tuyến: khóa đã dùng để nộp tệp không được tính là nhập đúng mã
    online := pg_temp.held(t + interval '24 hours');
    UPDATE job_schedule SET starts_at=now()-interval '1 second',ends_at=now()+interval '1 hour'
    WHERE job_id=(pg_temp.c(online)).job_id;
    PERFORM progress(gen_random_uuid(),(pg_temp.c(online)).worker_id,online,'START');
    BEGIN PERFORM issue_otp((pg_temp.c(online)).employer_id, online); RAISE 'CODE_FOR_ONLINE_JOB';
    EXCEPTION WHEN raise_exception THEN ASSERT SQLERRM = 'OTP_NOT_ALLOWED', SQLERRM; END;
    PERFORM submit_file(k1,(pg_temp.c(online)).worker_id,online,'Bài nộp F14');
    ASSERT NOT use_otp(k1, (pg_temp.c(online)).worker_id, online, '123456'), 'khóa nộp tệp không phải mã đúng';
    ASSERT NOT use_otp(gen_random_uuid(), (pg_temp.c(online)).worker_id, online, '123456');
    ASSERT NOT EXISTS (SELECT FROM otp_use WHERE contract_id = online);
    ASSERT NOT EXISTS (SELECT FROM otp_attempt WHERE contract_id = online);
    INSERT INTO otp_use VALUES(online);
    ASSERT NOT use_otp(k1, (pg_temp.c(online)).worker_id, online, '123456'), 'việc trực tuyến không nhận OTP trong mọi trường hợp';

    -- 3e. Việc tại chỗ đã xác nhận trước F14 (có otp_use, chưa có otp_attempt): gửi lại cùng khóa vẫn được nhận
    before_f14 := pg_temp.held(t + interval '27 hours', 'OFFLINE');
    UPDATE job_schedule SET starts_at=now()-interval '1 second',ends_at=now()+interval '1 hour'
    WHERE job_id=(pg_temp.c(before_f14)).job_id;
    ASSERT use_checkin(gen_random_uuid(),(pg_temp.c(before_f14)).worker_id,before_f14,
        issue_checkin((pg_temp.c(before_f14)).employer_id,before_f14));
    k2 := gen_random_uuid();
    INSERT INTO otp_use VALUES(before_f14);
    PERFORM progress(k2,(pg_temp.c(before_f14)).worker_id,before_f14,'SUBMIT',k2);
    ASSERT use_otp(k2, (pg_temp.c(before_f14)).worker_id, before_f14, '123456'), 'gửi lại lần xác nhận cũ';
    ASSERT NOT use_otp(gen_random_uuid(), (pg_temp.c(before_f14)).worker_id, before_f14, '123456'), 'khóa khác thì không';
    DELETE FROM otp_use WHERE contract_id = before_f14;
    ASSERT NOT use_otp(k2, (pg_temp.c(before_f14)).worker_id, before_f14, '123456'), 'chỉ có lệnh SUBMIT thì chưa đủ';

    -- 4. Kiểm tra quyền tối thiểu cho view và bảng mới
    ASSERT has_table_privilege('tb_backend','tb.contract_submission_time','SELECT');
    ASSERT NOT has_table_privilege('tb_backend','tb.contract_submission_time','INSERT,UPDATE,DELETE');
    ASSERT NOT has_table_privilege('tb_backend','tb.escrow','SELECT');
    ASSERT NOT has_table_privilege('tb_backend','tb.otp_attempt','SELECT,INSERT,UPDATE,DELETE');
    ASSERT NOT has_table_privilege('tb_chatbot','tb.contract_submission_time','SELECT');
    ASSERT NOT has_table_privilege('tb_chatbot','tb.otp_attempt','SELECT');

    RAISE NOTICE 'PASS F14 contract_submission_time, 47h/49h auto-release, H11 OTP idempotency and grants';
END $$;
DO $$
DECLARE
    id_c uuid := pg_temp.held(now()+interval '20 days','OFFLINE');
    boss uuid := (pg_temp.c(id_c)).employer_id;
    w uuid := (pg_temp.c(id_c)).worker_id;
    first_code text;
    code text;
    k uuid := gen_random_uuid();
BEGIN
    BEGIN PERFORM issue_checkin(boss,id_c); RAISE 'MISSING_SLOT_CHECK';
    EXCEPTION WHEN raise_exception THEN ASSERT SQLERRM='TOO_EARLY', SQLERRM; END;
    UPDATE job_schedule SET starts_at=now()-interval '1 minute',ends_at=now()+interval '1 hour'
    WHERE job_id=(pg_temp.c(id_c)).job_id;
    first_code := issue_checkin(boss,id_c);
    ASSERT (SELECT expires_at-clock_timestamp() BETWEEN interval '9 minutes' AND interval '10 minutes' FROM otp WHERE contract_id=id_c);
    BEGIN PERFORM progress(gen_random_uuid(),w,id_c,'START'); RAISE 'MISSING_CHECKIN';
    EXCEPTION WHEN raise_exception THEN ASSERT SQLERRM='CHECK_IN_REQUIRED', SQLERRM; END;
    UPDATE otp SET expires_at=now()-interval '1 second' WHERE contract_id=id_c;
    ASSERT NOT use_checkin(gen_random_uuid(),w,id_c,first_code);
    code := issue_checkin(boss,id_c);
    ASSERT first_code <> code;
    FOR i IN 1..5 LOOP ASSERT NOT use_checkin(k,w,id_c,first_code); END LOOP;
    ASSERT (SELECT attempts=1 FROM otp WHERE contract_id=id_c);
    FOR i IN 2..5 LOOP ASSERT NOT use_checkin(gen_random_uuid(),w,id_c,first_code); END LOOP;
    ASSERT NOT use_checkin(gen_random_uuid(),w,id_c,code);
    code := issue_checkin(boss,id_c);
    UPDATE job_schedule SET starts_at=now()-interval '1 hour',ends_at=now()-interval '1 minute'
    WHERE job_id=(pg_temp.c(id_c)).job_id;
    BEGIN PERFORM use_checkin(k,w,id_c,code); RAISE 'EXPIRED_SLOT';
    EXCEPTION WHEN raise_exception THEN ASSERT SQLERRM='SLOT_OVER', SQLERRM; END;
    BEGIN PERFORM issue_checkin(boss,id_c); RAISE 'CODE_AFTER_SLOT';
    EXCEPTION WHEN raise_exception THEN ASSERT SQLERRM='SLOT_OVER', SQLERRM; END;
    ASSERT NOT EXISTS (SELECT FROM otp_attempt WHERE contract_id=id_c AND accepted);
    UPDATE job_schedule SET ends_at=now()+interval '1 hour' WHERE job_id=(pg_temp.c(id_c)).job_id;
    ASSERT use_checkin(k,w,id_c,code);
    ASSERT NOT use_checkin(gen_random_uuid(),w,id_c,code);
    -- Gửi lại nguyên yêu cầu Check-in (cùng khóa, cùng mã) sang Check-out thì không được báo thành công
    BEGIN PERFORM use_otp(k,w,id_c,code); RAISE 'CHECK_IN_REPLAYED_AS_CHECK_OUT';
    EXCEPTION WHEN raise_exception THEN ASSERT SQLERRM='IDEMPOTENCY_CONFLICT', SQLERRM; END;
    ASSERT NOT has_evidence(id_c);
    ASSERT (SELECT state='STARTED' AND started_at IS NOT NULL AND submitted_at IS NULL FROM escrow WHERE contract_id=id_c);
    ASSERT use_otp(gen_random_uuid(),w,id_c,issue_otp(boss,id_c));
    ASSERT use_checkin(k,w,id_c,code);
    ASSERT (SELECT count(*)=2 FROM otp_attempt WHERE contract_id=id_c AND accepted);
    ASSERT (SELECT state='SUBMITTED' AND submitted_at>=started_at FROM escrow WHERE contract_id=id_c);
    ASSERT has_evidence(id_c) AND NOT EXISTS (SELECT FROM otp WHERE contract_id=id_c);
    ASSERT NOT has_table_privilege('tb_backend','tb.issued_visit_code','SELECT,INSERT,UPDATE,DELETE');
    ASSERT NOT has_function_privilege('tb_backend','tb.issue_visit(uuid,uuid,text)','EXECUTE');
    ASSERT NOT has_function_privilege('tb_chatbot','tb.use_checkin(uuid,uuid,uuid,text)','EXECUTE');
    RAISE NOTICE 'PASS F14 check-in/out, slot, replay, expiry, 5 tries, receipt isolation';
END $$;
ROLLBACK;
