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
 PERFORM tb.progress(gen_random_uuid(),a,c,'DISPUTE',gen_random_uuid());
 PERFORM tb.report_contract(c,a,'Lý do tranh chấp thử nghiệm');
 PERFORM tb.admin_resolve(gen_random_uuid(),'00000000-0000-0000-0000-00000000000c',c,20,'Chia lại theo bằng chứng');
END $$;
SELECT balance FROM tb.wallet WHERE member_id IN ('00000000-0000-0000-0000-00000000000a','00000000-0000-0000-0000-00000000000b') ORDER BY balance;
ROLLBACK;
