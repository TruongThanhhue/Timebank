-- Keep legacy V1/V5 rows and contract foreign keys. Only V13 events grant a skill.
ALTER TABLE tb.credential
    ALTER COLUMN registry_id DROP NOT NULL,
    ADD COLUMN review_version uuid UNIQUE REFERENCES tb.redaction_decision(version_id),
    ADD CONSTRAINT one_proof_source CHECK ((registry_id IS NULL) <> (review_version IS NULL));

-- No ciphertext, passwords or JWT fields are exposed to the signing account.
CREATE VIEW tb.proof_source AS
SELECT v.id AS version_id, v.document_id, v.revision, d.owner_id, d.skill_code, d.requested_level,
       f.sha256 AS evidence, pages.digest AS redacted, r.reviewer_id, r.issuer,
       (r.valid_until+1)::timestamp AT TIME ZONE 'Asia/Ho_Chi_Minh' AS expires_at
FROM tb.redaction_version v
JOIN tb.credential_document d ON d.id=v.document_id
JOIN tb.credential_file f ON f.document_id=d.id AND f.version=1
JOIN tb.redaction_decision r ON r.version_id=v.id
JOIN LATERAL (
    SELECT sha256(string_agg(p.digest,''::bytea ORDER BY page_no)) AS digest
    FROM tb.redaction_page p WHERE p.version_id=v.id
    HAVING count(*)=f.page_count AND max(page_no)=f.page_count
) pages ON true
WHERE r.evidence_ok AND r.image_ok AND r.reviewer_id<>d.owner_id AND isfinite(r.valid_until)
  AND NOT EXISTS (SELECT FROM tb.redaction_version newer
                  WHERE newer.document_id=v.document_id AND newer.revision>v.revision);

CREATE TABLE tb.proof_event (
    seq bigint PRIMARY KEY CHECK (seq>0),
    proof_id uuid NOT NULL REFERENCES tb.credential,
    kind text NOT NULL CHECK (kind IN ('ISSUE','SUSPEND','RESUME','REVOKE')),
    actor uuid NOT NULL REFERENCES tb.account,
    reason text NOT NULL CHECK (length(reason)<=300 AND (kind='ISSUE' OR length(btrim(reason))>0)),
    at_ms bigint NOT NULL CHECK (at_ms>0),
    key_id text NOT NULL CHECK (key_id ~ '^[A-Za-z0-9_-]{1,48}$'),
    previous_hash bytea NOT NULL CHECK (octet_length(previous_hash)=32),
    signature bytea NOT NULL CHECK (octet_length(signature)=64),
    event_hash bytea NOT NULL UNIQUE CHECK (octet_length(event_hash)=32)
);
CREATE UNIQUE INDEX proof_issue_once ON tb.proof_event(proof_id) WHERE kind='ISSUE';
CREATE INDEX proof_latest ON tb.proof_event(proof_id,seq DESC);
CREATE TRIGGER immutable_proof_event BEFORE UPDATE OR DELETE ON tb.proof_event
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();

-- A LEFT JOIN ensures a missing or mismatched source is visible to the verifier.
CREATE VIEW tb.proof_history AS
SELECT e.*, s.*, c.commitment
FROM tb.proof_event e
JOIN tb.credential c ON c.id=e.proof_id
LEFT JOIN tb.proof_source s ON s.version_id=c.review_version AND c.member_id=s.owner_id
    AND c.skill_code=s.skill_code AND c.level=s.requested_level
    AND c.evidence_sha256=s.evidence AND c.expires_at=s.expires_at;

-- Only the trusted signing connection may append, after Java verifies the signature.
CREATE FUNCTION tb.append_proof(p_version uuid, p_id uuid, p_seq bigint, p_kind text, p_actor uuid,
    p_reason text, p_ms bigint, p_key text, p_previous bytea, p_sig bytea, p_hash bytea)
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE s proof_source%ROWTYPE; last_kind text; tip proof_event%ROWTYPE;
BEGIN
    PERFORM pg_advisory_xact_lock(131013);
    SELECT * INTO tip FROM proof_event ORDER BY seq DESC LIMIT 1;
    IF p_seq<>coalesce(tip.seq,0)+1 OR p_previous<>coalesce(tip.event_hash,decode(repeat('00',32),'hex'))
        THEN RAISE EXCEPTION 'INVALID_PROOF_HEAD'; END IF;
    SELECT * INTO STRICT s FROM proof_source WHERE version_id=p_version;
    PERFORM 1 FROM account WHERE id=p_actor AND active AND role='ADMIN' AND id<>s.owner_id FOR SHARE;
    IF NOT FOUND THEN RAISE EXCEPTION 'INVALID_PROOF_ADMIN'; END IF;
    IF s.expires_at<=clock_timestamp()
        THEN RAISE EXCEPTION 'EXPIRED_PROOF'; END IF;
    IF p_kind='ISSUE' THEN
        INSERT INTO credential(id,member_id,skill_code,level,review_version,evidence_sha256,expires_at,commitment)
        VALUES(p_id,s.owner_id,s.skill_code,s.requested_level,s.version_id,s.evidence,s.expires_at,p_hash);
    ELSE
        SELECT e.kind INTO last_kind FROM proof_event e JOIN credential c ON c.id=e.proof_id
            WHERE c.id=p_id AND c.review_version=p_version ORDER BY seq DESC LIMIT 1;
        IF NOT FOUND OR last_kind='REVOKE' OR (p_kind='RESUME' AND last_kind<>'SUSPEND')
            OR (p_kind='SUSPEND' AND last_kind='SUSPEND') THEN RAISE EXCEPTION 'INVALID_PROOF_CHANGE'; END IF;
    END IF;
    INSERT INTO proof_event(seq,proof_id,kind,actor,reason,at_ms,key_id,previous_hash,signature,event_hash)
        VALUES(p_seq,p_id,p_kind,p_actor,p_reason,p_ms,p_key,p_previous,p_sig,p_hash);
END $$;

-- Projection for matching. The authoritative gates additionally require a fresh verification.
CREATE OR REPLACE VIEW tb.verified_skill AS
SELECT c.id,c.member_id,c.skill_code,c.level,c.expires_at
FROM tb.credential c JOIN tb.proof_source s ON c.review_version=s.version_id
JOIN tb.proof_event issued ON issued.proof_id=c.id AND issued.kind='ISSUE' AND issued.event_hash=c.commitment
JOIN LATERAL (SELECT kind FROM tb.proof_event WHERE proof_id=c.id ORDER BY seq DESC LIMIT 1) last_event
    ON last_event.kind IN ('ISSUE','RESUME')
WHERE c.member_id=s.owner_id AND c.skill_code=s.skill_code AND c.level=s.requested_level
    AND c.evidence_sha256=s.evidence AND c.expires_at=s.expires_at AND c.expires_at>clock_timestamp();

-- A one-call, transaction-bound permit. No user-settable custom session flags.
CREATE TABLE tb.proof_permit (xid xid8 PRIMARY KEY);
CREATE OR REPLACE FUNCTION tb.require_skill(p_worker uuid, p_skill text, p_level integer)
RETURNS uuid LANGUAGE plpgsql SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE v_id uuid;
BEGIN
    IF p_level=0 THEN RETURN NULL; END IF;
    IF NOT EXISTS (SELECT FROM proof_permit WHERE xid=pg_current_xact_id())
        THEN RAISE EXCEPTION 'SKILL_NOT_VERIFIED'; END IF;
    SELECT id INTO v_id FROM verified_skill
      WHERE member_id=p_worker AND skill_code=p_skill AND level>=p_level
      ORDER BY expires_at DESC,id LIMIT 1;
    IF NOT FOUND THEN RAISE EXCEPTION 'SKILL_NOT_VERIFIED'; END IF;
    RETURN v_id;
END $$;

-- Lock shared with Java's full replay and exclusive against append_proof.
CREATE FUNCTION tb.verified_job(p_head bytea, p_job uuid, p_worker uuid, p_key uuid, p_employer uuid)
RETURNS uuid LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE result uuid;
BEGIN
    PERFORM pg_advisory_xact_lock_shared(131013);
    IF p_head IS DISTINCT FROM coalesce((SELECT event_hash FROM proof_event ORDER BY seq DESC LIMIT 1),
        decode(repeat('00',32),'hex')) THEN RAISE EXCEPTION 'INVALID_PROOF_HEAD'; END IF;
    INSERT INTO proof_permit VALUES(pg_current_xact_id());
    IF p_key IS NULL AND p_employer IS NULL THEN
        PERFORM apply_for_job(p_worker,p_job);
    ELSIF p_key IS NOT NULL AND p_employer IS NOT NULL THEN
        result := hold(p_key,p_employer,p_job,p_worker);
    ELSE
        RAISE EXCEPTION 'INVALID_JOB_COMMAND';
    END IF;
    DELETE FROM proof_permit WHERE xid=pg_current_xact_id();
    RETURN result;
END $$;

REVOKE ALL ON tb.proof_permit,tb.proof_event,tb.proof_source,tb.proof_history FROM PUBLIC;
REVOKE ALL ON FUNCTION tb.append_proof(uuid,uuid,bigint,text,uuid,text,bigint,text,bytea,bytea,bytea),
    tb.verified_job(bytea,uuid,uuid,uuid,uuid) FROM PUBLIC;

-- Update only the original V3 FAQ. Its trigger also invalidates the old embedding.
UPDATE tb.search_doc SET body='Sau khi ADMIN duyệt và ký chứng thực, hệ thống kiểm tra chữ ký Ed25519, lịch sử sự kiện, kỹ năng, cấp độ và thời hạn khi ứng tuyển và trước lúc giữ tiền.',
    tags='chung chi xac thuc ky nang chu ky so ed25519'
WHERE kind='FAQ' AND title='Xác minh kỹ năng để nhận việc chuyên môn cao'
  AND body='Gửi bằng chứng cho người thẩm định. Sau khi hồ sơ được duyệt và sự kiện cấp trên blockchain đủ xác nhận, bạn có thể nhận việc đúng kỹ năng, đủ cấp và còn hạn.';
