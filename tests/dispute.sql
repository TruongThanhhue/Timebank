\set ON_ERROR_STOP 1
BEGIN;
\ir old-limit.sql
INSERT INTO tb.member VALUES('00000000-0000-0000-0000-00000000000a'),('00000000-0000-0000-0000-00000000000b');
INSERT INTO tb.member_profile(member_id,display_name) VALUES('00000000-0000-0000-0000-00000000000a','Chủ'),('00000000-0000-0000-0000-00000000000b','Thợ');
INSERT INTO tb.job(id,employer_id,title,description,skill_code,work_mode,required_level,price)
 SELECT '00000000-0000-0000-0000-0000000000f1','00000000-0000-0000-0000-00000000000a','Việc','Mô tả',code,'ONLINE',0,50 FROM tb.skill LIMIT 1;
SELECT tb.apply_for_job('00000000-0000-0000-0000-00000000000b','00000000-0000-0000-0000-0000000000f1');
INSERT INTO tb.member VALUES('00000000-0000-0000-0000-00000000000c');
INSERT INTO tb.account(id,email,password_hash) VALUES('00000000-0000-0000-0000-00000000000c','ad@example.test','x');
UPDATE tb.account SET role='ADMIN' WHERE id='00000000-0000-0000-0000-00000000000c';
INSERT INTO tb.reward(id,name,cost,stock) VALUES('00000000-0000-0000-0000-0000000000e1','Quà',10,1);
INSERT INTO tb.booking(id,requester_id,recipient_id,title,skill_code,work_mode,starts_at,ends_at,status,created_at,updated_at)
 SELECT '00000000-0000-0000-0000-000000000080','00000000-0000-0000-0000-00000000000a',
 '00000000-0000-0000-0000-00000000000b','F08',code,'ONLINE',date_trunc('day',now())+interval '1 day',
 date_trunc('day',now())+interval '25 hours','PENDING',now(),now() FROM tb.skill LIMIT 1;
SET LOCAL ROLE tb_backend;
SAVEPOINT before_ruling;
DO $$
DECLARE a uuid:='00000000-0000-0000-0000-00000000000a'; b uuid:='00000000-0000-0000-0000-00000000000b';
 j uuid:='00000000-0000-0000-0000-0000000000f1'; c uuid;
BEGIN
 c:=tb.hold(gen_random_uuid(),a,j,b,NULL);
 PERFORM tb.progress(gen_random_uuid(),b,c,'START',NULL::uuid);
 PERFORM tb.submit_file(gen_random_uuid(),b,c,'xong');
 PERFORM tb.progress(gen_random_uuid(),a,c,'DISPUTE',gen_random_uuid());
 PERFORM tb.report_contract(c,a,'Lý do tranh chấp thử nghiệm');
 PERFORM tb.admin_resolve(gen_random_uuid(),'00000000-0000-0000-0000-00000000000c',c,20,'Chia lại theo bằng chứng');
END $$;
ROLLBACK TO before_ruling;
-- F08. Chỉ phán quyết tranh chấp mới được giải ngân.
DO $$
DECLARE a uuid:='00000000-0000-0000-0000-00000000000a'; b uuid:='00000000-0000-0000-0000-00000000000b';
 j uuid:='00000000-0000-0000-0000-0000000000f1'; c uuid; ticket uuid; claim_id uuid;
 admin_id uuid:='00000000-0000-0000-0000-00000000000c'; k uuid:=gen_random_uuid();
 booking_id uuid:='00000000-0000-0000-0000-000000000080';
BEGIN
 c:=tb.hold(gen_random_uuid(),a,j,b,NULL);
 PERFORM tb.progress(gen_random_uuid(),b,c,'START',NULL::uuid);
 PERFORM tb.submit_file(gen_random_uuid(),b,c,'xong');
 PERFORM tb.report_contract(c,a,'Lý do tố cáo riêng biệt');
 PERFORM tb.open_dispute(k,a,c,'Tranh chấp giá thỏa thuận');
 PERFORM tb.open_dispute(k,a,c,'Tranh chấp giá thỏa thuận');
 SELECT id INTO STRICT ticket FROM tb.report WHERE contract_id=c AND kind='REPORT';
 SELECT id INTO STRICT claim_id FROM tb.report WHERE contract_id=c AND kind='DISPUTE';
 ASSERT (SELECT count(*)=1 FROM tb.report_event WHERE report_id=claim_id);
 PERFORM tb.change_report(ticket,admin_id,0,'CLAIM',NULL,NULL);
 PERFORM tb.change_report(ticket,admin_id,1,'RESOLVE','Đã xác nhận vi phạm',NULL);
 ASSERT NOT EXISTS (SELECT FROM tb.ruling WHERE contract_id=c);
 BEGIN
   PERFORM tb.change_report(claim_id,a,0,'WITHDRAW',NULL,NULL);
   RAISE 'Rút tranh chấp đang đóng băng';
 EXCEPTION WHEN SQLSTATE 'F0805' THEN NULL; END;
 PERFORM tb.change_report(claim_id,admin_id,0,'CLAIM',NULL,NULL);
 BEGIN
   PERFORM tb.change_report(claim_id,admin_id,1,'RESOLVE','Vượt quá số ký quỹ',51);
   RAISE 'Cho phép trả quá mức';
 EXCEPTION WHEN SQLSTATE 'F0807' THEN NULL; END;
 PERFORM tb.change_report(claim_id,admin_id,1,'RESOLVE','Chia lại theo bằng chứng',20);
 ASSERT (SELECT status='RESOLVED' AND revision=2 FROM tb.report WHERE id=claim_id);
 ASSERT (SELECT award=20 FROM tb.ruling WHERE contract_id=c);
 ASSERT (SELECT count(*)=3 FROM tb.report_event WHERE report_id=claim_id);
 BEGIN
   PERFORM tb.change_report(claim_id,admin_id,1,'RESOLVE','Chia lại theo bằng chứng',20);
   RAISE 'Phân xử lần hai';
 EXCEPTION WHEN SQLSTATE 'F0805' THEN NULL; END;
 BEGIN
   INSERT INTO tb.report(reporter_id,booking_id,reason) VALUES(admin_id,booking_id,'Không tham gia lịch hẹn');
   RAISE 'Nhận tố cáo từ người ngoài';
 EXCEPTION WHEN SQLSTATE 'F0801' THEN NULL; END;
 INSERT INTO tb.report(reporter_id,booking_id,reason) VALUES(a,booking_id,'Không đến lịch hẹn') RETURNING id INTO ticket;
 ASSERT (SELECT target_id=b FROM tb.report WHERE id=ticket);
 ASSERT NOT has_table_privilege('tb_backend','tb.report_event','UPDATE,DELETE,INSERT');
 ASSERT NOT has_table_privilege('tb_chatbot','tb.report_image','SELECT');
 RAISE NOTICE 'PASS F08 booking, permissions, idempotency and escrow ruling';
END $$;
SELECT balance FROM tb.wallet WHERE member_id IN ('00000000-0000-0000-0000-00000000000a','00000000-0000-0000-0000-00000000000b') ORDER BY balance;
ROLLBACK TO before_ruling;
RESET ROLE;
INSERT INTO tb.member VALUES('00000000-0000-0000-0000-00000000000d');
INSERT INTO tb.account(id,email,password_hash) VALUES('00000000-0000-0000-0000-00000000000d','ad2@example.test','x');
UPDATE tb.account SET role='ADMIN' WHERE id='00000000-0000-0000-0000-00000000000d';
-- F08. Người gửi im lặng, người giữ đơn bỏ đơn hoặc nghỉ thì tiền ký quỹ vẫn phải ra được.
DO $$
DECLARE a uuid:='00000000-0000-0000-0000-00000000000a'; b uuid:='00000000-0000-0000-0000-00000000000b';
 j uuid:='00000000-0000-0000-0000-0000000000f1'; c uuid; claim_id uuid; ticket uuid;
 admin_1 uuid:='00000000-0000-0000-0000-00000000000c'; admin_2 uuid:='00000000-0000-0000-0000-00000000000d';
BEGIN
 c:=tb.hold(gen_random_uuid(),a,j,b,NULL);
 PERFORM tb.progress(gen_random_uuid(),b,c,'START',NULL::uuid);
 PERFORM tb.submit_file(gen_random_uuid(),b,c,'xong');
 PERFORM tb.open_dispute(gen_random_uuid(),a,c,'Tranh chấp giá thỏa thuận');
 SELECT id INTO STRICT claim_id FROM tb.report WHERE contract_id=c;
 PERFORM tb.change_report(claim_id,admin_1,0,'CLAIM',NULL,NULL);
 PERFORM tb.change_report(claim_id,admin_1,1,'REQUEST_INFO','Cho biết bài sai ở đâu',NULL);
 -- Người giữ đơn còn đang làm: ADMIN khác không giành được, kể cả qua API cũ.
 BEGIN
   PERFORM tb.change_report(claim_id,admin_2,2,'CLAIM',NULL,NULL);
   RAISE 'Giành đơn đang có người xử lý';
 EXCEPTION WHEN SQLSTATE 'F0804' THEN NULL; END;
 BEGIN
   PERFORM tb.admin_resolve(gen_random_uuid(),admin_2,c,20,'Phân xử qua API cũ');
   RAISE 'Phân xử đơn của người khác';
 EXCEPTION WHEN OTHERS THEN ASSERT SQLERRM='CASE_BUSY',SQLERRM; END;
 -- Quá 48 giờ không ai động tới: được nhận thay, trạng thái giữ nguyên.
 UPDATE tb.report SET updated_at=now()-interval '49 hours' WHERE id=claim_id;
 PERFORM tb.change_report(claim_id,admin_2,2,'CLAIM',NULL,NULL);
 ASSERT (SELECT status='NEED_MORE_INFO' AND reviewer_id=admin_2 FROM tb.report WHERE id=claim_id);
 -- Người giữ đơn không còn là ADMIN: được nhận thay ngay, và kết luận được dù người gửi không bổ sung.
 UPDATE tb.account SET role='USER' WHERE id=admin_2;
 PERFORM tb.change_report(claim_id,admin_1,3,'CLAIM',NULL,NULL);
 PERFORM tb.change_report(claim_id,admin_1,4,'RESOLVE','Người gửi không bổ sung thông tin',20);
 ASSERT (SELECT award=20 AND admin_id=admin_1 FROM tb.ruling WHERE contract_id=c);
 ASSERT (SELECT count(*)=2 FROM tb.notification WHERE member_id IN (a,b) AND body LIKE 'Đã phân xử%nhận 20 TimeCoin.');
 -- Tố cáo hợp đồng: rút rồi thì gửi lại được, nhưng chỉ một đơn đang mở.
 INSERT INTO tb.report(reporter_id,contract_id,reason) VALUES(b,c,'Người thuê đòi làm thêm') RETURNING id INTO ticket;
 PERFORM tb.change_report(ticket,b,0,'WITHDRAW',NULL,NULL);
 INSERT INTO tb.report(reporter_id,contract_id,reason) VALUES(b,c,'Người thuê đòi làm thêm');
 BEGIN
   INSERT INTO tb.report(reporter_id,contract_id,reason) VALUES(b,c,'Người thuê đòi làm thêm');
   RAISE 'Hai đơn đang mở cho một hợp đồng';
 EXCEPTION WHEN unique_violation THEN NULL; END;
 RAISE NOTICE 'PASS F08 silent reporter, takeover and repeated contract report';
END $$;
ROLLBACK;
