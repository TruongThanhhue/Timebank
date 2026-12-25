-- Giờ ghi sổ lấy SAU khi khóa ví (cùng thứ tự với trigger book), để kỳ đã chốt không đổi.
ALTER TABLE tb.transfer ADD COLUMN posted_at timestamptz;
CREATE FUNCTION tb.stamp_transfer() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    PERFORM FROM wallet WHERE id=NEW.debit_id FOR NO KEY UPDATE;
    PERFORM FROM wallet WHERE id=NEW.credit_id FOR NO KEY UPDATE;
    NEW.posted_at := clock_timestamp();
    RETURN NEW;
END $$;
CREATE TRIGGER stamp BEFORE INSERT ON tb.transfer FOR EACH ROW EXECUTE FUNCTION tb.stamp_transfer();
-- Toàn bộ sổ của một thành viên. FOR SHARE chờ các lệnh đang ghi ví này hoàn tất.
CREATE FUNCTION tb.member_ledger(p_member uuid)
RETURNS TABLE(posting_id bigint,transaction_id uuid,contract_id uuid,reason text,delta bigint,balance_after bigint,posted_at timestamptz)
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
#variable_conflict use_column
BEGIN
    PERFORM FROM wallet WHERE member_id=p_member FOR SHARE;
    RETURN QUERY
    SELECT t.id,t.request_id,c.contract_id,t.reason::text,p.delta::bigint,
           (sum(p.delta) OVER w)::bigint,coalesce(t.posted_at,c.created_at)
    FROM posting p JOIN transfer t ON t.id=p.id JOIN command c ON c.request_id=t.request_id
    JOIN wallet m ON m.id=p.wallet_id
    WHERE m.member_id=p_member
    WINDOW w AS (ORDER BY coalesce(t.posted_at,c.created_at),t.id)
    ORDER BY coalesce(t.posted_at,c.created_at),t.id;
END $$;
REVOKE ALL ON FUNCTION tb.member_ledger(uuid),tb.stamp_transfer() FROM PUBLIC;
