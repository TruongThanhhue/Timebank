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
 PERFORM tb.offer_price(j,b,b,70);
 PERFORM tb.accept_offer(j,b,a,70);
 c:=tb.hold(gen_random_uuid(),a,j,b);
 ASSERT (SELECT balance FROM tb.wallet WHERE member_id=a)=-70,'giữ đúng giá đã chốt';
 BEGIN PERFORM tb.accept_offer(j,b,a,70); RAISE 'SHOULD_FAIL';
 EXCEPTION WHEN others THEN ASSERT SQLERRM='ACCEPT_NOT_ALLOWED',SQLERRM; END;
END $$;
ROLLBACK;
