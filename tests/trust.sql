\set ON_ERROR_STOP 1
-- V30: nợ phải kiếm được, quà một lần mỗi hộp thư, hủy tài khoản khi hết nợ. Kết thúc bằng ROLLBACK.
BEGIN;
SET LOCAL search_path = pg_catalog,tb,pg_temp;
CREATE FUNCTION pg_temp.person(p_email text) RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE m uuid := gen_random_uuid(); BEGIN
    INSERT INTO tb.member VALUES(m); INSERT INTO tb.account(id,email,password_hash) VALUES(m,p_email,'x');
    INSERT INTO tb.member_profile(member_id,display_name) VALUES(m,p_email); RETURN m; END $$;
CREATE FUNCTION pg_temp.hire(p_boss uuid,p_worker uuid,p_price int) RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE j uuid; BEGIN
    INSERT INTO tb.job(employer_id,title,description,skill_code,work_mode,required_level,price)
        SELECT p_boss,'V','M',code,'ONLINE',0,p_price FROM tb.skill LIMIT 1 RETURNING id INTO j;
    PERFORM tb.apply_for_job(p_worker,j); RETURN tb.hold(gen_random_uuid(),p_boss,j,p_worker); END $$;
CREATE FUNCTION pg_temp.done(p_boss uuid,p_worker uuid,p_price int) RETURNS void LANGUAGE plpgsql AS $$
DECLARE c uuid := pg_temp.hire(p_boss,p_worker,p_price); BEGIN
    PERFORM tb.progress(gen_random_uuid(),p_worker,c,'START');
    PERFORM tb.submit_file(gen_random_uuid(),p_worker,c,'xong');
    PERFORM tb.finish(gen_random_uuid(),p_boss,c,'ACCEPT'); END $$;
DO $$
DECLARE a uuid := pg_temp.person('a.b+x@gmail.com'); twin uuid := pg_temp.person('ab@googlemail.com');
        b uuid := pg_temp.person('b@example.test'); c uuid := pg_temp.person('c@example.test');
        d uuid := pg_temp.person('d@example.test'); w uuid := pg_temp.person('w@example.test'); k uuid; m uuid;
BEGIN
    ASSERT mailbox('an.b+1@truong.edu.vn')='an.b@truong.edu.vn','ngoài gmail giữ dấu chấm';
    -- Chưa xác minh thì ví 0 và không thuê được.
    BEGIN PERFORM pg_temp.hire(a,w,1); RAISE 'SHOULD_FAIL'; EXCEPTION WHEN raise_exception THEN ASSERT SQLERRM='CREDIT_LIMIT',SQLERRM; END;
    FOREACH m IN ARRAY ARRAY[a,a,twin,b,c,d] LOOP PERFORM confirm_email(m); END LOOP;
    ASSERT (SELECT balance FROM wallet WHERE member_id=a)=50,'tặng đúng một lần';
    ASSERT (SELECT balance FROM wallet WHERE member_id=twin)=0,'cùng hộp thư không được tặng nữa';

    -- Ba việc của cùng một người chưa đủ, cần ba người khác nhau.
    PERFORM pg_temp.done(a,w,1); PERFORM pg_temp.done(a,w,1); PERFORM pg_temp.done(b,w,1);
    ASSERT hiring_limit(w)=0,'mới có hai người thuê';
    PERFORM pg_temp.done(c,w,1);
    ASSERT hiring_limit(w)=4,'nợ không quá số đã kiếm';
    BEGIN PERFORM pg_temp.hire(w,d,9); RAISE 'SHOULD_FAIL'; EXCEPTION WHEN raise_exception THEN ASSERT SQLERRM='CREDIT_LIMIT',SQLERRM; END;
    PERFORM confirm_email(w); -- quà không làm tăng hạn mức nợ
    ASSERT hiring_limit(w)=4,'quà không tính là đã kiếm';

    -- Còn ký quỹ thì cả hai bên không hủy được.
    k := pg_temp.hire(w,d,58);
    ASSERT (SELECT balance FROM wallet WHERE member_id=w)=-4,'nợ đúng hạn mức';
    BEGIN PERFORM close_account(d); RAISE 'SHOULD_FAIL'; EXCEPTION WHEN raise_exception THEN ASSERT SQLERRM='ESCROW_OPEN',SQLERRM; END;
    BEGIN PERFORM close_account(w); RAISE 'SHOULD_FAIL'; EXCEPTION WHEN raise_exception THEN ASSERT SQLERRM='DEBT_OPEN',SQLERRM; END;
    PERFORM finish(gen_random_uuid(),d,k,'REFUND');

    -- Hủy rồi mở lại: ví giữ nguyên, không thêm quà. Người đã hủy không được thuê.
    PERFORM close_account(w);
    ASSERT (SELECT NOT active AND closed_at IS NOT NULL FROM account WHERE id=w),'đã hủy';
    BEGIN PERFORM pg_temp.hire(d,w,1); RAISE 'SHOULD_FAIL'; EXCEPTION WHEN raise_exception THEN ASSERT SQLERRM='MEMBER_INACTIVE',SQLERRM; END;
    PERFORM confirm_email(w);
    ASSERT (SELECT active AND closed_at IS NULL FROM account WHERE id=w),'đã mở lại';
    ASSERT (SELECT balance FROM wallet WHERE member_id=w)=54,'ví giữ nguyên';
    -- Tài khoản bị quản trị vô hiệu hóa thì email không mở lại được.
    UPDATE account SET active=false WHERE id=b; PERFORM confirm_email(b);
    ASSERT NOT (SELECT active FROM account WHERE id=b),'vẫn bị khóa';
    ASSERT NOT EXISTS (SELECT FROM wallet_audit WHERE balance<>journal_balance),'đối soát ví';
    ASSERT (SELECT sum(balance) FROM wallet)=0,'tổng bằng 0';
END $$;
ROLLBACK;
