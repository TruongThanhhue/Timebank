\set ON_ERROR_STOP 1
-- V37: mất lịch không tự giải ngân, chỉ bắt đầu trong khung giờ, người thuê không tự hủy sau khi bắt đầu,
-- thông báo, F04 thấy ca đã ký quỹ. Kết thúc bằng ROLLBACK.
BEGIN;
\ir old-limit.sql
SET LOCAL search_path = pg_catalog,tb,pg_temp;
-- Hợp đồng 20 coin, giờ hẹn p_start, đã ký quỹ. Trả về mã hợp đồng.
CREATE FUNCTION pg_temp.held(p_start timestamptz) RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE boss uuid:=gen_random_uuid(); w uuid:=gen_random_uuid(); j uuid; room uuid;
BEGIN
    INSERT INTO member VALUES(boss),(w); INSERT INTO member_profile(member_id,display_name) VALUES(boss,'Chủ'),(w,'Thợ');
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price)
        SELECT boss,'Việc V37','M',code,'ONLINE',0,20 FROM skill LIMIT 1 RETURNING id INTO j;
    PERFORM apply_for_job(w,j);
    INSERT INTO job_submission(job_id,worker_id,message,status,submitted_at) VALUES(j,w,'Nhận','ACCEPTED',now()) RETURNING id INTO room;
    INSERT INTO negotiation_message(room_id,sender_id,body,hours,price,starts_at,status) VALUES(room,w,'Đề xuất',2,20,p_start,'ACCEPTED');
    PERFORM sign_terms(room);
    RETURN hold(gen_random_uuid(),boss,j,w,(SELECT terms_hash FROM escrow_board WHERE job_id=j));
END $$;
CREATE FUNCTION pg_temp.err(p_sql text) RETURNS text LANGUAGE plpgsql AS $$
BEGIN EXECUTE p_sql; RETURN 'OK'; EXCEPTION WHEN raise_exception THEN RETURN SQLERRM; END $$;
CREATE FUNCTION pg_temp.c(p uuid) RETURNS contract LANGUAGE sql AS 'SELECT * FROM contract WHERE id=p';
DO $$
DECLARE a uuid; b uuid; x uuid; t timestamptz:=now()+interval '7 days'; r text;
BEGIN
    -- 1. Khung giờ: sớm thì TOO_EARLY, qua giờ thì SLOT_OVER, mất lịch thì SLOT_REQUIRED.
    a := pg_temp.held(t);
    r := pg_temp.err(format('SELECT progress(gen_random_uuid(),%L,%L,''START'')',(pg_temp.c(a)).worker_id,a)); ASSERT r='TOO_EARLY',r;
    UPDATE job_schedule SET starts_at=now()-interval '3 h',ends_at=now()-interval '1 h' WHERE job_id=(pg_temp.c(a)).job_id;
    r := pg_temp.err(format('SELECT progress(gen_random_uuid(),%L,%L,''START'')',(pg_temp.c(a)).worker_id,a)); ASSERT r='SLOT_OVER',r;
    DELETE FROM job_schedule WHERE job_id=(pg_temp.c(a)).job_id;
    r := pg_temp.err(format('SELECT progress(gen_random_uuid(),%L,%L,''START'')',(pg_temp.c(a)).worker_id,a)); ASSERT r='SLOT_REQUIRED',r;

    -- 2. Người thuê không tự hủy sau khi bắt đầu. Người làm hủy được, chịu phạt 10%.
    a := pg_temp.held(t);
    UPDATE job_schedule SET starts_at=now()-interval '1 s' WHERE job_id=(pg_temp.c(a)).job_id;
    PERFORM progress(gen_random_uuid(),(pg_temp.c(a)).worker_id,a,'START');
    r := pg_temp.err(format('SELECT finish(gen_random_uuid(),%L,%L,''CANCEL'')',(pg_temp.c(a)).employer_id,a)); ASSERT r='CANCEL_REQUIRES_DISPUTE',r;
    PERFORM finish(gen_random_uuid(),(pg_temp.c(a)).worker_id,a,'CANCEL');
    ASSERT (SELECT state='CANCELLED' AND penalty_due=2 FROM escrow WHERE contract_id=a),'người làm hủy';
    -- Trước khi bắt đầu người thuê vẫn hủy được, không bị phạt.
    a := pg_temp.held(t);
    PERFORM finish(gen_random_uuid(),(pg_temp.c(a)).employer_id,a,'CANCEL');
    ASSERT (SELECT state='CANCELLED' AND penalty_due=0 FROM escrow WHERE contract_id=a),'hủy trước khi bắt đầu';

    -- 3. Báo cáo V36-02: A còn lịch, B mất lịch, cả hai nộp trước giờ hẹn từ 49 giờ trước. Không ai được tự trả.
    a := pg_temp.held(t); b := pg_temp.held(t+interval '3 h');
    FOREACH x IN ARRAY ARRAY[a,b] LOOP
        UPDATE job_schedule SET starts_at=now()-interval '1 s' WHERE job_id=(pg_temp.c(x)).job_id;
        PERFORM progress(gen_random_uuid(),(pg_temp.c(x)).worker_id,x,'START');
        PERFORM submit_file(gen_random_uuid(),(pg_temp.c(x)).worker_id,x,'Bài nộp');
        UPDATE job_schedule SET starts_at=now()+interval '7 d',ends_at=now()+interval '7 d 2 h' WHERE job_id=(pg_temp.c(x)).job_id;
        UPDATE escrow SET submitted_at=now()-interval '49 h' WHERE contract_id=x;
    END LOOP;
    DELETE FROM job_schedule WHERE job_id=(pg_temp.c(b)).job_id;
    ASSERT NOT EXISTS (SELECT FROM release_due() AS d(id) WHERE d.id IN (a,b)),'không tự trả';
    ASSERT (SELECT count(*)=2 FROM escrow WHERE contract_id IN (a,b) AND state='SUBMITTED'),'còn chờ duyệt';
    ASSERT (SELECT count(*)=2 FROM escrow_board WHERE contract_id IN (a,b) AND submitted_at IS NULL),'không hiện hạn tự trả';
    ASSERT (SELECT balance=0 FROM wallet WHERE member_id=(pg_temp.c(b)).worker_id),'chưa trả công';
    -- Bài hợp lệ đủ 48 giờ: tự trả đúng một lần, cả hai bên được báo.
    UPDATE job_schedule SET starts_at=now()-interval '50 h',ends_at=now()-interval '48 h' WHERE job_id=(pg_temp.c(a)).job_id;
    ASSERT EXISTS (SELECT FROM release_due() AS d(id) WHERE d.id=a),'tự trả bài hợp lệ';
    ASSERT NOT EXISTS (SELECT FROM release_due() AS d(id) WHERE d.id=a),'không trả lần hai';
    ASSERT (SELECT count(*)=2 FROM notification WHERE body LIKE '%đã tự giải ngân%'
            AND member_id IN ((pg_temp.c(a)).employer_id,(pg_temp.c(a)).worker_id)),'báo tự giải ngân';
    -- V37-05: nộp kết quả thì mỗi bên nhận đúng một thông báo. Mất lịch thì nói rõ là không tự giải ngân, gửi lại không báo thêm.
    FOREACH x IN ARRAY ARRAY[a,b] LOOP
        ASSERT (SELECT count(*)=2 AND count(DISTINCT member_id)=2 FROM notification WHERE body LIKE '%đã nộp kết quả%tự giải ngân%'
                AND member_id IN ((pg_temp.c(x)).employer_id,(pg_temp.c(x)).worker_id)),'nộp bài báo cho cả hai bên';
    END LOOP;
    a := pg_temp.held(t); x := gen_random_uuid();
    UPDATE job_schedule SET starts_at=now()-interval '1 s' WHERE job_id=(pg_temp.c(a)).job_id;
    PERFORM progress(gen_random_uuid(),(pg_temp.c(a)).worker_id,a,'START');
    DELETE FROM job_schedule WHERE job_id=(pg_temp.c(a)).job_id;
    PERFORM submit_file(x,(pg_temp.c(a)).worker_id,a,'Bài nộp'); PERFORM submit_file(x,(pg_temp.c(a)).worker_id,a,'Bài nộp');
    ASSERT (SELECT count(*)=2 AND count(DISTINCT member_id)=2 FROM notification WHERE body LIKE '%đã nộp kết quả%không tự giải ngân%'
            AND member_id IN ((pg_temp.c(a)).employer_id,(pg_temp.c(a)).worker_id)),'mất lịch: cả hai biết phải duyệt tay';
    -- Đang tranh chấp thì không bao giờ tự trả.
    x := gen_random_uuid(); PERFORM progress(x,(pg_temp.c(b)).employer_id,b,'DISPUTE',x);
    ASSERT NOT EXISTS (SELECT FROM release_due() AS d(id) WHERE d.id=b),'tranh chấp';

    -- 4. F04: ca đã ký quỹ là bận với cả hai bên. Khung nối tiếp không tính. Hoàn tiền xong thì trống.
    a := pg_temp.held(t);
    ASSERT contract_busy((pg_temp.c(a)).worker_id,t+interval '30 min',t+interval '1 h'),'người làm bận';
    ASSERT contract_busy((pg_temp.c(a)).employer_id,t+interval '30 min',t+interval '1 h'),'người thuê bận';
    ASSERT NOT contract_busy((pg_temp.c(a)).worker_id,t+interval '2 h',t+interval '3 h'),'nối tiếp';
    PERFORM finish(gen_random_uuid(),(pg_temp.c(a)).worker_id,a,'REFUND');
    ASSERT NOT contract_busy((pg_temp.c(a)).worker_id,t+interval '30 min',t+interval '1 h'),'hoàn tiền thì trống';
END $$;
ROLLBACK;
