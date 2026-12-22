-- F11. Tài liệu riêng chưa phải là chứng thực trong tb.credential của V1.
CREATE TABLE tb.credential_document (
    id uuid PRIMARY KEY,
    owner_id uuid NOT NULL REFERENCES tb.account(id),
    title text NOT NULL CHECK (length(btrim(title)) BETWEEN 1 AND 120),
    skill_code text NOT NULL REFERENCES tb.skill(code),
    requested_level smallint NOT NULL CHECK (requested_level BETWEEN 1 AND 3),
    status text NOT NULL DEFAULT 'PRIVATE' CHECK (status = 'PRIVATE'),
    created_at timestamptz NOT NULL DEFAULT clock_timestamp()
);
CREATE INDEX credential_by_owner ON tb.credential_document (owner_id, created_at DESC, id DESC);
CREATE INDEX credential_by_time ON tb.credential_document (created_at DESC, id DESC);

-- V1 của tệp là bản gốc. Không lưu tên tệp, đường dẫn hoặc khóa mã hóa.
CREATE TABLE tb.credential_file (
    document_id uuid NOT NULL REFERENCES tb.credential_document(id),
    version integer NOT NULL CHECK (version > 0),
    media_type text NOT NULL CHECK (media_type IN ('application/pdf','image/png','image/jpeg')),
    byte_count integer NOT NULL CHECK (byte_count BETWEEN 1 AND 5242880),
    page_count integer NOT NULL CHECK (page_count BETWEEN 1 AND 10),
    sha256 bytea NOT NULL CHECK (octet_length(sha256) = 32),
    nonce bytea NOT NULL UNIQUE CHECK (octet_length(nonce) = 12),
    ciphertext bytea NOT NULL CHECK (octet_length(ciphertext) = byte_count + 16),
    PRIMARY KEY (document_id,version),
    CHECK (media_type = 'application/pdf' OR page_count = 1)
);
CREATE TABLE tb.credential_access_log (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id uuid NOT NULL REFERENCES tb.account(id),
    document_id uuid REFERENCES tb.credential_document(id),
    action text NOT NULL CHECK (action IN ('UPLOAD','DETAIL','ORIGINAL','PREVIEW','ADMIN_LIST','MY_LIST')),
    allowed boolean NOT NULL,
    occurred_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK ((action IN ('ADMIN_LIST','MY_LIST')) = (document_id IS NULL))
);
CREATE INDEX credential_history ON tb.credential_access_log(document_id, occurred_at DESC);
CREATE TRIGGER immutable_credential_file BEFORE UPDATE OR DELETE ON tb.credential_file
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();
CREATE TRIGGER immutable_credential_log BEFORE UPDATE OR DELETE ON tb.credential_access_log
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();
REVOKE ALL ON tb.credential_document,tb.credential_file,tb.credential_access_log FROM PUBLIC;
