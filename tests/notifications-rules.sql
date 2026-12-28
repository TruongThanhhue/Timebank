-- F15. Quy tắc thông báo và giám sát gian lận. In bảng kết quả, có dòng LỖI thì dừng với mã lỗi.
-- Chạy trên database tạm đã nạp đủ migration: psql -X -v ON_ERROR_STOP=1 -f tests/notifications-rules.sql
\set ON_ERROR_STOP 1
\set QUIET 1
BEGIN;
\ir old-limit.sql
SET LOCAL search_path=pg_catalog,tb,pg_temp;
CREATE TEMP TABLE result(id text, name text, ok boolean, detail text);

CREATE FUNCTION pg_temp.person(mail text) RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE p uuid:=gen_random_uuid();
BEGIN
    INSERT INTO member VALUES(p);
    INSERT INTO member_profile(member_id,display_name) VALUES(p,'F15');
    INSERT INTO account(id,email,password_hash) VALUES(p,mail,'x');
    PERFORM confirm_email(p); -- nhận 50 TimeCoin chào mừng
    RETURN p;
END $$;
-- Tạo tin, ứng tuyển, ký quỹ. Trả về mã hợp đồng.
CREATE FUNCTION pg_temp.held(boss uuid,worker uuid,title text,price bigint) RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE j uuid;
BEGIN
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price)
        VALUES(boss,title,'Mô tả','java','ONLINE',0,price) RETURNING id INTO j;
    PERFORM apply_for_job(worker,j);
    RETURN hold(gen_random_uuid(),boss,j,worker,NULL);
END $$;
CREATE FUNCTION pg_temp.submit(worker uuid,c uuid) RETURNS void LANGUAGE plpgsql AS $$
BEGIN
    PERFORM progress(gen_random_uuid(),worker,c,'START');
    PERFORM submit_file(gen_random_uuid(),worker,c,'xong');
END $$;
CREATE FUNCTION pg_temp.paid(boss uuid,worker uuid,price bigint) RETURNS void LANGUAGE plpgsql AS $$
DECLARE c uuid:=pg_temp.held(boss,worker,'Việc giả',price);
BEGIN
    PERFORM pg_temp.submit(worker,c);
    PERFORM finish(gen_random_uuid(),boss,c,'ACCEPT');
END $$;
CREATE FUNCTION pg_temp.last_notice() RETURNS bigint LANGUAGE sql AS 'SELECT coalesce(max(id),0) FROM tb.notification';
CREATE FUNCTION pg_temp.notices(p uuid,since bigint) RETURNS text LANGUAGE sql AS
    $$SELECT coalesce(string_agg(body,' | ' ORDER BY id),'(không có tin nào)') FROM tb.notification WHERE member_id=p AND id>since$$;
-- Trạng thái của cảnh báo loại k về người p, như quản trị viên thấy. NULL là không có.
CREATE FUNCTION pg_temp.alert(adm uuid,p uuid,k text) RETURNS text LANGUAGE sql AS $$
    SELECT x->>'state' FROM jsonb_array_elements(tb.risk_alerts(adm)) x
    WHERE x->>'kind'=k AND EXISTS(SELECT FROM jsonb_array_elements(x->'members') m WHERE m->>'id'=p::text) $$;
CREATE FUNCTION pg_temp.alert_id(p uuid,k text) RETURNS uuid LANGUAGE sql AS
    $$SELECT id FROM tb.risk_alert WHERE kind=k AND p=ANY(members)$$;
CREATE FUNCTION pg_temp.expect(id text,name text,ok boolean,detail text DEFAULT NULL) RETURNS void LANGUAGE sql AS
    'INSERT INTO result VALUES(id,name,coalesce(ok,false),detail)';

DO $$
DECLARE
    adm uuid:=pg_temp.person('adm@f15.test'); main uuid:=pg_temp.person('chinh@f15.test');
    a uuid:=pg_temp.person('a@f15.test'); b uuid:=pg_temp.person('b@f15.test'); x uuid:=pg_temp.person('c@f15.test');
    boss uuid:=pg_temp.person('thue@f15.test'); worker uuid:=pg_temp.person('lam@f15.test');
    t1 uuid:=pg_temp.person('thay@f15.test'); r1 uuid:=pg_temp.person('r1@f15.test');
    r2 uuid:=pg_temp.person('r2@f15.test'); r3 uuid:=pg_temp.person('r3@f15.test');
    c uuid; n bigint; i int;
BEGIN
    UPDATE account SET role='ADMIN' WHERE id=adm;

    -- F15-02: 6 email thật dồn 50 TimeCoin chào mừng về một tài khoản.
    FOR i IN 1..6 LOOP PERFORM pg_temp.paid(pg_temp.person('phu@mail'||i||'.test'),main,50); END LOOP;
    -- Vòng tròn A thuê B, B thuê C, C thuê A.
    FOR i IN 1..5 LOOP
        PERFORM pg_temp.paid(a,b,10); PERFORM pg_temp.paid(b,x,10); PERFORM pg_temp.paid(x,a,10);
    END LOOP;
    n:=pg_temp.last_notice(); PERFORM scan_risks();
    PERFORM pg_temp.expect('F15-02','6 tài khoản phụ dồn xu về 1 ví có cảnh báo',pg_temp.alert(adm,main,'FUNNEL')='NEW',
        'ví chính '||(SELECT balance FROM wallet WHERE member_id=main)||' TimeCoin');
    PERFORM pg_temp.expect('F15-02','Vòng tròn 3 người có cảnh báo, đúng một dòng',pg_temp.alert(adm,b,'RING')='NEW'
        AND (SELECT count(*)=1 FROM risk_alert WHERE kind='RING' AND a=ANY(members)));
    PERFORM pg_temp.expect('F15-16','Quản trị viên nhận tin khi có dấu hiệu mới',pg_temp.notices(adm,n) LIKE '%dấu hiệu gian lận mới%',
        pg_temp.notices(adm,n));
    n:=pg_temp.last_notice(); PERFORM scan_risks();
    PERFORM pg_temp.expect('F15-16','Quét lại không báo trùng',pg_temp.last_notice()=n);

    -- Ranh giới: 2 người trả, vòng chỉ một lượt, và 9 lần một chiều thì không báo. Đủ 10 lần thì báo.
    FOR i IN 1..2 LOOP PERFORM pg_temp.paid(pg_temp.person('hai'||i||'@f15.test'),t1,20); END LOOP;
    PERFORM pg_temp.paid(r1,r2,5); PERFORM pg_temp.paid(r2,r3,5); PERFORM pg_temp.paid(r3,r1,5);
    FOR i IN 1..9 LOOP PERFORM pg_temp.paid(r1,t1,1); END LOOP;
    PERFORM scan_risks();
    PERFORM pg_temp.expect('F15-02','2 người trả cho một người thì chưa báo',pg_temp.alert(adm,t1,'FUNNEL') IS NULL);
    PERFORM pg_temp.expect('F15-02','Vòng 3 người mới một lượt thì chưa báo',pg_temp.alert(adm,r2,'RING') IS NULL);
    PERFORM pg_temp.expect('F15-02','Thuê một chiều 9 lần thì chưa báo',pg_temp.alert(adm,r1,'REPEAT') IS NULL);
    PERFORM pg_temp.paid(r1,t1,1); PERFORM scan_risks();
    PERFORM pg_temp.expect('F15-02','Thuê một chiều đủ 10 lần thì báo',pg_temp.alert(adm,r1,'REPEAT')='NEW');

    -- F15-13: đã xem, bỏ qua kèm lý do, mở lại khi có nhiều bằng chứng mới.
    PERFORM pg_temp.expect('F15-13','Đánh dấu đã xem',review_alert(adm,pg_temp.alert_id(b,'RING'),'ACKNOWLEDGED',NULL)
        AND pg_temp.alert(adm,b,'RING')='ACKNOWLEDGED');
    PERFORM pg_temp.expect('F15-13','Bỏ qua kèm lý do',review_alert(adm,pg_temp.alert_id(b,'RING'),'DISMISSED','Nhóm học chung lớp')
        AND pg_temp.alert(adm,b,'RING')='DISMISSED');
    PERFORM pg_temp.expect('F15-13','Đã bỏ qua thì không xử lý lần nữa',
        NOT review_alert(adm,pg_temp.alert_id(b,'RING'),'ACKNOWLEDGED',NULL));
    PERFORM pg_temp.paid(a,b,10); PERFORM scan_risks();
    PERFORM pg_temp.expect('F15-13','Thêm một hợp đồng thì chưa mở lại',pg_temp.alert(adm,b,'RING')='DISMISSED');
    FOR i IN 1..5 LOOP
        PERFORM pg_temp.paid(a,b,1); PERFORM pg_temp.paid(b,x,1); PERFORM pg_temp.paid(x,a,1);
    END LOOP;
    PERFORM scan_risks();
    PERFORM pg_temp.expect('F15-13','Số hợp đồng tăng gấp đôi thì mở lại',pg_temp.alert(adm,b,'RING')='NEW');
    PERFORM pg_temp.expect('F15-13','Thành viên thường không đọc, không xử lý được',risk_alerts(a)='[]'
        AND NOT review_alert(a,pg_temp.alert_id(main,'FUNNEL'),'ACKNOWLEDGED',NULL));
    UPDATE account SET role='ADMIN' WHERE id=main;
    PERFORM pg_temp.expect('F15-13','Quản trị viên không thấy, không tự xử lý cảnh báo về mình',pg_temp.alert(main,main,'FUNNEL') IS NULL
        AND NOT review_alert(main,pg_temp.alert_id(main,'FUNNEL'),'ACKNOWLEDGED',NULL));
    UPDATE account SET role='USER' WHERE id=main;

    -- F15-03: người trong cuộc phải nhận tin khi hợp đồng đổi trạng thái.
    n:=pg_temp.last_notice(); c:=pg_temp.held(boss,worker,'Dạy guitar',10);
    INSERT INTO result VALUES('F15-03','Người làm nhận tin khi việc được ký quỹ',
        pg_temp.notices(worker,n) LIKE '%Dạy guitar%',pg_temp.notices(worker,n));
    n:=pg_temp.last_notice(); PERFORM finish(gen_random_uuid(),boss,c,'CANCEL');
    INSERT INTO result VALUES('F15-03','Người làm nhận tin khi người thuê hủy',
        pg_temp.notices(worker,n) LIKE '%Dạy guitar%',pg_temp.notices(worker,n));
    c:=pg_temp.held(boss,worker,'Dịch tài liệu',10);
    n:=pg_temp.last_notice(); PERFORM finish(gen_random_uuid(),worker,c,'REFUND');
    INSERT INTO result VALUES('F15-03','Người làm trả việc: tin cho người thuê có tên việc',
        pg_temp.notices(boss,n) LIKE '%Dịch tài liệu%',pg_temp.notices(boss,n));
    c:=pg_temp.held(boss,worker,'Sửa máy tính',10);
    n:=pg_temp.last_notice(); PERFORM progress(gen_random_uuid(),worker,c,'START');
    INSERT INTO result VALUES('F15-03','Người thuê nhận tin khi người làm bắt đầu',
        pg_temp.notices(boss,n) LIKE '%Sửa máy tính%',pg_temp.notices(boss,n));
    PERFORM submit_file(gen_random_uuid(),worker,c,'xong');
    n:=pg_temp.last_notice(); PERFORM open_dispute(gen_random_uuid(),boss,c,'Bài nộp không đúng yêu cầu');
    PERFORM pg_temp.expect('F15-16','Quản trị viên nhận tin khi có tranh chấp',pg_temp.notices(adm,n) LIKE '%tranh chấp mới%',
        pg_temp.notices(adm,n));
    n:=pg_temp.last_notice(); PERFORM admin_resolve(gen_random_uuid(),adm,c,0,'Bài nộp sai yêu cầu');
    INSERT INTO result VALUES('F15-03','Người làm nhận tin khi admin xử cho người thuê',
        pg_temp.notices(worker,n)<>'(không có tin nào)',pg_temp.notices(worker,n));
END $$;

-- F15-04: hợp đồng có giờ hẹn chốt trong chat, còn 10 phút là tới giờ.
DO $$
DECLARE
    boss uuid:=pg_temp.person('hen1@f15.test'); worker uuid:=pg_temp.person('hen2@f15.test');
    j uuid; r uuid; n bigint; t timestamptz:=clock_timestamp()+interval '10 minutes'; h text;
BEGIN
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price,max_applicants,deadline)
        VALUES(boss,'Học tại thư viện','Mô tả','java','OFFLINE',0,10,3,now()+interval '3 days') RETURNING id INTO j;
    r:=reserve_job_application(worker,j,0,'ok');
    INSERT INTO negotiation_message(room_id,sender_id,body,hours,price,starts_at,status)
        VALUES(r,worker,'Đề xuất',2,10,t,'PENDING');
    UPDATE negotiation_message SET status='ACCEPTED' WHERE room_id=r;
    h:=sign_terms(r);
    PERFORM apply_for_job(worker,j);
    UPDATE job_submission SET status='ACCEPTED' WHERE id=r;
    PERFORM hold(gen_random_uuid(),boss,j,worker,h);
    n:=pg_temp.last_notice(); PERFORM send_reminders();
    INSERT INTO result VALUES('F15-04','Nhắc hai bên trước giờ làm của hợp đồng',
        pg_temp.notices(boss,n) LIKE '%thư viện%' AND pg_temp.notices(worker,n) LIKE '%thư viện%',pg_temp.notices(worker,n));
END $$;

-- F15-15: nhắn liên tục thì một phòng một dòng, đã đọc thì tin sau là dòng mới. Đề xuất luôn báo riêng.
DO $$
DECLARE
    boss uuid:=pg_temp.person('chat1@f15.test'); worker uuid:=pg_temp.person('chat2@f15.test');
    j uuid; r uuid; n bigint; first bigint; i int;
BEGIN
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price,max_applicants,deadline)
        VALUES(boss,'Ôn thi','Mô tả','java','ONLINE',0,10,3,now()+interval '3 days') RETURNING id INTO j;
    r:=reserve_job_application(worker,j,0,'ok');
    PERFORM apply_for_job(worker,j);
    n:=pg_temp.last_notice();
    INSERT INTO negotiation_message(room_id,sender_id,body) VALUES(r,worker,'một');
    first:=pg_temp.last_notice();
    FOR i IN 1..19 LOOP INSERT INTO negotiation_message(room_id,sender_id,body) VALUES(r,worker,'nữa'); END LOOP;
    PERFORM pg_temp.expect('F15-15','20 tin nhắn chỉ có 1 thông báo, luôn ở đầu',pg_temp.last_notice()>first
        AND (SELECT count(*)=1 FROM notification WHERE member_id=boss AND id>n),pg_temp.notices(boss,n));
    PERFORM pg_temp.expect('F15-11','Thông báo chat giữ mã phòng',(SELECT ref_id=r FROM notification WHERE member_id=boss AND id>n));
    PERFORM read_inbox(boss,pg_temp.last_notice());
    INSERT INTO negotiation_message(room_id,sender_id,body) VALUES(r,worker,'sau khi đọc');
    PERFORM pg_temp.expect('F15-15','Đọc rồi thì tin sau là thông báo mới',
        (SELECT count(*)=2 AND count(read_at)=1 FROM notification WHERE member_id=boss AND id>n));
END $$;

-- Cùng quy tắc loại người trong cuộc trên bảng cảnh báo và hai danh sách tương thích.
DO $$
DECLARE
    a uuid:=pg_temp.person('scope-a@f15.test');
    b uuid:=pg_temp.person('scope-b@f15.test');
    adm uuid:=pg_temp.person('scope-admin@f15.test');
BEGIN
    PERFORM pg_temp.person('scope-a+lop@f15.test');
    PERFORM pg_temp.person('scope-a+nhom@f15.test');
    PERFORM pg_temp.paid(a,b,10);
    PERFORM pg_temp.paid(b,a,10);
    UPDATE account SET role='ADMIN' WHERE id IN (a,adm);
    PERFORM scan_risks();
    PERFORM pg_temp.expect('F15-17','Quản trị độc lập thấy cả nhóm và cặp',
        EXISTS(SELECT FROM clone_hints(adm) WHERE a=ANY(members) AND cardinality(members)=3)
        AND EXISTS(SELECT FROM risk_pairs(adm) WHERE a IN (member_a,member_b)));
    PERFORM pg_temp.expect('F15-17','Bảng cảnh báo ẩn nhóm và cặp của người xem',
        pg_temp.alert(a,a,'PAIR') IS NULL AND pg_temp.alert(a,a,'CLONE') IS NULL);
    PERFORM pg_temp.expect('F15-17','Danh sách hộp thư ẩn cả nhóm của người xem',
        NOT EXISTS(SELECT FROM clone_hints(a) WHERE mailbox='scope-a@f15.test'));
    PERFORM pg_temp.expect('F15-17','Danh sách thuê qua lại ẩn cặp của người xem',
        NOT EXISTS(SELECT FROM risk_pairs(a) WHERE a IN (member_a,member_b))
        AND NOT EXISTS(SELECT FROM suspects(a) WHERE a IN (member_a,member_b)));
    PERFORM pg_temp.expect('F15-17','Không tự xử lý cảnh báo liên quan đến mình',
        NOT review_alert(a,pg_temp.alert_id(a,'PAIR'),'ACKNOWLEDGED',NULL)
        AND NOT review_alert(a,pg_temp.alert_id(a,'CLONE'),'ACKNOWLEDGED',NULL));
END $$;

-- F15-12: nhóm của tin do F07 và F08 ghi.
INSERT INTO result SELECT 'F15-12','Nhóm của tin "'||left(msg,28)||'…"',tb.notice_group(msg)<>'GENERAL',tb.notice_group(msg)
    FROM unnest(ARRAY['Đối tác đã đánh giá bạn ở việc "Ôn Java". Bạn xem được khi cả hai đã gửi.',
        'Đơn 1a2b3c4d cần bổ sung thông tin.','Đã phân xử tranh chấp 1a2b3c4d.']) msg;

\pset footer off
SELECT CASE WHEN ok THEN 'ĐẠT' ELSE 'LỖI' END "KQ",id "Mã",name "Hành vi đúng",detail "Thực tế" FROM result ORDER BY id;
DO $$ DECLARE bad bigint; BEGIN
    SELECT count(*) INTO bad FROM result WHERE NOT ok;
    IF bad>0 THEN RAISE EXCEPTION 'F15: % kiểm tra chưa đạt',bad; END IF;
END $$;
ROLLBACK;
\echo PASS F15 rules: contract notices, reminders, one chat row, funnel, ring, repeat, alert review
