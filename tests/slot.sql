\set ON_ERROR_STOP 1
-- V34, V36: ký quỹ giữ luôn lịch. Lỗi lịch thì không để lại hợp đồng, lịch hay bút toán. Kết thúc bằng ROLLBACK.
BEGIN;
\ir old-limit.sql
SET LOCAL search_path = pg_catalog,tb,pg_temp;
-- Một người thuê mới chọn p_worker và hai bên chốt 2 giờ, 20 coin. p_start NULL giống thỏa thuận chưa có giờ.
CREATE FUNCTION pg_temp.deal(p_worker uuid,p_start timestamptz) RETURNS job LANGUAGE plpgsql AS $$
DECLARE boss uuid:=gen_random_uuid(); j job; room uuid;
BEGIN
    INSERT INTO member VALUES(boss); INSERT INTO member_profile(member_id,display_name) VALUES(boss,'Chủ');
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price)
        SELECT boss,'V','M',code,'ONLINE',0,20 FROM skill LIMIT 1 RETURNING * INTO j;
    PERFORM apply_for_job(p_worker,j.id);
    INSERT INTO job_submission(job_id,worker_id,message,status,submitted_at)
        VALUES(j.id,p_worker,'Nhận','ACCEPTED',now()) RETURNING id INTO room;
    INSERT INTO negotiation_message(room_id,sender_id,body,hours,price,starts_at,status)
        VALUES(room,p_worker,'Đề xuất',2,20,p_start,'ACCEPTED');
    PERFORM sign_terms(room);
    RETURN j;
END $$;
CREATE FUNCTION pg_temp.try_hold(p_job job,p_worker uuid) RETURNS text LANGUAGE plpgsql AS $$
BEGIN
    PERFORM hold(gen_random_uuid(),p_job.employer_id,p_job.id,p_worker,
        (SELECT terms_hash FROM escrow_board WHERE job_id=p_job.id));
    RETURN 'OK';
EXCEPTION WHEN raise_exception THEN
    ASSERT NOT EXISTS (SELECT FROM contract WHERE job_id=p_job.id),'không còn hợp đồng';
    ASSERT NOT EXISTS (SELECT FROM job_schedule WHERE job_id=p_job.id),'không còn lịch';
    ASSERT (SELECT balance=0 FROM wallet WHERE member_id=p_job.employer_id),'không trừ tiền';
    ASSERT (SELECT open FROM job WHERE id=p_job.id),'tin vẫn mở';
    RETURN SQLERRM;
END $$;
DO $$
DECLARE w uuid:=gen_random_uuid(); t timestamptz:=date_trunc('hour',now())+interval '2 days'; j job; r text; c uuid;
BEGIN
    INSERT INTO member VALUES(w); INSERT INTO member_profile(member_id,display_name) VALUES(w,'Thợ');
    r := pg_temp.try_hold(pg_temp.deal(w,NULL),w);                ASSERT r='SLOT_REQUIRED',r;
    r := pg_temp.try_hold(pg_temp.deal(w,now()-interval '1 h'),w); ASSERT r='SLOT_PAST',r;
    j := pg_temp.deal(w,t);
    r := pg_temp.try_hold(j,w); ASSERT r='OK',r;
    ASSERT (SELECT starts_at=t AND ends_at=t+interval '2 h' FROM job_schedule WHERE job_id=j.id),'giữ đúng khung giờ';
    r := pg_temp.try_hold(pg_temp.deal(w,t+interval '1 h'),w); ASSERT r='SLOT_TAKEN',r;
    r := pg_temp.try_hold(pg_temp.deal(w,t+interval '2 h'),w); ASSERT r='OK','khung nối tiếp: '||r;
    SELECT id INTO c FROM contract WHERE job_id=j.id;
    BEGIN PERFORM progress(gen_random_uuid(),w,c,'START'); RAISE 'SHOULD_FAIL';
    EXCEPTION WHEN raise_exception THEN ASSERT SQLERRM='TOO_EARLY',SQLERRM; END;
    PERFORM finish(gen_random_uuid(),j.employer_id,c,'CANCEL');
    r := pg_temp.try_hold(pg_temp.deal(w,t),w); ASSERT r='OK','hủy xong thì lịch trống: '||r;
    -- Đúng giờ hẹn thì bắt đầu được.
    SELECT ct.id INTO c FROM contract ct JOIN job_schedule s USING(job_id) WHERE ct.worker_id=w AND s.starts_at=t+interval '2 h';
    UPDATE job_schedule SET starts_at=clock_timestamp() WHERE job_id=(SELECT job_id FROM contract WHERE id=c);
    PERFORM progress(gen_random_uuid(),w,c,'START');
END $$;
ROLLBACK;
