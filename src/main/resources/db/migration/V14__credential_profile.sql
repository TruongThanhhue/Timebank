-- Consent applies to one signed revision and one proof event. No row means private.
-- Neither issuance nor the right to take a job depends on these rows.
CREATE TABLE tb.profile_consent (
    document_id uuid NOT NULL REFERENCES tb.credential_document,
    change_no bigint NOT NULL CHECK (change_no>0),
    owner_id uuid NOT NULL REFERENCES tb.account,
    version_id uuid NOT NULL REFERENCES tb.redaction_decision,
    proof_id uuid NOT NULL REFERENCES tb.credential,
    proof_seq bigint NOT NULL REFERENCES tb.proof_event,
    share_id uuid NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    enabled boolean NOT NULL,
    changed_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY(document_id,change_no)
);
CREATE INDEX consent_by_owner ON tb.profile_consent(owner_id,document_id,change_no DESC);

CREATE FUNCTION tb.validate_consent() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE prior profile_consent%ROWTYPE;
BEGIN
    PERFORM pg_advisory_xact_lock(hashtextextended(NEW.owner_id::text,1411));
    SELECT * INTO prior FROM profile_consent WHERE document_id=NEW.document_id
        ORDER BY change_no DESC LIMIT 1;
    IF NEW.change_no<>coalesce(prior.change_no,0)+1 THEN RAISE EXCEPTION 'STALE_CONSENT'; END IF;
    IF NEW.enabled THEN
        PERFORM pg_advisory_xact_lock_shared(131013);
        IF NOT EXISTS (
            SELECT FROM verified_skill s JOIN credential c ON c.id=s.id
            JOIN redaction_version v ON v.id=c.review_version
            JOIN credential_document d ON d.id=v.document_id
            JOIN account a ON a.id=d.owner_id
            WHERE c.id=NEW.proof_id AND v.id=NEW.version_id AND d.id=NEW.document_id
              AND a.active AND a.id=NEW.owner_id AND s.member_id=a.id
              AND NEW.proof_seq=(SELECT max(seq) FROM proof_event WHERE proof_id=c.id)
        ) THEN RAISE EXCEPTION 'INVALID_CONSENT'; END IF;
    -- Withdrawal must still work when proofs are inactive or verification is offline.
    ELSIF prior.enabled IS DISTINCT FROM true OR
          (prior.owner_id,prior.version_id,prior.proof_id,prior.proof_seq) IS DISTINCT FROM
          (NEW.owner_id,NEW.version_id,NEW.proof_id,NEW.proof_seq)
    THEN RAISE EXCEPTION 'INVALID_WITHDRAWAL'; END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER validate_consent BEFORE INSERT ON tb.profile_consent
    FOR EACH ROW EXECUTE FUNCTION tb.validate_consent();
CREATE TRIGGER immutable_consent BEFORE UPDATE OR DELETE ON tb.profile_consent
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();

-- This projection narrows candidates. Java must also verify signatures and checkpoints.
CREATE VIEW tb.shared_credential AS
SELECT consent.*, f.page_count, sk.label
FROM tb.profile_consent consent
JOIN tb.account a ON a.id=consent.owner_id AND a.active
JOIN tb.verified_skill vs ON vs.id=consent.proof_id AND vs.member_id=a.id
JOIN tb.skill sk ON sk.code=vs.skill_code
JOIN tb.credential_file f ON f.document_id=consent.document_id AND f.version=1
WHERE consent.enabled
  AND NOT EXISTS (SELECT FROM tb.profile_consent newer
        WHERE newer.document_id=consent.document_id AND newer.change_no>consent.change_no)
  AND consent.proof_seq=(SELECT max(seq) FROM tb.proof_event WHERE proof_id=consent.proof_id);

REVOKE ALL ON tb.profile_consent,tb.shared_credential FROM PUBLIC;
REVOKE ALL ON FUNCTION tb.validate_consent() FROM PUBLIC;
