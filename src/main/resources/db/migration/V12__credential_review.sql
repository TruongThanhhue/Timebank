-- Review is private. No publication, skill award or change to V1/V5.
CREATE TABLE tb.redaction_version (
    id uuid PRIMARY KEY,
    document_id uuid NOT NULL REFERENCES tb.credential_document(id),
    revision integer NOT NULL CHECK (revision > 0),
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    UNIQUE (document_id, revision)
);
CREATE TABLE tb.redaction_page (
    version_id uuid NOT NULL REFERENCES tb.redaction_version(id),
    page_no smallint NOT NULL CHECK (page_no BETWEEN 1 AND 10),
    digest bytea NOT NULL CHECK (octet_length(digest)=32),
    nonce bytea NOT NULL UNIQUE CHECK (octet_length(nonce)=12),
    ciphertext bytea NOT NULL CHECK (octet_length(ciphertext)>16),
    PRIMARY KEY (version_id,page_no)
);
-- Records which page was served, not how long a person looked at it.
CREATE TABLE tb.redaction_seen (
    version_id uuid NOT NULL,
    page_no smallint NOT NULL,
    viewer_id uuid NOT NULL REFERENCES tb.account(id),
    original boolean NOT NULL,
    seen_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY(version_id,page_no,viewer_id,original),
    FOREIGN KEY(version_id,page_no) REFERENCES tb.redaction_page(version_id,page_no)
);
CREATE TABLE tb.redaction_submission (
    version_id uuid PRIMARY KEY REFERENCES tb.redaction_version(id),
    submitted_at timestamptz NOT NULL DEFAULT clock_timestamp()
);
CREATE TABLE tb.redaction_decision (
    version_id uuid PRIMARY KEY REFERENCES tb.redaction_submission(version_id),
    reviewer_id uuid NOT NULL REFERENCES tb.account(id),
    evidence_ok boolean NOT NULL,
    image_ok boolean NOT NULL,
    issuer text NOT NULL CHECK (length(issuer)<=120),
    valid_until date,
    feedback text NOT NULL CHECK (length(feedback)<=500),
    decided_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK (NOT evidence_ok OR (length(btrim(issuer))>0 AND valid_until IS NOT NULL)),
    CHECK ((evidence_ok AND image_ok) OR length(btrim(feedback))>0)
);

CREATE VIEW tb.latest_redaction WITH (security_invoker=true) AS
SELECT DISTINCT ON (v.document_id) v.document_id,v.id,v.revision,
    CASE WHEN s.version_id IS NULL THEN 'DRAFT'
         WHEN d.version_id IS NULL THEN 'PENDING'
         WHEN d.evidence_ok AND d.image_ok THEN 'APPROVED'
         ELSE 'RETURNED' END AS review_state,
    d.decided_at,d.evidence_ok,d.image_ok,d.issuer,d.valid_until,d.feedback
FROM tb.redaction_version v
LEFT JOIN tb.redaction_submission s ON s.version_id=v.id
LEFT JOIN tb.redaction_decision d ON d.version_id=v.id
ORDER BY v.document_id,v.revision DESC;

CREATE FUNCTION tb.validate_redaction_decision() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    IF NOT EXISTS (SELECT FROM tb.redaction_version v
        JOIN tb.credential_document d ON d.id=v.document_id
        JOIN tb.account a ON a.id=NEW.reviewer_id
        WHERE v.id=NEW.version_id AND d.owner_id<>a.id AND a.role='ADMIN')
    THEN RAISE EXCEPTION 'Invalid reviewer'; END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER validate_redaction_decision BEFORE INSERT ON tb.redaction_decision
    FOR EACH ROW EXECUTE FUNCTION tb.validate_redaction_decision();
CREATE TRIGGER immutable_redaction_version BEFORE UPDATE OR DELETE ON tb.redaction_version
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();
CREATE TRIGGER immutable_redaction_page BEFORE UPDATE OR DELETE ON tb.redaction_page
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();
CREATE TRIGGER immutable_redaction_submission BEFORE UPDATE OR DELETE ON tb.redaction_submission
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();
CREATE TRIGGER immutable_redaction_decision BEFORE UPDATE OR DELETE ON tb.redaction_decision
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();
REVOKE ALL ON tb.redaction_version,tb.redaction_page,tb.redaction_submission,tb.redaction_decision FROM PUBLIC;
REVOKE ALL ON tb.redaction_seen,tb.latest_redaction FROM PUBLIC;
REVOKE ALL ON FUNCTION tb.validate_redaction_decision() FROM PUBLIC;
