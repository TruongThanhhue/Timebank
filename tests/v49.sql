\set ON_ERROR_STOP 1
-- V49: vị trí việc, đổi email, giờ bận tự động, xử phạt, giờ đã trao đổi. Kết thúc bằng ROLLBACK.
BEGIN;
SET LOCAL search_path = pg_catalog,tb,pg_temp;
CREATE FUNCTION pg_temp.person(p_verified boolean) RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE m uuid:=gen_random_uuid(); BEGIN
    INSERT INTO member VALUES(m); INSERT INTO member_profile(member_id,display_name) VALUES(m,'Người thử');
    INSERT INTO account(id,email,password_hash) VALUES(m,m||'@v49.test','x');
    IF p_verified THEN PERFORM confirm_email(m); END IF; RETURN m; END $$;
CREATE FUNCTION pg_temp.coins(p_member uuid) RETURNS bigint LANGUAGE sql AS 'SELECT balance FROM wallet WHERE member_id=p_member';
-- p_worker ứng tuyển vào tin 20 coin của p_boss rồi đề xuất p_hours giờ từ p_start. Trả về mã phòng.
CREATE FUNCTION pg_temp.offered(p_boss uuid,p_worker uuid,p_start timestamptz,p_hours integer) RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE j uuid; r uuid; BEGIN
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price,max_applicants,deadline)
        VALUES(p_boss,'Việc V49','M','java','ONLINE',0,20,2,now()+interval '1 day') RETURNING id INTO j;
    PERFORM reserve_job_application(p_worker,j,0,'Nhận'); PERFORM apply_for_job(p_worker,j);
    SELECT id INTO r FROM job_submission WHERE job_id=j;
    INSERT INTO negotiation_message(room_id,sender_id,body,hours,price,status,starts_at)
        VALUES(r,p_worker,'Đề xuất',p_hours,20,'PENDING',p_start);
    RETURN r; END $$;
CREATE FUNCTION pg_temp.offer(p_room uuid) RETURNS bigint LANGUAGE sql AS 'SELECT max(id) FROM negotiation_message WHERE room_id=p_room';
CREATE FUNCTION pg_temp.agree(p_room uuid) RETURNS void LANGUAGE sql AS
    'UPDATE negotiation_message SET status=''ACCEPTED'' WHERE id=pg_temp.offer(p_room)';
CREATE FUNCTION pg_temp.reported(p_from uuid,p_target uuid,p_admin uuid) RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE r uuid; BEGIN
    INSERT INTO report(reporter_id,target_id,reason) VALUES(p_from,p_target,'Không làm đúng như đã hẹn') RETURNING id INTO r;
    PERFORM change_report(r,p_admin,0,'CLAIM',NULL,NULL); RETURN r; END $$;
DO $$
DECLARE a uuid; b uuid; c uuid; boss uuid; ad uuid; r uuid; j uuid; k uuid; t timestamptz:=date_trunc('hour',now())+interval '3 days'; n bigint;
BEGIN
    -- 1. Vị trí chỉ cho việc trực tiếp, đủ cặp, làm tròn 3 số lẻ.
    boss := pg_temp.person(true);
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price,max_applicants,deadline,latitude,longitude)
        VALUES(boss,'Gần','M','java','OFFLINE',0,20,1,now()+interval '1 day',21.0367891,105.7823456) RETURNING id INTO j;
    ASSERT (SELECT latitude=21.037 AND longitude=105.782 FROM job_board WHERE id=j),'làm tròn khoảng 110 m';
    BEGIN UPDATE job SET longitude=NULL WHERE id=j; RAISE 'SHOULD_FAIL'; EXCEPTION WHEN check_violation THEN NULL; END;
    BEGIN UPDATE job SET work_mode='ONLINE' WHERE id=j; RAISE 'SHOULD_FAIL'; EXCEPTION WHEN check_violation THEN NULL; END;
    BEGIN UPDATE job SET latitude=90.001 WHERE id=j; RAISE 'SHOULD_FAIL'; EXCEPTION WHEN check_violation THEN NULL; END;

    -- 2. Quà 50 coin: một lần cho mỗi hộp thư và mỗi tài khoản, đổi email không nhận thêm.
    a := pg_temp.person(false); ASSERT pg_temp.coins(a)=0,'chưa xác minh thì chưa có quà';
    PERFORM confirm_email(a); PERFORM confirm_email(a); ASSERT pg_temp.coins(a)=50,'xác minh hai lần vẫn 50';
    UPDATE account SET new_email='moi-'||id||'@v49.test' WHERE id=a;
    PERFORM change_email(a);
    ASSERT (SELECT email='moi-'||id||'@v49.test' AND new_email IS NULL AND email_verified_at IS NOT NULL FROM account WHERE id=a),'đổi email';
    ASSERT pg_temp.coins(a)=50,'đổi email không nhận quà lần hai';
    BEGIN PERFORM change_email(a); RAISE 'SHOULD_FAIL'; EXCEPTION WHEN raise_exception THEN ASSERT SQLERRM='FORBIDDEN'; END;

    -- 3. Chốt đề xuất thì cả hai cùng bận, sát giờ thì được, chồng một phút thì không.
    a := pg_temp.person(true); b := pg_temp.person(true); c := pg_temp.person(true);
    r := pg_temp.offered(a,b,t,2);
    ASSERT can_agree(r,pg_temp.offer(r)) AND NOT contract_busy(b,t,t+interval '2 h'),'đề xuất đang chờ chưa làm ai bận';
    PERFORM pg_temp.agree(r);
    ASSERT (SELECT count(*)=2 FROM unnest(ARRAY[a,b]) m WHERE contract_busy(m,t,t+interval '2 h')),'cả hai cùng bận';
    ASSERT (SELECT NOT held AND starts_at=t AND ends_at=t+interval '2 h' FROM work_calendar(a)),'hiện trong lịch';
    k := pg_temp.offered(c,b,t+interval '119 min',1); ASSERT NOT can_agree(k,pg_temp.offer(k)),'chồng một phút';
    UPDATE negotiation_message SET starts_at=t+interval '120 min' WHERE id=pg_temp.offer(k); ASSERT can_agree(k,pg_temp.offer(k)),'nối tiếp';
    ASSERT can_agree(r,pg_temp.offer(r)),'chốt lại chính việc này thì không tự chặn mình';
    INSERT INTO availability(member_id,starts_at,ends_at,busy) VALUES(c,t+interval '2 h',t+interval '3 h',true);
    ASSERT NOT can_agree(k,pg_temp.offer(k)),'giờ tự đánh dấu bận cũng chặn';
    UPDATE job_submission SET status='WITHDRAWN' WHERE id=r;
    ASSERT NOT contract_busy(a,t,t+interval '2 h') AND NOT EXISTS (SELECT FROM work_calendar(b)),'rút đơn thì giờ trống lại';

    -- 4. Duyệt đơn tố cáo kèm phạt: coin về người tố cáo, sao trừ vào điểm uy tín, thấp nhất 1.
    ad := pg_temp.person(false); UPDATE account SET role='ADMIN' WHERE id=ad;
    r := pg_temp.reported(a,b,ad);
    BEGIN PERFORM change_report(r,ad,1,'REJECT','Không đủ bằng chứng.',NULL,10); RAISE 'SHOULD_FAIL';
    EXCEPTION WHEN SQLSTATE 'F0807' THEN NULL; END;
    BEGIN PERFORM change_report(r,ad,1,'RESOLVE','Đã xác minh vi phạm.',NULL,51); RAISE 'SHOULD_FAIL';
    EXCEPTION WHEN SQLSTATE 'F4901' THEN NULL; END;
    ASSERT (SELECT status='UNDER_REVIEW' FROM report WHERE id=r) AND NOT EXISTS (SELECT FROM penalty WHERE report_id=r),'phạt lỗi thì đơn còn nguyên';
    PERFORM change_report(r,ad,1,'RESOLVE','Đã xác minh vi phạm.',NULL,50,0.5);
    ASSERT pg_temp.coins(a)=100 AND pg_temp.coins(b)=0,'coin chuyển sang người tố cáo';
    ASSERT (SELECT body LIKE '%trừ 50 TimeCoin, trừ 0,5 sao uy tín.' AND body NOT LIKE '%tố cáo%' FROM notification
            WHERE member_id=b AND body LIKE 'Quản trị viên đã xử phạt%'),'báo người bị phạt, không nói ai tố cáo';
    BEGIN UPDATE penalty SET coins=0 WHERE report_id=r; RAISE 'SHOULD_FAIL'; EXCEPTION WHEN raise_exception THEN
        ASSERT SQLERRM<>'SHOULD_FAIL','sổ phạt không sửa được'; END;
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price)
        VALUES(a,'Việc V49','M','java','ONLINE',0,1) RETURNING id INTO j;
    PERFORM apply_for_job(b,j); INSERT INTO job_submission(job_id,worker_id,message,status,submitted_at) VALUES(j,b,'Nhận','ACCEPTED',now());
    k := hold(gen_random_uuid(),a,j,b); PERFORM progress(gen_random_uuid(),b,k,'START'); PERFORM submit_file(gen_random_uuid(),b,k,'xong');
    PERFORM finish(gen_random_uuid(),a,k,'ACCEPT'); PERFORM rate(k,a,5); PERFORM rate(k,b,4);
    ASSERT (SELECT stars=4.5 AND ratings=1 FROM reputation WHERE member_id=b),'5 sao trừ 0,5 sao bị phạt';
    ASSERT (SELECT stars=4 FROM reputation WHERE member_id=a),'người khác không đổi';
    FOR n IN 1..2 LOOP PERFORM change_report(pg_temp.reported(a,b,ad),ad,1,'RESOLVE','Tái phạm lần nữa.',NULL,0,2); END LOOP;
    ASSERT (SELECT stars=1 FROM reputation WHERE member_id=b),'thấp nhất là 1 sao';

    -- 5. Khóa: không đăng nhập, tin đóng, Quên mật khẩu không tự mở. Quản trị viên không khóa được nhau.
    r := pg_temp.offered(b,c,t,1); r := pg_temp.reported(a,b,ad);
    PERFORM change_report(r,ad,1,'RESOLVE','Tái phạm nhiều lần.',NULL,0,0,true);
    ASSERT (SELECT NOT active AND closed_at IS NULL FROM account WHERE id=b),'bị khóa, khác với tự hủy';
    ASSERT NOT EXISTS (SELECT FROM job WHERE employer_id=b AND open),'tin đã đóng';
    PERFORM confirm_email(b); ASSERT (SELECT NOT active FROM account WHERE id=b),'xác minh email không mở khóa';
    ASSERT NOT unlock_account(a,b) AND unlock_account(ad,b) AND NOT unlock_account(ad,b),'chỉ quản trị viên mở, một lần';
    k := pg_temp.person(false); UPDATE account SET role='ADMIN' WHERE id=k;
    r := pg_temp.reported(a,k,ad);
    BEGIN PERFORM change_report(r,ad,1,'RESOLVE','Quản trị viên vi phạm.',NULL,0,0,true); RAISE 'SHOULD_FAIL';
    EXCEPTION WHEN SQLSTATE 'F4902' THEN NULL; END;

    -- 6. Cảnh báo gian lận: coin về quỹ, mỗi người một lần, người ngoài cảnh báo và cảnh báo đã bỏ qua thì không.
    INSERT INTO risk_alert(kind,subject,members,contracts,volume,found_at)
        VALUES('CLONE','v49',ARRAY[a,c],'{}',0,clock_timestamp()) RETURNING id INTO r;
    SELECT balance INTO n FROM wallet WHERE kind='TREASURY';
    ASSERT NOT handle_alert(ad,r,b,0,0,false,'Không nằm trong nhóm này'),'người ngoài';
    ASSERT NOT handle_alert(a,r,c,0,0,false,'Người thường không xử lý được'),'không phải quản trị viên';
    ASSERT handle_alert(ad,r,c,20,0,false,'Lập nhiều tài khoản nhận quà') AND NOT handle_alert(ad,r,c,20,0,false,'Lập nhiều tài khoản nhận quà');
    ASSERT pg_temp.coins(c)=30 AND (SELECT balance=n+20 FROM wallet WHERE kind='TREASURY'),'coin về quỹ, chỉ một lần';
    ASSERT (SELECT state='HANDLED' FROM risk_alert WHERE id=r),'chuyển sang Đã xử lý';
    ASSERT handle_alert(ad,r,a,0,0,false,'Nhắc nhở người còn lại') AND pg_temp.coins(a)=99,'nhắc nhở không trừ gì';
    ASSERT EXISTS (SELECT FROM notification WHERE member_id=a AND body LIKE 'Quản trị viên nhắc nhở%');
    UPDATE risk_alert SET state='DISMISSED',reason='Đã kiểm tra, bỏ qua',found_at=clock_timestamp() WHERE id=r;
    ASSERT NOT handle_alert(ad,r,c,1,0,false,'Cảnh báo này đã bỏ qua'),'đã bỏ qua';

    -- 7. Người mới có 0 giờ trao đổi. Chỉ tính lịch hẹn cả hai đã xác nhận xong.
    ASSERT traded_hours(a)=0;
    INSERT INTO booking(id,requester_id,recipient_id,title,skill_code,work_mode,starts_at,ends_at,status,requester_done,recipient_done,created_at,updated_at)
        SELECT gen_random_uuid(),a,c,'Lịch '||x,'java','ONLINE',t-x*interval '9 d',t-x*interval '9 d'+interval '90 min',
            CASE x WHEN 1 THEN 'COMPLETED' ELSE 'CONFIRMED' END,x=1,x=1,t-interval '30 d',now() FROM generate_series(1,2) x;
    ASSERT traded_hours(a)=1.5 AND traded_hours(c)=1.5,'90 phút là 1,5 giờ';
    RAISE NOTICE 'PASS V49';
END $$;
-- Tài khoản ứng dụng không gọi thẳng được hàm phạt và không ghi được sổ phạt.
SET LOCAL ROLE tb_backend;
DO $$ BEGIN
    ASSERT NOT has_function_privilege('tb.punish(uuid,uuid,uuid,uuid,bigint,numeric,boolean,text)','EXECUTE');
    ASSERT NOT has_function_privilege('tb.stop_account(uuid)','EXECUTE');
    ASSERT NOT has_table_privilege('tb.penalty','INSERT') AND NOT has_table_privilege('tb.penalty','UPDATE');
END $$;
ROLLBACK;
