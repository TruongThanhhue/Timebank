CREATE TABLE tb.evidence_file (
    id uuid PRIMARY KEY, contract_id uuid NOT NULL REFERENCES tb.contract,
    sha256 bytea NOT NULL, data bytea NOT NULL CHECK (octet_length(data) BETWEEN 1 AND 1048576));
CREATE TABLE tb.otp (
    contract_id uuid PRIMARY KEY REFERENCES tb.contract, code_hash bytea NOT NULL,
    expires_at timestamptz NOT NULL, attempts integer NOT NULL DEFAULT 0);
CREATE FUNCTION tb.submit_file(p_key uuid,p_worker uuid,p_contract uuid,p_data bytea) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    PERFORM progress(p_key,p_worker,p_contract,'SUBMIT',p_key);
    INSERT INTO evidence_file VALUES(p_key,p_contract,sha256(p_data),p_data) ON CONFLICT DO NOTHING;
END $$;
CREATE FUNCTION tb.issue_otp(p_employer uuid,p_contract uuid) RETURNS text
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE v text := lpad(((('x'||substr(replace(gen_random_uuid()::text,'-',''),1,7))::bit(28)::int) % 1000000)::text,6,'0');
BEGIN
    IF NOT EXISTS (SELECT FROM contract WHERE id=p_contract AND employer_id=p_employer) THEN RAISE EXCEPTION 'FORBIDDEN'; END IF;
    INSERT INTO otp VALUES(p_contract,sha256(convert_to(v,'UTF8')),clock_timestamp()+interval '10 minutes')
    ON CONFLICT (contract_id) DO UPDATE SET code_hash=excluded.code_hash,expires_at=excluded.expires_at,attempts=0;
    RETURN v;
END $$;
-- Trả false thay vì ném lỗi để số lần thử sai được lưu lại.
CREATE FUNCTION tb.use_otp(p_key uuid,p_worker uuid,p_contract uuid,p_code text) RETURNS boolean
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE o otp;
BEGIN
    IF NOT EXISTS (SELECT FROM contract WHERE id=p_contract AND worker_id=p_worker) THEN RETURN false; END IF;
    SELECT * INTO o FROM otp WHERE contract_id=p_contract FOR UPDATE;
    IF o.contract_id IS NULL OR o.attempts>=5 OR o.expires_at<clock_timestamp() THEN RETURN false; END IF;
    IF o.code_hash<>sha256(convert_to(p_code,'UTF8')) THEN
        UPDATE otp SET attempts=attempts+1 WHERE contract_id=p_contract; RETURN false; END IF;
    PERFORM progress(p_key,p_worker,p_contract,'SUBMIT',p_key);
    DELETE FROM otp WHERE contract_id=p_contract;
    RETURN true;
END $$;
-- F15: cặp thuê qua lại trong 30 ngày (nghi wash trading), chỉ ADMIN thấy.
CREATE FUNCTION tb.suspects(p_admin uuid) RETURNS TABLE(member_a uuid,member_b uuid,contracts bigint)
LANGUAGE sql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
    SELECT least(c.employer_id,c.worker_id),greatest(c.employer_id,c.worker_id),count(*)
    FROM contract c JOIN command m ON m.contract_id=c.id AND m.action IN ('ACCEPT','AUTO_RELEASE')
    WHERE m.created_at>clock_timestamp()-interval '30 days'
      AND EXISTS (SELECT FROM account WHERE id=p_admin AND role='ADMIN' AND active)
    GROUP BY 1,2 HAVING count(DISTINCT c.employer_id)=2
$$;
CREATE FUNCTION tb.notify_transfer() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    INSERT INTO notification(member_id,body)
    SELECT member_id,'Ví của bạn có biến động: '||NEW.reason FROM wallet
    WHERE id IN (NEW.debit_id,NEW.credit_id) AND member_id IS NOT NULL;
    RETURN NEW;
END $$;
CREATE TRIGGER notify AFTER INSERT ON tb.transfer FOR EACH ROW EXECUTE FUNCTION tb.notify_transfer();
REVOKE ALL ON FUNCTION tb.submit_file(uuid,uuid,uuid,bytea),tb.issue_otp(uuid,uuid),
    tb.use_otp(uuid,uuid,uuid,text),tb.suspects(uuid),tb.notify_transfer() FROM PUBLIC;
