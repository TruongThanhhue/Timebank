\set ON_ERROR_STOP 1
-- V42: phạt người chưa xác minh email, một hợp đồng hỏng không chặn cả hàng, đổi ý trước khi ký quỹ, hủy tài khoản.
-- Kết thúc bằng ROLLBACK.
BEGIN;
\ir old-limit.sql
SET LOCAL search_path = pg_catalog,tb,pg_temp;
CREATE FUNCTION pg_temp.person(p_verified boolean) RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE m uuid:=gen_random_uuid(); BEGIN
    INSERT INTO member VALUES(m); INSERT INTO member_profile(member_id,display_name) VALUES(m,'Người thử');
    INSERT INTO account(id,email,password_hash,email_verified_at)
        VALUES(m,m||'@v42.test','x',CASE WHEN p_verified THEN now() END);
    RETURN m; END $$;
-- Tin 50 coin của p_boss đã chọn p_worker, chưa ký quỹ. Trả về mã tin.
CREATE FUNCTION pg_temp.chosen(p_boss uuid,p_worker uuid) RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE j uuid; BEGIN
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price,max_applicants,deadline)
        VALUES(p_boss,'Việc V42','M','java','ONLINE',0,50,1,now()+interval '1 day') RETURNING id INTO j;
    PERFORM reserve_job_application(p_worker,j,0,'Nhận'); PERFORM apply_for_job(p_worker,j);
    UPDATE job_submission SET status='ACCEPTED' WHERE job_id=j;
    RETURN j; END $$;
CREATE FUNCTION pg_temp.started(p_boss uuid,p_worker uuid) RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE c uuid:=hold(gen_random_uuid(),p_boss,pg_temp.chosen(p_boss,p_worker),p_worker); BEGIN
    INSERT INTO job_schedule SELECT job_id,now()-interval '1 s',now()+interval '1 h' FROM contract WHERE id=c;
    PERFORM progress(gen_random_uuid(),p_worker,c,'START'); RETURN c; END $$;
CREATE FUNCTION pg_temp.told(p_member uuid,p_text text) RETURNS boolean LANGUAGE sql AS
    'SELECT EXISTS (SELECT FROM notification WHERE member_id=p_member AND body LIKE p_text)';
DO $$
DECLARE a uuid; b uuid; boss uuid; w uuid; j uuid; k uuid; v boolean;
BEGIN
    -- 1. Cày xu: ví 0, phạt 10% của 50. Đã xác minh email thì nợ 5, chưa xác minh thì không ai được cộng coin.
    FOREACH v IN ARRAY ARRAY[true,false] LOOP
        boss := pg_temp.person(true); w := pg_temp.person(v); a := pg_temp.started(boss,w);
        PERFORM finish(gen_random_uuid(),w,a,'CANCEL');
        ASSERT (SELECT penalty_due=5 AND penalty_paid=CASE WHEN v THEN 5 ELSE 0 END FROM escrow WHERE contract_id=a),'mức thu';
        ASSERT (SELECT balance=CASE WHEN v THEN -5 ELSE 0 END FROM wallet WHERE member_id=w),'ví người làm';
        ASSERT (SELECT balance=CASE WHEN v THEN 5 ELSE 0 END FROM wallet WHERE member_id=boss),'ví người thuê';
    END LOOP;

    -- 2. B10: ví ký quỹ của hợp đồng cũ nhất bị hỏng, hợp đồng sau vẫn được trả tiền.
    a := pg_temp.started(pg_temp.person(true),pg_temp.person(true));
    b := pg_temp.started(pg_temp.person(true),pg_temp.person(true));
    PERFORM submit_file(gen_random_uuid(),worker_id,id,'xong') FROM contract WHERE id IN (a,b);
    UPDATE job_schedule SET starts_at=now()-interval '99 h',ends_at=now()-interval '98 h'
        WHERE job_id IN (SELECT job_id FROM contract WHERE id IN (a,b));
    UPDATE escrow SET submitted_at=now()-interval '90 h' WHERE contract_id=a;
    UPDATE escrow SET submitted_at=now()-interval '49 h' WHERE contract_id=b;
    UPDATE wallet SET balance=0 WHERE contract_id=a;
    ASSERT (SELECT release_due())=b,'bỏ qua hợp đồng hỏng';
    ASSERT NOT EXISTS (SELECT FROM release_due()),'không trả lần hai';
    ASSERT (SELECT state FROM escrow WHERE contract_id=a)='SUBMITTED','hợp đồng hỏng còn nguyên để sửa';

    -- 3. S05: chưa ký quỹ thì người làm rút được, người thuê bỏ chọn được, tin mở lại. Ký quỹ rồi thì không.
    boss := pg_temp.person(true); w := pg_temp.person(true);
    j := pg_temp.chosen(boss,w);
    ASSERT (SELECT state FROM job_board WHERE id=j)='FILLED','đã chọn người';
    UPDATE job_submission SET status='WITHDRAWN' WHERE job_id=j;
    ASSERT (SELECT state FROM job_board WHERE id=j)='OPEN' AND (SELECT published FROM search_doc WHERE job_id=j),'tin mở lại';
    ASSERT pg_temp.told(boss,'%đã rút khỏi%') AND NOT pg_temp.told(w,'%đã rút khỏi%'),'báo người thuê';
    j := pg_temp.chosen(boss,w);
    UPDATE job_submission SET status='REJECTED' WHERE job_id=j;
    ASSERT pg_temp.told(w,'%đã bỏ chọn bạn%'),'báo người làm';
    BEGIN PERFORM hold(gen_random_uuid(),boss,j,w); RAISE 'SHOULD_FAIL';
    EXCEPTION WHEN SQLSTATE 'P1207' THEN NULL; END;
    a := pg_temp.started(boss,w);
    BEGIN UPDATE job_submission s SET status='WITHDRAWN' FROM contract c WHERE c.id=a AND s.job_id=c.job_id; RAISE 'SHOULD_FAIL';
    EXCEPTION WHEN SQLSTATE 'P1207' THEN NULL; END;

    -- 4. Hủy tài khoản: tin của mình đóng, đơn khép lại, lịch sắp tới hủy, việc đã qua giữ nguyên.
    boss := pg_temp.person(true); w := pg_temp.person(true); k := pg_temp.person(true);
    a := pg_temp.chosen(k,w); b := pg_temp.chosen(boss,k);
    INSERT INTO booking(id,requester_id,recipient_id,title,skill_code,work_mode,starts_at,ends_at,status,created_at,updated_at,
            change_author,change_start,change_end)
        SELECT gen_random_uuid(),CASE n WHEN 1 THEN k ELSE w END,CASE n WHEN 1 THEN w ELSE k END,'Lịch '||n,'java','ONLINE',
            t,t+interval '1 h',(ARRAY['PENDING','RESCHEDULE_PENDING','CONFIRMED'])[n],t-interval '9 d',t-interval '9 d',
            CASE n WHEN 2 THEN k END,CASE n WHEN 2 THEN t+interval '1 d' END,CASE n WHEN 2 THEN t+interval '25 h' END
        FROM generate_series(1,3) n,LATERAL (SELECT date_trunc('hour',now())+CASE n WHEN 3 THEN interval '-2 d' ELSE n*interval '1 d' END AS t) x;
    PERFORM close_account(k);
    ASSERT (SELECT status FROM job_submission WHERE job_id=a)='REJECTED','tin của mình';
    ASSERT (SELECT state FROM job_board WHERE id=a)='CLOSED','đóng tin';
    ASSERT (SELECT status FROM job_submission WHERE job_id=b)='WITHDRAWN','đơn của mình';
    ASSERT (SELECT state FROM job_board WHERE id=b)='OPEN','người thuê chọn lại được ngay';
    ASSERT (SELECT string_agg(status,',' ORDER BY title)='CANCELLED,CANCELLED,CONFIRMED' FROM booking WHERE k IN (requester_id,recipient_id)),'lịch';
    ASSERT (SELECT count(*)=2 FROM booking_event WHERE actor_id=k AND action='CANCEL' AND version=1),'lịch sử lịch hẹn';
    ASSERT (SELECT count(*)=2 FROM notification WHERE member_id=w AND body LIKE 'Lịch hẹn%đã hủy%'),'báo đối tác';
    RAISE NOTICE 'PASS V42';
END $$;
ROLLBACK;
