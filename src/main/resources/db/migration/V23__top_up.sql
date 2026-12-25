-- Nạp xu: ví MINT là nguồn phát hành (được âm) để sổ kép vẫn cân bằng.
DO $$ DECLARE c text; BEGIN
    FOR c IN SELECT conname FROM pg_constraint WHERE conrelid='tb.wallet'::regclass AND contype='c'
             AND (conname='wallet_kind_check' OR pg_get_constraintdef(oid) LIKE '%balance >=%') LOOP
        EXECUTE format('ALTER TABLE tb.wallet DROP CONSTRAINT %I',c);
    END LOOP;
END $$;
ALTER TABLE tb.wallet ADD CONSTRAINT wallet_kind_check CHECK (kind IN ('MEMBER','ESCROW','TREASURY','MINT')),
    ADD CONSTRAINT wallet_balance_check CHECK (kind='MINT' OR balance >= -credit_limit);
INSERT INTO tb.wallet(kind) VALUES ('MINT');
ALTER TABLE tb.command DROP CONSTRAINT command_action_check, DROP CONSTRAINT command_contract_check,
    ADD CONSTRAINT command_action_check CHECK (action IN ('HOLD','START','SUBMIT','DISPUTE','ACCEPT','AUTO_RELEASE','REFUND','CANCEL','RESOLVE','REDEEM','TOPUP')),
    ADD CONSTRAINT command_contract_check CHECK ((action IN ('REDEEM','TOPUP')) = (contract_id IS NULL));
ALTER TABLE tb.transfer DROP CONSTRAINT transfer_reason_check,
    ADD CONSTRAINT transfer_reason_check CHECK (reason IN ('HOLD','PAYOUT','FEE','REFUND','PENALTY','REDEEM','TOPUP'));
CREATE FUNCTION tb.top_up(p_key uuid,p_admin uuid,p_member uuid,p_amount bigint) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE args jsonb := jsonb_build_object('member',p_member,'amount',p_amount);
BEGIN
    IF p_admin=p_member OR p_amount IS NULL OR p_amount NOT BETWEEN 1 AND 100000
       OR NOT EXISTS (SELECT FROM account WHERE id=p_admin AND role='ADMIN' AND active)
    THEN RAISE EXCEPTION 'FORBIDDEN'; END IF;
    INSERT INTO command(request_id,action,actor_id,arguments) VALUES(p_key,'TOPUP',p_admin,args) ON CONFLICT DO NOTHING;
    IF NOT FOUND THEN
        IF EXISTS (SELECT FROM command WHERE request_id=p_key AND actor_id=p_admin AND arguments=args) THEN RETURN; END IF;
        RAISE EXCEPTION 'KEY_REUSED';
    END IF;
    INSERT INTO transfer(request_id,reason,debit_id,credit_id,amount)
    SELECT p_key,'TOPUP',s.id,d.id,p_amount FROM wallet s, wallet d WHERE s.kind='MINT' AND d.member_id=p_member;
    IF NOT FOUND THEN RAISE EXCEPTION 'NO_WALLET'; END IF;
END $$;
REVOKE ALL ON FUNCTION tb.top_up(uuid,uuid,uuid,bigint) FROM PUBLIC;
