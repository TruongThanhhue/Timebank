-- F05. Ưu đãi và quà tặng: thêm hạn đổi, số lần đổi, ẩn quà và phiếu quà có mã cho tb.reward của V21.
INSERT INTO tb.schema_version VALUES (43);

ALTER TABLE tb.reward
    ADD COLUMN description text NOT NULL DEFAULT '' CHECK (length(description) <= 500),
    ADD COLUMN per_member integer NOT NULL DEFAULT 1 CHECK (per_member > 0), -- mỗi người đổi tối đa mấy lần
    ADD COLUMN expires_at timestamptz,                                       -- trống là không hết hạn
    ADD COLUMN active boolean NOT NULL DEFAULT true;                         -- false là đang ẩn

-- Phiếu quà. id cũng là mã giao dịch trừ TimeCoin, nên một lần trừ tiền có đúng một phiếu.
CREATE TABLE tb.redemption (
    id uuid PRIMARY KEY REFERENCES tb.command(request_id),
    member_id uuid NOT NULL REFERENCES tb.member,
    reward_id uuid NOT NULL REFERENCES tb.reward,
    cost bigint NOT NULL,
    code text NOT NULL UNIQUE DEFAULT upper(right(gen_random_uuid()::text,10)), -- 10 số hex ngẫu nhiên, người khác không đoán được
    status text NOT NULL DEFAULT 'ISSUED' CHECK (status IN ('ISSUED','USED','CANCELLED')),
    handled_by uuid REFERENCES tb.member,                                       -- quản trị viên đã trao hoặc đã hủy
    created_at timestamptz NOT NULL DEFAULT clock_timestamp());
CREATE INDEX redemption_member ON tb.redemption(member_id,reward_id);
-- Lượt đổi trước V43 cũng có phiếu. Lượt đã bị đảo thì phiếu đã hủy.
INSERT INTO tb.redemption(id,member_id,reward_id,cost,status,created_at)
    SELECT c.request_id,c.actor_id,(c.arguments->>'reward')::uuid,t.amount,
           CASE WHEN v.original_id IS NULL THEN 'ISSUED' ELSE 'CANCELLED' END,c.created_at
    FROM tb.command c JOIN tb.transfer t USING (request_id) LEFT JOIN tb.reversal v ON v.original_id=c.request_id
    WHERE c.action='REDEEM';

-- TimeCoin đổi quà được = đã kiếm từ việc làm - đã đổi quà, và không quá số dư.
-- TimeCoin chào mừng không tính, nên lập nhiều tài khoản để nhận chào mừng cũng không lấy được quà.
CREATE FUNCTION tb.gift_coins(p_member uuid) RETURNS bigint
LANGUAGE sql STABLE SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
    SELECT greatest(0,least(balance,(SELECT earned FROM member_summary(p_member))
        -(SELECT coalesce(sum(cost),0) FROM redemption WHERE member_id=p_member AND status<>'CANCELLED')))::bigint
    FROM wallet WHERE member_id=p_member
$$;

-- Trừ TimeCoin, bớt kho và phát phiếu trong cùng giao dịch. Khóa ví rồi mới khóa quà, nên không ai đổi quá số dư hay quá kho.
CREATE OR REPLACE FUNCTION tb.redeem(p_key uuid,p_member uuid,p_reward uuid) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE w wallet; g reward;
BEGIN
    PERFORM pg_advisory_xact_lock(hashtextextended(p_key::text,0));
    IF EXISTS (SELECT FROM command WHERE request_id=p_key) THEN
        IF EXISTS (SELECT FROM redemption WHERE id=p_key AND member_id=p_member AND reward_id=p_reward) THEN RETURN; END IF; -- gửi lại
        RAISE EXCEPTION 'IDEMPOTENCY_CONFLICT';
    END IF;
    SELECT * INTO w FROM wallet WHERE member_id=p_member FOR UPDATE;
    SELECT * INTO g FROM reward WHERE id=p_reward AND active FOR UPDATE;
    IF NOT FOUND THEN RAISE EXCEPTION 'REWARD_NOT_FOUND'; END IF;
    IF g.expires_at<=clock_timestamp() THEN RAISE EXCEPTION 'REWARD_EXPIRED'; END IF;
    IF g.stock=0 THEN RAISE EXCEPTION 'OUT_OF_STOCK'; END IF;
    IF (SELECT count(*) FROM redemption WHERE member_id=p_member AND reward_id=p_reward AND status<>'CANCELLED')>=g.per_member
        THEN RAISE EXCEPTION 'REWARD_LIMIT'; END IF;
    IF gift_coins(p_member)<g.cost THEN RAISE EXCEPTION 'NOT_ENOUGH_COINS'; END IF;

    INSERT INTO command(request_id,action,actor_id,arguments) VALUES(p_key,'REDEEM',p_member,jsonb_build_object('reward',p_reward));
    UPDATE reward SET stock=stock-1 WHERE id=p_reward;
    INSERT INTO redemption(id,member_id,reward_id,cost) VALUES(p_key,p_member,p_reward,g.cost);
    INSERT INTO transfer(request_id,reason,debit_id,credit_id,amount)
        SELECT p_key,'REDEEM',w.id,id,g.cost FROM wallet WHERE kind='TREASURY';
END $$;

-- Hủy phiếu dùng lại luật đảo của V26 (hoàn TimeCoin, trả kho, một lần, trong 7 ngày). Ở đây phiếu đổi trạng thái theo.
-- Đã trao quà thì báo lỗi, cả lệnh đảo bị hoàn tác.
CREATE FUNCTION tb.cancel_voucher() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE v redemption;
BEGIN
    SELECT * INTO v FROM redemption WHERE id=NEW.original_id FOR UPDATE;
    IF NOT FOUND THEN RETURN NEW; END IF; -- đảo lệnh nạp xu cũ, không có phiếu
    IF v.status<>'ISSUED' THEN RAISE EXCEPTION 'VOUCHER_USED'; END IF;
    UPDATE redemption SET status='CANCELLED',handled_by=(SELECT actor_id FROM command WHERE request_id=NEW.reversal_id) WHERE id=v.id;
    INSERT INTO notification(member_id,body)
        SELECT v.member_id,'Phiếu quà "'||name||'" đã hủy, bạn được hoàn '||v.cost||' TimeCoin. Lý do: '||NEW.reason
        FROM reward WHERE id=v.reward_id;
    RETURN NEW;
END $$;
CREATE TRIGGER cancel_voucher AFTER INSERT ON tb.reversal FOR EACH ROW EXECUTE FUNCTION tb.cancel_voucher();
REVOKE ALL ON FUNCTION tb.gift_coins(uuid),tb.cancel_voucher() FROM PUBLIC;
