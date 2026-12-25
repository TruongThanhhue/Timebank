\set ON_ERROR_STOP 1
BEGIN;
\ir old-limit.sql
INSERT INTO tb.member VALUES('00000000-0000-0000-0000-00000000000a'),('00000000-0000-0000-0000-00000000000b');
INSERT INTO tb.member_profile(member_id,display_name) VALUES('00000000-0000-0000-0000-00000000000a','Chủ'),('00000000-0000-0000-0000-00000000000b','Thợ');
INSERT INTO tb.member VALUES('00000000-0000-0000-0000-00000000000d');
INSERT INTO tb.member_profile(member_id,display_name) VALUES('00000000-0000-0000-0000-00000000000d','Chủ 2');
INSERT INTO tb.job(id,employer_id,title,description,skill_code,work_mode,required_level,price)
 SELECT '00000000-0000-0000-0000-0000000000f1','00000000-0000-0000-0000-00000000000a','Việc','Mô tả',code,'ONLINE',0,50 FROM tb.skill LIMIT 1;
SELECT tb.apply_for_job('00000000-0000-0000-0000-00000000000b','00000000-0000-0000-0000-0000000000f1');
INSERT INTO tb.job(id,employer_id,title,description,skill_code,work_mode,required_level,price)
 SELECT '00000000-0000-0000-0000-0000000000f2','00000000-0000-0000-0000-00000000000d','Việc','Mô tả',code,'ONLINE',0,50 FROM tb.skill LIMIT 1;
SELECT tb.apply_for_job('00000000-0000-0000-0000-00000000000b','00000000-0000-0000-0000-0000000000f2');
SET LOCAL ROLE tb_backend;
DO $$
DECLARE a uuid:='00000000-0000-0000-0000-00000000000a'; b uuid:='00000000-0000-0000-0000-00000000000b'; c uuid;
BEGIN
 ASSERT (SELECT balance=0 AND credit_limit=100 FROM tb.wallet WHERE member_id=a),'vi moi';
 c:=tb.hold(gen_random_uuid(),'00000000-0000-0000-0000-00000000000d','00000000-0000-0000-0000-0000000000f2',b,NULL);
 PERFORM tb.progress(gen_random_uuid(),b,c,'START',NULL::uuid);
 PERFORM tb.submit_file(gen_random_uuid(),b,c,'xong');
 PERFORM tb.finish(gen_random_uuid(),'00000000-0000-0000-0000-00000000000d',c,'ACCEPT');
 c:=tb.hold(gen_random_uuid(),a,'00000000-0000-0000-0000-0000000000f1',b,NULL);
 PERFORM tb.progress(gen_random_uuid(),b,c,'START',NULL::uuid);
 PERFORM tb.finish('00000000-0000-0000-0000-00000000aaaa',b,c,'CANCEL');
 PERFORM tb.finish('00000000-0000-0000-0000-00000000aaaa',b,c,'CANCEL');
 ASSERT (SELECT array_agg(delta ORDER BY posting_id)=ARRAY[-50,50,5]::bigint[] FROM tb.member_ledger(a)),'huy va phat';
 ASSERT (SELECT sum(delta)=(SELECT balance FROM tb.wallet WHERE member_id=a) FROM tb.member_ledger(a)),'khop so';
  BEGIN PERFORM tb.finish(gen_random_uuid(),a,c,'ACCEPT'); RAISE 'SHOULD_FAIL';
 EXCEPTION WHEN others THEN ASSERT SQLERRM<>'SHOULD_FAIL','quyet toan lan hai'; END;
 ASSERT (SELECT count(*)=3 FROM tb.member_ledger(a)),'gui lai hoac lenh loi khong ghi them';
 ASSERT (SELECT bool_and(posted_at IS NOT NULL) FROM tb.member_ledger(a)),'gio ghi so';
END $$;
RESET ROLE;
DO $$ BEGIN
 ASSERT NOT EXISTS (SELECT FROM tb.wallet_audit WHERE balance<>journal_balance),'doi soat vi';
 ASSERT NOT EXISTS (SELECT FROM tb.posting GROUP BY request_id HAVING sum(delta)<>0),'doi soat lenh';
END $$;
ROLLBACK;
