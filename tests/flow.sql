\set ON_ERROR_STOP 1
BEGIN;
INSERT INTO tb.member VALUES('00000000-0000-0000-0000-00000000000a'),('00000000-0000-0000-0000-00000000000b');
INSERT INTO tb.member_profile(member_id,display_name) VALUES('00000000-0000-0000-0000-00000000000a','Chủ'),('00000000-0000-0000-0000-00000000000b','Thợ');
INSERT INTO tb.job(id,employer_id,title,description,skill_code,work_mode,required_level,price)
 SELECT '00000000-0000-0000-0000-0000000000f1','00000000-0000-0000-0000-00000000000a','Việc','Mô tả',code,'ONLINE',0,50 FROM tb.skill LIMIT 1;
SELECT tb.apply_for_job('00000000-0000-0000-0000-00000000000b','00000000-0000-0000-0000-0000000000f1');
INSERT INTO tb.member VALUES('00000000-0000-0000-0000-00000000000c');
INSERT INTO tb.account(id,email,password_hash) VALUES('00000000-0000-0000-0000-00000000000c','ad@example.test','x');
UPDATE tb.account SET role='ADMIN' WHERE id='00000000-0000-0000-0000-00000000000c';
INSERT INTO tb.reward(id,name,cost,stock) VALUES('00000000-0000-0000-0000-0000000000e1','Quà',10,1);
SET LOCAL ROLE tb_backend;
DO $$
DECLARE a uuid:='00000000-0000-0000-0000-00000000000a'; b uuid:='00000000-0000-0000-0000-00000000000b';
 j uuid:='00000000-0000-0000-0000-0000000000f1'; c uuid;
BEGIN
 INSERT INTO tb.message(job_id,worker_id,sender_id,body) VALUES(j,b,b,'chào');
 c:=tb.hold(gen_random_uuid(),a,j,b);
 PERFORM tb.progress(gen_random_uuid(),b,c,'START',NULL::uuid);
 PERFORM tb.progress(gen_random_uuid(),b,c,'SUBMIT',gen_random_uuid());
 PERFORM tb.finish(gen_random_uuid(),a,c,'ACCEPT');
 PERFORM tb.rate(c,a,5);
 PERFORM tb.report_contract(c,a,'Lý do thử nghiệm báo cáo');
 ASSERT (SELECT balance FROM tb.wallet WHERE member_id=a)=-50,'số dư chủ';
 ASSERT (SELECT balance FROM tb.wallet WHERE member_id=b)>0,'số dư thợ';
 ASSERT (SELECT count(*) FROM tb.notification WHERE member_id=a AND body='Bạn có tin nhắn mới')=1,'thông báo';
 PERFORM tb.top_up(c,'00000000-0000-0000-0000-00000000000c',b,100);
 PERFORM tb.top_up(c,'00000000-0000-0000-0000-00000000000c',b,100);
 ASSERT (SELECT balance FROM tb.wallet WHERE member_id=b)=148,'nạp xu một lần';
 -- F05: thợ đổi quà; gửi lại cùng khóa không trừ hai lần
 c:=gen_random_uuid();
 PERFORM tb.redeem(c,b,'00000000-0000-0000-0000-0000000000e1');
 PERFORM tb.redeem(c,b,'00000000-0000-0000-0000-0000000000e1');
 ASSERT (SELECT balance FROM tb.wallet WHERE member_id=b)=138,'đổi quà';
 -- Đảo nạp xu: một lần, có liên kết; không đảo lần hai, không đảo quyết toán hợp đồng.
 c:=gen_random_uuid();
 PERFORM tb.top_up(c,'00000000-0000-0000-0000-00000000000c',b,30);
 PERFORM tb.reverse_command(gen_random_uuid(),'00000000-0000-0000-0000-00000000000c',c,'Nạp nhầm số tiền');
 ASSERT (SELECT balance FROM tb.wallet WHERE member_id=b)=138,'dao nap xu';
 BEGIN PERFORM tb.reverse_command(gen_random_uuid(),'00000000-0000-0000-0000-00000000000c',c,'Nạp nhầm số tiền'); RAISE 'SHOULD_FAIL';
 EXCEPTION WHEN others THEN ASSERT SQLERRM='ALREADY_REVERSED',SQLERRM; END;
 ASSERT (SELECT earned=48 AND held=0 FROM tb.member_summary(b)),'tong hop';
END $$;
SELECT w.member_id IS NOT NULL AS thanh_vien,w.balance FROM tb.wallet w WHERE member_id IS NOT NULL ORDER BY balance;
SELECT stars FROM tb.rating;
ROLLBACK;
