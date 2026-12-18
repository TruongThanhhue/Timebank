-- PostgreSQL 17, database mới. Các bảng member, job là điểm tích hợp F01/F12.
CREATE SCHEMA tb;
REVOKE ALL ON SCHEMA tb FROM PUBLIC;

CREATE TABLE tb.member (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid()
);

CREATE TABLE tb.skill (
    code text PRIMARY KEY CHECK (code ~ '^[a-z][a-z0-9_-]{0,39}$'),
    label text NOT NULL CHECK (btrim(label) <> '')
);

CREATE TABLE tb.job (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    employer_id uuid NOT NULL REFERENCES tb.member,
    title text NOT NULL CHECK (length(btrim(title)) BETWEEN 1 AND 160),
    description text NOT NULL CHECK (length(description) BETWEEN 1 AND 3000),
    skill_code text NOT NULL REFERENCES tb.skill,
    required_level smallint NOT NULL CHECK (required_level BETWEEN 0 AND 3),
    work_mode text NOT NULL CHECK (work_mode IN ('ONLINE','OFFLINE')),
    price bigint NOT NULL CHECK (price BETWEEN 1 AND 1000000000),
    open boolean NOT NULL DEFAULT true,
    UNIQUE (id, employer_id, price, skill_code, required_level)
);
COMMENT ON COLUMN tb.job.required_level IS '0 = phổ thông. 1..3 bắt buộc chứng thực đúng kỹ năng và đủ cấp.';
CREATE INDEX job_filter ON tb.job(skill_code,work_mode,price) WHERE open;

CREATE FUNCTION tb.immutable_row() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'APPEND_ONLY: %', TG_TABLE_NAME;
END $$;

-- Mỗi mạng và registry do quản trị viên tin cậy có đúng một địa chỉ phát hành.
CREATE TABLE tb.registry (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    chain_id bigint NOT NULL CHECK (chain_id > 0),
    address text NOT NULL CHECK (address ~ '^0x[0-9a-f]{40}$'),
    issuer text NOT NULL CHECK (issuer ~ '^0x[0-9a-f]{40}$'),
    min_confirmations integer NOT NULL CHECK (min_confirmations >= 1),
    enabled boolean NOT NULL DEFAULT true,
    UNIQUE (chain_id,address)
);

CREATE TABLE tb.credential (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    member_id uuid NOT NULL REFERENCES tb.member,
    skill_code text NOT NULL REFERENCES tb.skill,
    level smallint NOT NULL CHECK (level BETWEEN 1 AND 3),
    registry_id uuid NOT NULL REFERENCES tb.registry,
    evidence_sha256 bytea NOT NULL CHECK (octet_length(evidence_sha256)=32),
    expires_at timestamptz NOT NULL,
    requested_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    commitment bytea NOT NULL UNIQUE CHECK (octet_length(commitment)=32),
    CHECK (isfinite(expires_at) AND expires_at > requested_at),
    UNIQUE (member_id,skill_code,registry_id,evidence_sha256,level,expires_at)
);
CREATE TRIGGER immutable_credential BEFORE UPDATE OR DELETE ON tb.credential
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();

CREATE TABLE tb.review (
    credential_id uuid PRIMARY KEY REFERENCES tb.credential,
    reviewer_id uuid NOT NULL REFERENCES tb.member,
    approved boolean NOT NULL,
    reviewed_at timestamptz NOT NULL DEFAULT clock_timestamp()
);
CREATE TRIGGER immutable_review BEFORE UPDATE OR DELETE ON tb.review
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();

-- Chỉ worker xác thực log từ RPC mới có quyền ghi qua confirm_event.
CREATE TABLE tb.chain_event (
    credential_id uuid NOT NULL REFERENCES tb.credential,
    event_type text NOT NULL CHECK (event_type IN ('ISSUED','REVOKED')),
    chain_id bigint NOT NULL,
    registry_address text NOT NULL,
    issuer text NOT NULL,
    tx_hash text NOT NULL CHECK (tx_hash ~ '^0x[0-9a-f]{64}$'),
    log_index integer NOT NULL CHECK (log_index >= 0),
    block_height bigint NOT NULL CHECK (block_height >= 0),
    block_hash text NOT NULL CHECK (block_hash ~ '^0x[0-9a-f]{64}$'),
    confirmations integer NOT NULL CHECK (confirmations >= 1),
    observed_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY (chain_id,tx_hash,log_index),
    UNIQUE (credential_id,event_type),
    FOREIGN KEY (chain_id,registry_address) REFERENCES tb.registry(chain_id,address)
);
CREATE TRIGGER immutable_event BEFORE UPDATE OR DELETE ON tb.chain_event
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();

-- Cách ly ngay khi phát hiện reorg, mất tin cậy hoặc yêu cầu thu hồi.
CREATE TABLE tb.suspension (
    credential_id uuid PRIMARY KEY REFERENCES tb.credential,
    reason text NOT NULL CHECK (length(btrim(reason)) BETWEEN 1 AND 300),
    suspended_at timestamptz NOT NULL DEFAULT clock_timestamp()
);
CREATE TRIGGER immutable_suspension BEFORE UPDATE OR DELETE ON tb.suspension
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();

CREATE FUNCTION tb.request_proof(p_member uuid, p_skill text, p_level integer,
    p_registry uuid, p_evidence bytea, p_expiry timestamptz) RETURNS uuid
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE
    v_id uuid := gen_random_uuid();
    v_digest bytea;
BEGIN
    IF NOT EXISTS (SELECT FROM registry WHERE id=p_registry AND enabled) THEN
        RAISE EXCEPTION 'REGISTRY_DISABLED';
    END IF;
    -- UUID ngẫu nhiên đóng vai trò nonce. Chỉ commitment đi lên chain.
    v_digest := sha256(convert_to(concat_ws('|','TimeBank-v1',v_id,p_member,p_skill,
        p_level,p_registry,encode(p_evidence,'hex'),extract(epoch FROM p_expiry)), 'UTF8'));
    INSERT INTO credential(id,member_id,skill_code,level,registry_id,evidence_sha256,expires_at,commitment)
    VALUES(v_id,p_member,p_skill,p_level,p_registry,p_evidence,p_expiry,v_digest);
    RETURN v_id;
END $$;

CREATE FUNCTION tb.review_proof(p_id uuid, p_reviewer uuid, p_approved boolean)
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    IF NOT EXISTS (SELECT FROM credential WHERE id=p_id AND member_id<>p_reviewer
                   AND expires_at > clock_timestamp()) THEN
        RAISE EXCEPTION 'INVALID_REVIEW';
    END IF;
    INSERT INTO review(credential_id,reviewer_id,approved) VALUES(p_id,p_reviewer,p_approved);
END $$;

CREATE VIEW tb.pending_anchor AS
SELECT c.id,c.commitment,r.chain_id,r.address,r.issuer,r.min_confirmations
FROM tb.credential c JOIN tb.registry r ON r.id=c.registry_id
JOIN tb.review d ON d.credential_id=c.id AND d.approved
WHERE r.enabled AND c.expires_at>clock_timestamp()
  AND NOT EXISTS (SELECT FROM tb.chain_event WHERE credential_id=c.id)
  AND NOT EXISTS (SELECT FROM tb.suspension WHERE credential_id=c.id);

CREATE FUNCTION tb.confirm_event(p_commitment bytea, p_event text, p_chain bigint,
    p_registry text, p_issuer text, p_tx text, p_log integer, p_height bigint,
    p_block text, p_confirmations integer)
RETURNS uuid LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE
    v_id uuid;
BEGIN
    SELECT c.id INTO v_id FROM credential c
    JOIN registry r ON r.id=c.registry_id
    JOIN review d ON d.credential_id=c.id AND d.approved
    WHERE c.commitment=p_commitment AND r.chain_id=p_chain
      AND r.address=p_registry AND r.issuer=p_issuer
      AND p_confirmations>=r.min_confirmations
      AND (p_event='REVOKED' OR (p_event='ISSUED' AND r.enabled))
    FOR UPDATE OF c;
    IF NOT FOUND THEN RAISE EXCEPTION 'UNTRUSTED_OR_UNCONFIRMED_EVENT'; END IF;
    -- Nếu worker nhận log thu hồi trước log cấp, chứng thực vẫn luôn bị chặn.
    INSERT INTO chain_event(credential_id,event_type,chain_id,registry_address,issuer,
                            tx_hash,log_index,block_height,block_hash,confirmations)
    VALUES(v_id,p_event,p_chain,p_registry,p_issuer,p_tx,p_log,p_height,p_block,p_confirmations)
    ON CONFLICT (chain_id,tx_hash,log_index) DO NOTHING;
    IF NOT FOUND AND NOT EXISTS (
        SELECT FROM chain_event WHERE chain_id=p_chain AND tx_hash=p_tx AND log_index=p_log
        AND credential_id=v_id AND event_type=p_event AND block_height=p_height AND block_hash=p_block
    ) THEN RAISE EXCEPTION 'CHAIN_LOG_CONFLICT'; END IF;
    RETURN v_id;
END $$;

CREATE FUNCTION tb.suspend_proof(p_id uuid, p_reason text) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    PERFORM 1 FROM credential WHERE id=p_id FOR UPDATE;
    INSERT INTO suspension(credential_id,reason) VALUES(p_id,p_reason) ON CONFLICT DO NOTHING;
END $$;

CREATE INDEX credential_lookup ON tb.credential(member_id,skill_code,level,expires_at);
CREATE VIEW tb.verified_skill AS
SELECT c.id, c.member_id, c.skill_code, c.level, c.expires_at
FROM tb.credential c
JOIN tb.registry r ON r.id=c.registry_id AND r.enabled
JOIN tb.review d ON d.credential_id=c.id AND d.approved
JOIN tb.chain_event e ON e.credential_id=c.id AND e.event_type='ISSUED'
    AND e.chain_id=r.chain_id AND e.registry_address=r.address AND e.issuer=r.issuer
    AND e.confirmations>=r.min_confirmations
WHERE c.expires_at > clock_timestamp()
  AND NOT EXISTS (SELECT FROM tb.chain_event x WHERE x.credential_id=c.id AND x.event_type='REVOKED')
  AND NOT EXISTS (SELECT FROM tb.suspension s WHERE s.credential_id=c.id);

-- Khóa chung với worker thu hồi, sau đó đọc lại ở READ COMMITTED.
CREATE FUNCTION tb.require_skill(p_worker uuid, p_skill text, p_level integer)
RETURNS uuid LANGUAGE plpgsql SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE v_id uuid;
BEGIN
    IF p_level=0 THEN RETURN NULL; END IF;
    PERFORM c.id FROM credential c JOIN registry r ON r.id=c.registry_id
    WHERE c.member_id=p_worker AND c.skill_code=p_skill AND c.level>=p_level
    ORDER BY c.id FOR SHARE OF c,r;
    SELECT id INTO v_id FROM verified_skill
    WHERE member_id=p_worker AND skill_code=p_skill AND level>=p_level
    ORDER BY expires_at DESC, id LIMIT 1;
    IF NOT FOUND THEN RAISE EXCEPTION 'SKILL_NOT_VERIFIED'; END IF;
    RETURN v_id;
END $$;

CREATE TABLE tb.application (
    job_id uuid NOT NULL,
    worker_id uuid NOT NULL REFERENCES tb.member,
    employer_id uuid NOT NULL,
    price bigint NOT NULL,
    skill_code text NOT NULL,
    required_level smallint NOT NULL,
    applied_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY (job_id,worker_id),
    CHECK (worker_id <> employer_id),
    FOREIGN KEY(job_id,employer_id,price,skill_code,required_level)
        REFERENCES tb.job(id,employer_id,price,skill_code,required_level)
);

CREATE FUNCTION tb.apply_for_job(p_worker uuid, p_job uuid) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE j job%ROWTYPE;
BEGIN
    SELECT * INTO j FROM job WHERE id=p_job AND open FOR SHARE;
    IF NOT FOUND OR j.employer_id=p_worker THEN RAISE EXCEPTION 'INVALID_JOB'; END IF;
    PERFORM require_skill(p_worker,j.skill_code,j.required_level);
    INSERT INTO application(job_id,worker_id,employer_id,price,skill_code,required_level)
        VALUES(j.id,p_worker,j.employer_id,j.price,j.skill_code,j.required_level)
        ON CONFLICT DO NOTHING;
END $$;

REVOKE ALL ON ALL FUNCTIONS IN SCHEMA tb FROM PUBLIC;
