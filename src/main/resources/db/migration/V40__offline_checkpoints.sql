-- V39 chỉ có OTP nghiệm thu. Giữ nguyên mã còn hạn và các biên nhận cũ.
ALTER TABLE tb.otp ADD COLUMN phase text NOT NULL DEFAULT 'CHECK_OUT'
    CHECK (phase IN ('CHECK_IN','CHECK_OUT'));
ALTER TABLE tb.otp_attempt ADD COLUMN phase text NOT NULL DEFAULT 'CHECK_OUT'
    CHECK (phase IN ('CHECK_IN','CHECK_OUT'));
-- Mỗi mốc có đúng một biên nhận thành công. Nhật ký đã có trigger bất biến từ V39.
CREATE UNIQUE INDEX otp_receipt_per_phase ON tb.otp_attempt(contract_id,phase) WHERE accepted;

-- Không cấp lại cùng dãy số cho cùng hợp đồng, kể cả khi đổi mốc.
CREATE TABLE tb.issued_visit_code (
    contract_id uuid NOT NULL REFERENCES tb.contract,
    code_hash bytea NOT NULL,
    PRIMARY KEY (contract_id,code_hash)
);
INSERT INTO tb.issued_visit_code SELECT contract_id,code_hash FROM tb.otp;
REVOKE ALL ON tb.issued_visit_code FROM PUBLIC;

-- Cả API /start lẫn lời gọi trực tiếp progress đều phải có biên nhận đầu buổi.
-- Chỉ kiểm tra khi bắt đầu mới. Hợp đồng đang làm trước V40 vẫn được nghiệm thu.
CREATE FUNCTION tb.require_checkin() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    IF EXISTS (SELECT FROM contract c JOIN job j ON j.id=c.job_id
               WHERE c.id=NEW.contract_id AND j.work_mode='OFFLINE')
       AND NOT EXISTS (SELECT FROM otp_attempt WHERE contract_id=NEW.contract_id
                       AND phase='CHECK_IN' AND accepted)
    THEN RAISE EXCEPTION 'CHECK_IN_REQUIRED'; END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER checkin_before_start BEFORE UPDATE OF state ON tb.escrow
    FOR EACH ROW WHEN (OLD.state='HELD' AND NEW.state='STARTED') EXECUTE FUNCTION tb.require_checkin();

-- Hàm nội bộ chạy trong quyền của bốn hàm bao bên dưới. Khóa cùng dòng với progress/finish.
CREATE FUNCTION tb.issue_visit(p_employer uuid,p_contract uuid,p_phase text) RETURNS text
LANGUAGE plpgsql SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE
    c contract;
    s job_schedule;
    v text;
    digest bytea;
BEGIN
    SELECT t.* INTO c FROM contract t JOIN job j ON j.id=t.job_id JOIN escrow e ON e.contract_id=t.id
    WHERE t.id=p_contract AND t.employer_id=p_employer AND j.work_mode='OFFLINE'
      AND ((p_phase='CHECK_IN' AND e.state='HELD') OR (p_phase='CHECK_OUT' AND e.state='STARTED'))
    FOR UPDATE OF e;
    IF NOT FOUND THEN RAISE EXCEPTION 'OTP_NOT_ALLOWED'; END IF;
    IF p_phase='CHECK_IN' THEN
        SELECT * INTO s FROM job_schedule WHERE job_id=c.job_id;
        IF NOT FOUND AND EXISTS (SELECT FROM agreement WHERE hash=c.terms_hash AND terms ? 'Bắt đầu')
            THEN RAISE EXCEPTION 'SLOT_REQUIRED'; END IF;
        IF s.starts_at > clock_timestamp() THEN RAISE EXCEPTION 'TOO_EARLY'; END IF;
        IF s.ends_at <= clock_timestamp() THEN RAISE EXCEPTION 'SLOT_OVER'; END IF;
    END IF;
    FOR i IN 1..20 LOOP
        v := lpad(((('x'||substr(gen_random_uuid()::text,1,7))::bit(28)::int) % 1000000)::text,6,'0');
        digest := sha256(convert_to(v,'UTF8'));
        INSERT INTO issued_visit_code VALUES(p_contract,digest) ON CONFLICT DO NOTHING;
        EXIT WHEN FOUND;
        IF i=20 THEN RAISE EXCEPTION 'OTP_NOT_ALLOWED'; END IF;
    END LOOP;
    INSERT INTO otp(contract_id,code_hash,expires_at,attempts,issue_id,phase)
    VALUES(p_contract,digest,clock_timestamp()+interval '10 minutes',0,gen_random_uuid(),p_phase)
    ON CONFLICT (contract_id) DO UPDATE SET code_hash=excluded.code_hash, expires_at=excluded.expires_at,
        attempts=0, issue_id=excluded.issue_id, phase=excluded.phase;
    RETURN v;
END $$;

CREATE FUNCTION tb.verify_visit(p_key uuid,p_worker uuid,p_contract uuid,p_code text,p_phase text) RETURNS boolean
LANGUAGE plpgsql SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE
    o otp;
    prev otp_attempt;
    input_digest bytea := sha256(convert_to('VAL:' || p_code,'UTF8'));
    ok boolean := false;
    current_state text;
BEGIN
    IF p_key IS NULL THEN RAISE EXCEPTION 'INVALID_PROGRESS'; END IF;
    -- Cùng thứ tự khóa với claim rồi progress, kể cả khi cấp lại hoặc gửi đồng thời.
    PERFORM pg_advisory_xact_lock(hashtextextended(p_key::text,0));
    SELECT e.state INTO current_state FROM contract c JOIN job j ON j.id=c.job_id
    JOIN escrow e ON e.contract_id=c.id
    WHERE c.id=p_contract AND c.worker_id=p_worker AND j.work_mode='OFFLINE' FOR UPDATE OF e;
    IF NOT FOUND THEN RETURN false; END IF;

    SELECT * INTO prev FROM otp_attempt
    WHERE contract_id=p_contract AND worker_id=p_worker AND request_id=p_key AND accepted;
    IF FOUND THEN
        IF prev.phase<>p_phase OR prev.input_hash IS DISTINCT FROM input_digest
            THEN RAISE EXCEPTION 'IDEMPOTENCY_CONFLICT'; END IF;
        RETURN true;
    END IF;
    -- Hợp đồng nộp trước V39 chưa có otp_attempt.
    IF p_phase='CHECK_OUT' AND EXISTS (SELECT FROM command m JOIN otp_use u ON u.contract_id=m.contract_id
        WHERE m.request_id=p_key AND m.contract_id=p_contract AND m.actor_id=p_worker AND m.action='SUBMIT')
        THEN RETURN true; END IF;
    IF NOT ((p_phase='CHECK_IN' AND current_state='HELD') OR
            (p_phase='CHECK_OUT' AND current_state='STARTED')) THEN RETURN false; END IF;
    SELECT * INTO o FROM otp WHERE contract_id=p_contract AND phase=p_phase FOR UPDATE;
    IF NOT FOUND THEN RETURN false; END IF;
    SELECT * INTO prev FROM otp_attempt WHERE contract_id=p_contract AND worker_id=p_worker
        AND issue_id=o.issue_id AND request_id=p_key;
    IF FOUND THEN
        IF prev.input_hash IS DISTINCT FROM input_digest THEN RAISE EXCEPTION 'IDEMPOTENCY_CONFLICT'; END IF;
        RETURN prev.accepted;
    END IF;
    IF p_code IS NULL OR btrim(p_code)='' THEN RETURN false; END IF;
    IF o.attempts<5 AND o.expires_at>clock_timestamp() THEN
        ok := p_code ~ '^[0-9]{6}$' AND o.code_hash=sha256(convert_to(p_code,'UTF8'));
        IF NOT ok THEN UPDATE otp SET attempts=attempts+1 WHERE contract_id=p_contract; END IF;
    END IF;
    INSERT INTO otp_attempt(contract_id,worker_id,issue_id,request_id,input_hash,accepted,phase)
    VALUES(p_contract,p_worker,o.issue_id,p_key,input_digest,ok,p_phase);
    IF NOT ok THEN RETURN false; END IF;
    -- Biên nhận, trạng thái và tiêu thụ mã cùng giao dịch. V37 kiểm tra lại lịch khi START.
    IF p_phase='CHECK_IN' THEN
        PERFORM progress(p_key,p_worker,p_contract,'START');
    ELSE
        INSERT INTO otp_use(contract_id) VALUES(p_contract);
        PERFORM progress(p_key,p_worker,p_contract,'SUBMIT',p_key);
    END IF;
    DELETE FROM otp WHERE contract_id=p_contract;
    RETURN true;
END $$;

CREATE FUNCTION tb.issue_checkin(p_employer uuid,p_contract uuid) RETURNS text
LANGUAGE sql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp
AS $$ SELECT issue_visit(p_employer,p_contract,'CHECK_IN') $$;
CREATE FUNCTION tb.use_checkin(p_key uuid,p_worker uuid,p_contract uuid,p_code text) RETURNS boolean
LANGUAGE sql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp
AS $$ SELECT verify_visit(p_key,p_worker,p_contract,p_code,'CHECK_IN') $$;
CREATE OR REPLACE FUNCTION tb.issue_otp(p_employer uuid,p_contract uuid) RETURNS text
LANGUAGE sql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp
AS $$ SELECT issue_visit(p_employer,p_contract,'CHECK_OUT') $$;
CREATE OR REPLACE FUNCTION tb.use_otp(p_key uuid,p_worker uuid,p_contract uuid,p_code text) RETURNS boolean
LANGUAGE sql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp
AS $$ SELECT verify_visit(p_key,p_worker,p_contract,p_code,'CHECK_OUT') $$;

REVOKE ALL ON FUNCTION tb.require_checkin(),tb.issue_visit(uuid,uuid,text),
    tb.verify_visit(uuid,uuid,uuid,text,text),tb.issue_checkin(uuid,uuid),
    tb.use_checkin(uuid,uuid,uuid,text),tb.issue_otp(uuid,uuid),tb.use_otp(uuid,uuid,uuid,text) FROM PUBLIC;
