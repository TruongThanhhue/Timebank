-- Đảo bút toán: chỉ ADMIN ngoài cuộc; chỉ TOPUP/REDEEM; toàn phần; một lần; trong 7 ngày.
ALTER TABLE tb.command DROP CONSTRAINT command_action_check, DROP CONSTRAINT command_contract_check,
    ADD CONSTRAINT command_action_check CHECK (action IN ('HOLD','START','SUBMIT','DISPUTE','ACCEPT','AUTO_RELEASE','REFUND','CANCEL','RESOLVE','REDEEM','TOPUP','REVERSE')),
    ADD CONSTRAINT command_contract_check CHECK ((action IN ('REDEEM','TOPUP','REVERSE')) = (contract_id IS NULL));
ALTER TABLE tb.transfer DROP CONSTRAINT transfer_reason_check,
    ADD CONSTRAINT transfer_reason_check CHECK (reason IN ('HOLD','PAYOUT','FEE','REFUND','PENALTY','REDEEM','TOPUP','REVERSAL'));
CREATE TABLE tb.reversal (
    original_id uuid PRIMARY KEY REFERENCES tb.command(request_id),
    reversal_id uuid NOT NULL UNIQUE REFERENCES tb.command(request_id),
    reason text NOT NULL CHECK (length(btrim(reason)) >= 10));
CREATE FUNCTION tb.reverse_command(p_key uuid,p_admin uuid,p_original uuid,p_reason text) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE o command; t transfer; m wallet;
BEGIN
    PERFORM pg_advisory_xact_lock(hashtextextended(p_original::text,0));
    IF NOT EXISTS (SELECT FROM account WHERE id=p_admin AND role='ADMIN' AND active) THEN RAISE EXCEPTION 'FORBIDDEN'; END IF;
    IF EXISTS (SELECT FROM reversal WHERE original_id=p_original) THEN
        IF EXISTS (SELECT FROM reversal WHERE original_id=p_original AND reversal_id=p_key) THEN RETURN; END IF;
        RAISE EXCEPTION 'ALREADY_REVERSED';
    END IF;
    SELECT * INTO o FROM command WHERE request_id=p_original;
    IF o.action IS NULL OR o.action NOT IN ('TOPUP','REDEEM') OR o.created_at < clock_timestamp()-interval '7 days'
    THEN RAISE EXCEPTION 'NOT_REVERSIBLE'; END IF;
    SELECT * INTO STRICT t FROM transfer WHERE request_id=p_original;
    -- Ví thành viên của giao dịch gốc.
    SELECT * INTO STRICT m FROM wallet WHERE id IN (t.debit_id,t.credit_id) AND kind='MEMBER' FOR UPDATE;
    IF m.member_id=p_admin THEN RAISE EXCEPTION 'FORBIDDEN'; END IF;
    -- Thu hồi xu đã nạp không được tạo thêm nợ.
    IF o.action='TOPUP' AND m.balance<t.amount THEN RAISE EXCEPTION 'INSUFFICIENT_BALANCE'; END IF;
    INSERT INTO command(request_id,action,actor_id,arguments)
        VALUES(p_key,'REVERSE',p_admin,jsonb_build_object('original',p_original));
    INSERT INTO transfer(request_id,reason,debit_id,credit_id,amount) VALUES(p_key,'REVERSAL',t.credit_id,t.debit_id,t.amount);
    IF o.action='REDEEM' THEN UPDATE reward SET stock=stock+1 WHERE id=(o.arguments->>'reward')::uuid; END IF;
    INSERT INTO reversal VALUES(p_original,p_key,p_reason);
END $$;
-- Số đang khóa (người thuê) và tổng đã kiếm, cho màn ví.
CREATE FUNCTION tb.member_summary(p_member uuid) RETURNS TABLE(held bigint,earned bigint)
LANGUAGE sql STABLE SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
    SELECT coalesce((SELECT sum(c.amount) FROM contract c JOIN escrow e ON e.contract_id=c.id
              WHERE c.employer_id=p_member AND e.state NOT IN ('RELEASED','REFUNDED','CANCELLED','RESOLVED')),0)::bigint,
           coalesce((SELECT sum(p.delta) FROM posting p JOIN wallet w ON w.id=p.wallet_id
              WHERE w.member_id=p_member AND p.reason='PAYOUT'),0)::bigint
$$;
REVOKE ALL ON FUNCTION tb.reverse_command(uuid,uuid,uuid,text),tb.member_summary(uuid) FROM PUBLIC;
