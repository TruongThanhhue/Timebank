\set ON_ERROR_STOP 1
-- V43 (F05): đổi quà bằng TimeCoin kiếm được, phiếu quà, hủy phiếu. Kết thúc bằng ROLLBACK.
BEGIN;
\ir old-limit.sql
SET LOCAL search_path = pg_catalog,tb,pg_temp;
CREATE FUNCTION pg_temp.person(p_coins boolean) RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE m uuid:=gen_random_uuid(); BEGIN
    INSERT INTO member VALUES(m); INSERT INTO member_profile(member_id,display_name) VALUES(m,'Người thử');
    INSERT INTO account(id,email,password_hash) VALUES(m,m||'@v43.test','x');
    IF p_coins THEN PERFORM confirm_email(m); END IF; -- 50 TimeCoin chào mừng
    RETURN m; END $$;
-- p_worker làm xong một việc giá 50, nhận 48.
CREATE FUNCTION pg_temp.earn(p_worker uuid) RETURNS void LANGUAGE plpgsql AS $$
DECLARE boss uuid:=pg_temp.person(true); j uuid; c uuid; BEGIN
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price)
        VALUES(boss,'Việc V43','M','java','ONLINE',0,50) RETURNING id INTO j;
    PERFORM apply_for_job(p_worker,j);
    c := hold(gen_random_uuid(),boss,j,p_worker);
    PERFORM progress(gen_random_uuid(),p_worker,c,'START');
    PERFORM submit_file(gen_random_uuid(),p_worker,c,'xong');
    PERFORM finish(gen_random_uuid(),boss,c,'ACCEPT'); END $$;
CREATE FUNCTION pg_temp.gift(p_cost bigint,p_stock integer,p_per integer,p_expires timestamptz DEFAULT NULL) RETURNS uuid LANGUAGE sql AS
    'INSERT INTO tb.reward(name,cost,stock,per_member,expires_at) VALUES(''Quà V43'',p_cost,p_stock,p_per,p_expires) RETURNING id';
-- Mã lỗi của câu lệnh, NULL nếu chạy được.
CREATE FUNCTION pg_temp.error(p_sql text) RETURNS text LANGUAGE plpgsql AS $$
BEGIN EXECUTE p_sql; RETURN NULL; EXCEPTION WHEN raise_exception THEN RETURN SQLERRM; END $$;
CREATE FUNCTION pg_temp.redeem(p_member uuid,p_gift uuid,p_key uuid DEFAULT gen_random_uuid()) RETURNS text LANGUAGE sql AS
    'SELECT pg_temp.error(format(''SELECT tb.redeem(%L,%L,%L)'',p_key,p_member,p_gift))';
CREATE FUNCTION pg_temp.undo(p_admin uuid,p_voucher uuid,p_key uuid DEFAULT gen_random_uuid()) RETURNS text LANGUAGE sql AS
    'SELECT pg_temp.error(format(''SELECT tb.reverse_command(%L,%L,%L,%L)'',p_key,p_admin,p_voucher,''Quà bị lỗi, xin lỗi bạn''))';
DO $$
DECLARE w uuid:=pg_temp.person(true); n uuid:=pg_temp.person(true); ad uuid:=pg_temp.person(false);
        g uuid; h uuid; k uuid:=gen_random_uuid(); v uuid; x uuid:=gen_random_uuid();
BEGIN
    UPDATE account SET role='ADMIN' WHERE id=ad;
    -- 1. TimeCoin chào mừng không đổi quà được, TimeCoin kiếm được thì đổi được.
    g := pg_temp.gift(20,5,2);
    ASSERT gift_coins(n)=0 AND pg_temp.redeem(n,g)='NOT_ENOUGH_COINS','chào mừng không tính';
    PERFORM pg_temp.earn(w);
    ASSERT gift_coins(w)=48 AND (SELECT balance FROM wallet WHERE member_id=w)=98,'chỉ tính phần kiếm được';

    -- 2. Một lần đổi: trừ tiền, bớt kho, có phiếu. Gửi lại cùng khóa không trừ hai lần.
    ASSERT pg_temp.redeem(w,g,k) IS NULL AND pg_temp.redeem(w,g,k) IS NULL,'gửi lại cùng khóa';
    ASSERT (SELECT balance FROM wallet WHERE member_id=w)=78 AND gift_coins(w)=28,'trừ một lần';
    ASSERT (SELECT stock FROM reward WHERE id=g)=4,'bớt kho một lần';
    ASSERT (SELECT status='ISSUED' AND cost=20 AND code ~ '^[0-9A-F]{10}$' FROM redemption WHERE id=k),'phiếu';
    ASSERT pg_temp.redeem(n,g,k)='IDEMPOTENCY_CONFLICT','khóa của người khác';
    h := pg_temp.gift(1,5,1);
    ASSERT pg_temp.redeem(w,h,k)='IDEMPOTENCY_CONFLICT','khóa của món khác';

    -- 3. Các lý do từ chối. Bị từ chối thì ví và kho giữ nguyên.
    ASSERT pg_temp.redeem(w,g) IS NULL AND pg_temp.redeem(w,g)='REWARD_LIMIT','mỗi người hai lần';
    ASSERT gift_coins(w)=8 AND pg_temp.redeem(w,pg_temp.gift(9,1,1))='NOT_ENOUGH_COINS','thiếu 1';
    ASSERT pg_temp.redeem(w,pg_temp.gift(1,0,1))='OUT_OF_STOCK','hết quà';
    ASSERT pg_temp.redeem(w,pg_temp.gift(1,1,1,now()-interval '1 s'))='REWARD_EXPIRED','hết hạn';
    ASSERT pg_temp.redeem(w,gen_random_uuid())='REWARD_NOT_FOUND','không có quà';
    UPDATE reward SET active=false WHERE id=h;
    ASSERT pg_temp.redeem(w,h)='REWARD_NOT_FOUND','quà đang ẩn';
    ASSERT (SELECT balance FROM wallet WHERE member_id=w)=58 AND gift_coins(w)=8,'từ chối thì không trừ';

    -- 4. Hủy phiếu: hoàn đúng số đã trừ, trả kho, báo cho thành viên. Gửi lại cùng khóa không hoàn hai lần.
    ASSERT pg_temp.undo(ad,k,x) IS NULL AND pg_temp.undo(ad,k,x) IS NULL,'gửi lại lệnh hủy';
    ASSERT pg_temp.undo(ad,k)='ALREADY_REVERSED','không hủy lần hai';
    ASSERT (SELECT balance FROM wallet WHERE member_id=w)=78 AND gift_coins(w)=28,'hoàn đúng một lần';
    ASSERT (SELECT status='CANCELLED' AND handled_by=ad FROM redemption WHERE id=k),'phiếu đã hủy';
    ASSERT (SELECT stock FROM reward WHERE id=g)=4,'trả kho';
    ASSERT (SELECT count(*)=1 FROM notification WHERE member_id=w AND body LIKE 'Phiếu quà%hoàn 20 TimeCoin%xin lỗi bạn'),'báo một lần';
    ASSERT pg_temp.redeem(w,g) IS NULL,'phiếu đã hủy không tính vào số lần đổi';

    -- 5. Đã trao quà thì không hủy được. Người thường và chủ phiếu cũng không hủy được.
    SELECT id INTO v FROM redemption WHERE member_id=w AND status='ISSUED' LIMIT 1;
    ASSERT pg_temp.undo(n,v)='FORBIDDEN','không phải quản trị viên';
    UPDATE redemption SET status='USED',handled_by=ad WHERE id=v;
    ASSERT pg_temp.undo(ad,v)='VOUCHER_USED','đã trao quà';
    ASSERT (SELECT status FROM redemption WHERE id=v)='USED' AND NOT EXISTS (SELECT FROM reversal WHERE original_id=v),'hoàn tác cả lệnh đảo';
    PERFORM pg_temp.earn(ad); k := gen_random_uuid(); PERFORM redeem(k,ad,g);
    ASSERT pg_temp.undo(ad,k)='FORBIDDEN','không tự hủy phiếu của mình';
    x := gen_random_uuid(); -- lượt đổi cũ hơn 7 ngày
    INSERT INTO command(request_id,action,actor_id,arguments,created_at)
        VALUES(x,'REDEEM',w,jsonb_build_object('reward',g),now()-interval '7 days 1 second');
    ASSERT pg_temp.undo(ad,x)='NOT_REVERSIBLE','quá 7 ngày';

    -- 6. Quyền của ứng dụng: không sửa được giá, không tự tạo phiếu.
    ASSERT NOT has_column_privilege('tb_backend','tb.reward','cost','UPDATE') AND NOT has_table_privilege('tb_backend','tb.reward','DELETE'),'giá quà';
    ASSERT NOT has_any_column_privilege('tb_backend','tb.redemption','INSERT') AND NOT has_column_privilege('tb_backend','tb.redemption','cost','UPDATE'),'phiếu quà';

    ASSERT NOT EXISTS (SELECT FROM wallet_audit WHERE balance<>journal_balance),'ví khớp sổ cái';
    ASSERT (SELECT sum(balance)=0 FROM wallet),'tổng bằng 0';
    RAISE NOTICE 'PASS V43';
END $$;
ROLLBACK;
