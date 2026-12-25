-- F05: đổi quà đi qua cùng sổ cái (ví thành viên -> ví TREASURY).
ALTER TABLE tb.command ALTER COLUMN contract_id DROP NOT NULL,
    DROP CONSTRAINT command_action_check,
    ADD CONSTRAINT command_action_check CHECK (action IN ('HOLD','START','SUBMIT','DISPUTE','ACCEPT','AUTO_RELEASE','REFUND','CANCEL','RESOLVE','REDEEM')),
    ADD CONSTRAINT command_contract_check CHECK ((action='REDEEM') = (contract_id IS NULL));
ALTER TABLE tb.transfer DROP CONSTRAINT transfer_reason_check,
    ADD CONSTRAINT transfer_reason_check CHECK (reason IN ('HOLD','PAYOUT','FEE','REFUND','PENALTY','REDEEM'));
CREATE TABLE tb.reward (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(), name text NOT NULL,
    cost bigint NOT NULL CHECK (cost > 0), stock integer NOT NULL CHECK (stock >= 0));
CREATE FUNCTION tb.redeem(p_key uuid,p_member uuid,p_reward uuid) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE w wallet; g reward;
BEGIN
    SELECT * INTO w FROM wallet WHERE member_id=p_member FOR UPDATE;
    IF EXISTS (SELECT FROM command WHERE request_id=p_key) THEN
        IF EXISTS (SELECT FROM command WHERE request_id=p_key AND actor_id=p_member AND arguments->>'reward'=p_reward::text) THEN RETURN; END IF;
        RAISE EXCEPTION 'KEY_REUSED';
    END IF;
    SELECT * INTO g FROM reward WHERE id=p_reward FOR UPDATE;
    -- Không cho dùng thấu chi để đổi quà.
    IF g.id IS NULL OR g.stock=0 OR w.id IS NULL OR w.balance<g.cost THEN RAISE EXCEPTION 'REDEEM_REJECTED'; END IF;
    INSERT INTO command(request_id,action,actor_id,arguments) VALUES(p_key,'REDEEM',p_member,jsonb_build_object('reward',p_reward));
    INSERT INTO transfer(request_id,reason,debit_id,credit_id,amount)
        SELECT p_key,'REDEEM',w.id,id,g.cost FROM wallet WHERE kind='TREASURY';
    UPDATE reward SET stock=stock-1 WHERE id=p_reward;
END $$;
-- F08: quản trị viên phân xử đơn tố cáo, bắt buộc có lý do.
CREATE TABLE tb.ruling (
    contract_id uuid PRIMARY KEY REFERENCES tb.contract, admin_id uuid NOT NULL REFERENCES tb.member,
    reason text NOT NULL CHECK (length(btrim(reason)) >= 10), award bigint NOT NULL,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp());
CREATE FUNCTION tb.admin_resolve(p_key uuid,p_admin uuid,p_contract uuid,p_award bigint,p_reason text) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    IF NOT EXISTS (SELECT FROM account WHERE id=p_admin AND role='ADMIN' AND active)
       OR NOT EXISTS (SELECT FROM report WHERE contract_id=p_contract)
       OR EXISTS (SELECT FROM contract WHERE id=p_contract AND p_admin IN (employer_id,worker_id))
    THEN RAISE EXCEPTION 'FORBIDDEN'; END IF;
    PERFORM arbitrate(p_key,p_admin,p_contract,
        (SELECT (arguments->>0)::uuid FROM command WHERE contract_id=p_contract AND action='DISPUTE' LIMIT 1),p_award);
    INSERT INTO ruling(contract_id,admin_id,reason,award) VALUES(p_contract,p_admin,p_reason,p_award);
END $$;
REVOKE ALL ON FUNCTION tb.redeem(uuid,uuid,uuid),tb.admin_resolve(uuid,uuid,uuid,bigint,text) FROM PUBLIC;
