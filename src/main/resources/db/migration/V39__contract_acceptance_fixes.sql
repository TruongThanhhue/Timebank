-- F14:
-- 1. Tách thời điểm nộp thật (submitted_at) khỏi điều kiện tự giải ngân của V37.
--    Chỉ mở view hai cột cho tb_backend, không sửa V37 và không mở cả bảng tb.escrow.
-- 2. H11: Ghi nhận kết quả xác minh OTP theo (hợp đồng, người làm, lần cấp OTP, khóa yêu cầu)
--    để gửi lại cùng một mã sai với cùng Idempotency-Key chỉ tính 1 lượt, từ chối đổi mã cùng khóa,
--    và không lưu OTP dạng rõ.
-- 3. OTP chỉ dùng cho việc tại chỗ. Khóa đã dùng để nộp tệp không được tính là nhập đúng mã.
-- Database từng cài gói F14 thử thì chạy tệp này bình thường: view, cột và bảng đang có được dùng lại.

CREATE OR REPLACE VIEW tb.contract_submission_time AS
SELECT contract_id, submitted_at
FROM tb.escrow;

ALTER TABLE tb.otp
    ADD COLUMN IF NOT EXISTS issue_id uuid NOT NULL DEFAULT gen_random_uuid();

CREATE TABLE IF NOT EXISTS tb.otp_attempt (
    contract_id uuid NOT NULL REFERENCES tb.contract,
    worker_id uuid NOT NULL REFERENCES tb.member,
    issue_id uuid NOT NULL,
    request_id uuid NOT NULL,
    input_hash bytea NOT NULL CHECK (octet_length(input_hash) = 32),
    accepted boolean NOT NULL,
    tried_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY (contract_id, worker_id, issue_id, request_id)
);
CREATE INDEX IF NOT EXISTS otp_attempt_accepted ON tb.otp_attempt(contract_id, worker_id, request_id) WHERE accepted;
CREATE OR REPLACE TRIGGER immutable_otp_attempt BEFORE UPDATE OR DELETE ON tb.otp_attempt
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();

CREATE OR REPLACE FUNCTION tb.issue_otp(p_employer uuid, p_contract uuid) RETURNS text
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE
    v text := lpad(((('x'||substr(replace(gen_random_uuid()::text,'-',''),1,7))::bit(28)::int) % 1000000)::text,6,'0');
BEGIN
    IF NOT EXISTS (SELECT FROM contract c JOIN job j ON j.id=c.job_id JOIN escrow e ON e.contract_id=c.id
                   WHERE c.id=p_contract AND c.employer_id=p_employer AND j.work_mode='OFFLINE' AND e.state='STARTED')
    THEN RAISE EXCEPTION 'OTP_NOT_ALLOWED'; END IF;
    INSERT INTO otp(contract_id, code_hash, expires_at, attempts, issue_id)
    VALUES(p_contract, sha256(convert_to(v,'UTF8')), clock_timestamp()+interval '10 minutes', 0, gen_random_uuid())
    ON CONFLICT (contract_id) DO UPDATE
        SET code_hash = excluded.code_hash,
            expires_at = excluded.expires_at,
            attempts = 0,
            issue_id = excluded.issue_id;
    RETURN v;
END $$;

CREATE OR REPLACE FUNCTION tb.use_otp(p_key uuid, p_worker uuid, p_contract uuid, p_code text) RETURNS boolean
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE
    o otp;
    prev otp_attempt;
    v_input_hash bytea := CASE
        WHEN p_code IS NULL THEN sha256('NULL:'::bytea)
        ELSE sha256(convert_to('VAL:' || p_code, 'UTF8'))
    END;
BEGIN
    IF p_key IS NULL THEN RAISE EXCEPTION 'INVALID_PROGRESS'; END IF;
    -- Việc trực tuyến nghiệm thu bằng tệp, nên mọi lần nhập OTP đều bị từ chối.
    IF NOT EXISTS (SELECT FROM contract c JOIN job j ON j.id = c.job_id
                   WHERE c.id = p_contract AND c.worker_id = p_worker AND j.work_mode = 'OFFLINE') THEN
        RETURN false;
    END IF;

    -- Khóa theo khóa yêu cầu để các lần gửi trùng đồng thời xếp hàng, không đếm lặp lượt sai.
    PERFORM pg_advisory_xact_lock(hashtextextended(p_key::text, 0));

    -- Nếu khóa này đã từng nộp OTP thành công (dòng tb.otp đã bị xóa), đối chiếu mã băm đầu vào.
    SELECT * INTO prev FROM otp_attempt
    WHERE contract_id = p_contract AND worker_id = p_worker AND request_id = p_key AND accepted
    ORDER BY tried_at DESC LIMIT 1;
    IF FOUND THEN
        IF prev.input_hash IS DISTINCT FROM v_input_hash THEN
            RAISE EXCEPTION 'IDEMPOTENCY_CONFLICT';
        END IF;
        RETURN true;
    END IF;

    -- Khóa dòng OTP hiện tại để tuần tự hóa đếm lượt giữa các yêu cầu khác khóa.
    SELECT * INTO o FROM otp WHERE contract_id = p_contract FOR UPDATE;

    -- Hợp đồng nộp trước khi có tb.otp_attempt: lệnh SUBMIT phải đi cùng bằng chứng OTP mới được nhận lại.
    IF EXISTS (SELECT FROM command m JOIN otp_use u ON u.contract_id = m.contract_id
               WHERE m.request_id = p_key AND m.contract_id = p_contract
                 AND m.actor_id = p_worker AND m.action = 'SUBMIT') THEN
        RETURN true;
    END IF;

    IF o.contract_id IS NULL THEN
        RETURN false;
    END IF;

    -- Đối chiếu lần thử đã ghi nhận theo (hợp đồng, người làm, lần cấp OTP, khóa yêu cầu).
    SELECT * INTO prev FROM otp_attempt
    WHERE contract_id = p_contract AND worker_id = p_worker
      AND issue_id = o.issue_id AND request_id = p_key;
    IF FOUND THEN
        IF prev.input_hash IS DISTINCT FROM v_input_hash THEN
            RAISE EXCEPTION 'IDEMPOTENCY_CONFLICT';
        END IF;
        RETURN prev.accepted;
    END IF;

    -- Mã rỗng / NULL bị từ chối nhưng không khóa khóa yêu cầu chưa từng ghi nhận (giữ tương thích tests/review.sql).
    IF p_code IS NULL OR btrim(p_code) = '' THEN
        RETURN false;
    END IF;

    IF o.attempts >= 5 OR o.expires_at < clock_timestamp() THEN
        INSERT INTO otp_attempt(contract_id, worker_id, issue_id, request_id, input_hash, accepted)
        VALUES(p_contract, p_worker, o.issue_id, p_key, v_input_hash, false);
        RETURN false;
    END IF;

    IF o.code_hash IS DISTINCT FROM sha256(convert_to(p_code, 'UTF8')) THEN
        UPDATE otp SET attempts = attempts + 1 WHERE contract_id = p_contract;
        INSERT INTO otp_attempt(contract_id, worker_id, issue_id, request_id, input_hash, accepted)
        VALUES(p_contract, p_worker, o.issue_id, p_key, v_input_hash, false);
        RETURN false;
    END IF;

    INSERT INTO otp_attempt(contract_id, worker_id, issue_id, request_id, input_hash, accepted)
    VALUES(p_contract, p_worker, o.issue_id, p_key, v_input_hash, true);
    INSERT INTO otp_use VALUES(p_contract) ON CONFLICT DO NOTHING;
    PERFORM progress(p_key, p_worker, p_contract, 'SUBMIT', p_key);
    DELETE FROM otp WHERE contract_id = p_contract;
    RETURN true;
END $$;

REVOKE ALL ON tb.contract_submission_time, tb.otp_attempt FROM PUBLIC;
REVOKE ALL ON FUNCTION tb.issue_otp(uuid,uuid), tb.use_otp(uuid,uuid,uuid,text) FROM PUBLIC;
