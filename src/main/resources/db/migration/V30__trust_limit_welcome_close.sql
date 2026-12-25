-- Ba luật chống bỏ tài khoản rồi lập tài khoản mới (nhóm chốt ngày 24/12/2026).

-- LUẬT 1. Muốn nợ khi thuê: xong 3 việc cho 3 người thuê khác nhau.
-- Nợ không quá số coin đã kiếm từ việc làm và không quá 100. Tiền phạt vẫn dùng wallet.credit_limit.
CREATE FUNCTION tb.hiring_limit(p_member uuid) RETURNS integer
LANGUAGE sql STABLE SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
    SELECT CASE WHEN count(DISTINCT c.employer_id)>=3
                THEN least(100,(SELECT earned FROM member_summary(p_member)))::integer ELSE 0 END
    FROM contract c JOIN escrow e ON e.contract_id=c.id
    WHERE c.worker_id=p_member AND e.state='RELEASED'
$$;

-- LUẬT 2. Coin chào mừng: 50 coin sau khi xác minh email, mỗi hộp thư một lần.
ALTER TABLE tb.account ADD COLUMN email_verified_at timestamptz, ADD COLUMN closed_at timestamptz,
    ADD CONSTRAINT closed_is_inactive CHECK (closed_at IS NULL OR NOT active);
CREATE TABLE tb.welcome (mailbox text PRIMARY KEY, member_id uuid NOT NULL REFERENCES tb.member);
ALTER TABLE tb.command DROP CONSTRAINT command_action_check, DROP CONSTRAINT command_contract_check,
    ADD CONSTRAINT command_action_check CHECK (action IN ('HOLD','START','SUBMIT','DISPUTE','ACCEPT','AUTO_RELEASE','REFUND','CANCEL','RESOLVE','REDEEM','TOPUP','REVERSE','WELCOME')),
    ADD CONSTRAINT command_contract_check CHECK ((action IN ('REDEEM','TOPUP','REVERSE','WELCOME')) = (contract_id IS NULL));
ALTER TABLE tb.transfer DROP CONSTRAINT transfer_reason_check,
    ADD CONSTRAINT transfer_reason_check CHECK (reason IN ('HOLD','PAYOUT','FEE','REFUND','PENALTY','REDEEM','TOPUP','REVERSAL','WELCOME'));

-- Bỏ phần +tag. Gmail còn bỏ qua dấu chấm. Nơi khác giữ dấu chấm để không gộp nhầm hai người.
CREATE FUNCTION tb.mailbox(p_email text) RETURNS text
LANGUAGE sql IMMUTABLE SET search_path = pg_catalog,pg_temp AS $$
    SELECT CASE WHEN host IN ('gmail.com','googlemail.com') THEN replace(name,'.','')||'@gmail.com' ELSE name||'@'||host END
    FROM (SELECT split_part(split_part(lower(p_email),'@',1),'+',1) AS name,split_part(lower(p_email),'@',2) AS host) e
$$;

-- Gọi khi chủ tài khoản vừa chứng minh mình đọc được email: đánh dấu, mở lại tài khoản đã hủy, tặng coin.
CREATE FUNCTION tb.confirm_email(p_member uuid) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE v_key uuid := gen_random_uuid(); v_email text;
BEGIN
    UPDATE account SET email_verified_at=coalesce(email_verified_at,clock_timestamp()),
        active=active OR closed_at IS NOT NULL,closed_at=NULL WHERE id=p_member RETURNING email INTO v_email;
    IF NOT FOUND THEN RAISE EXCEPTION 'FORBIDDEN'; END IF;
    INSERT INTO welcome VALUES(mailbox(v_email),p_member) ON CONFLICT DO NOTHING;
    IF NOT FOUND THEN RETURN; END IF; -- hộp thư này đã nhận quà
    INSERT INTO command(request_id,action,actor_id,arguments) VALUES(v_key,'WELCOME',p_member,'{}');
    INSERT INTO transfer(request_id,reason,debit_id,credit_id,amount)
        SELECT v_key,'WELCOME',m.id,w.id,50 FROM wallet m,wallet w WHERE m.kind='MINT' AND w.member_id=p_member;
END $$;

-- LUẬT 3. Hủy chỉ là đánh dấu. Còn nợ hoặc còn ký quỹ thì không được hủy.
CREATE FUNCTION tb.close_account(p_member uuid) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    UPDATE account SET active=false,closed_at=clock_timestamp() WHERE id=p_member AND active;
    IF NOT FOUND THEN RAISE EXCEPTION 'FORBIDDEN'; END IF;
    IF (SELECT balance FROM wallet WHERE member_id=p_member)<0 THEN RAISE EXCEPTION 'DEBT_OPEN'; END IF;
    IF EXISTS (SELECT FROM contract c JOIN escrow e ON e.contract_id=c.id
               WHERE p_member IN (c.employer_id,c.worker_id) AND e.closed_at IS NULL)
        THEN RAISE EXCEPTION 'ESCROW_OPEN'; END IF;
    UPDATE job SET open=false WHERE employer_id=p_member AND open;
END $$;

-- Ký quỹ: dùng hạn mức của luật 1. Khóa hai tài khoản trước để không ai vừa hủy vừa được thuê.
DO $$ DECLARE old text; new text; BEGIN
    old := pg_get_functiondef('tb.hold(uuid,uuid,uuid,uuid)'::regprocedure);
    new := replace(old,'< -payer.credit_limit','< -hiring_limit(p_employer)');
    IF new=old THEN RAISE EXCEPTION 'HOLD_PATCH_FAILED'; END IF;
    old := new;
    new := replace(old,'    SELECT * INTO j FROM job',
$sql$    PERFORM FROM account WHERE id IN (p_employer,p_worker) ORDER BY id FOR SHARE;
    IF EXISTS (SELECT FROM account WHERE id IN (p_employer,p_worker) AND NOT active)
        THEN RAISE EXCEPTION 'MEMBER_INACTIVE'; END IF;
    SELECT * INTO j FROM job$sql$);
    IF new=old THEN RAISE EXCEPTION 'HOLD_PATCH_FAILED'; END IF;
    EXECUTE new;
END $$;
REVOKE ALL ON FUNCTION tb.hiring_limit(uuid),tb.mailbox(text),tb.confirm_email(uuid),tb.close_account(uuid) FROM PUBLIC;
