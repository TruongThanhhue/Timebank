-- Sửa theo báo cáo kiểm thử ngày 26/12/2026 (mã lỗi B01, B02, B04, B05, R12).

-- R12. Ghi số migration đã cài để lần nâng cấp sau tự biết bắt đầu từ đâu.
-- Từ V42, mỗi migration mở đầu bằng: INSERT INTO tb.schema_version VALUES (<số của nó>);
CREATE TABLE tb.schema_version (version integer PRIMARY KEY, installed_at timestamptz NOT NULL DEFAULT clock_timestamp());
INSERT INTO tb.schema_version VALUES (41);
REVOKE ALL ON tb.schema_version FROM PUBLIC;

-- B01. Ngày quá xa làm view tb.proof_source lỗi cho mọi người khi cộng thêm một ngày.
-- NOT VALID chỉ chặn dòng mới, để database đã có dòng hỏng vẫn nâng cấp được. View bỏ qua các dòng hỏng đó.
ALTER TABLE tb.redaction_decision ADD CONSTRAINT valid_until_in_range CHECK (valid_until < '2200-01-01') NOT VALID;
CREATE OR REPLACE VIEW tb.proof_source AS
SELECT v.id AS version_id, v.document_id, v.revision, d.owner_id, d.skill_code, d.requested_level,
       f.sha256 AS evidence, pages.digest AS redacted, r.reviewer_id, r.issuer,
       (r.valid_until+1)::timestamp AT TIME ZONE 'Asia/Ho_Chi_Minh' AS expires_at
FROM tb.redaction_version v
JOIN tb.credential_document d ON d.id=v.document_id
JOIN tb.credential_file f ON f.document_id=d.id AND f.version=1
JOIN tb.redaction_decision r ON r.version_id=v.id AND r.valid_until < '10000-01-01'
JOIN LATERAL (
    SELECT sha256(string_agg(p.digest,''::bytea ORDER BY page_no)) AS digest
    FROM tb.redaction_page p WHERE p.version_id=v.id
    HAVING count(*)=f.page_count AND max(page_no)=f.page_count
) pages ON true
WHERE r.evidence_ok AND r.image_ok AND r.reviewer_id<>d.owner_id AND isfinite(r.valid_until)
  AND NOT EXISTS (SELECT FROM tb.redaction_version newer
                  WHERE newer.document_id=v.document_id AND newer.revision>v.revision);

-- B02. Hủy tài khoản thì đơn đang chờ ở các tin của mình thành REJECTED, giống khi tự đóng tin.
CREATE OR REPLACE FUNCTION tb.close_account(p_member uuid) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    UPDATE account SET active=false,closed_at=clock_timestamp() WHERE id=p_member AND active;
    IF NOT FOUND THEN RAISE EXCEPTION 'FORBIDDEN'; END IF;
    IF (SELECT balance FROM wallet WHERE member_id=p_member)<0 THEN RAISE EXCEPTION 'DEBT_OPEN'; END IF;
    IF EXISTS (SELECT FROM contract c JOIN escrow e ON e.contract_id=c.id
               WHERE p_member IN (c.employer_id,c.worker_id) AND e.closed_at IS NULL)
        THEN RAISE EXCEPTION 'ESCROW_OPEN'; END IF;
    UPDATE job SET open=false WHERE employer_id=p_member AND open;
    UPDATE job_submission s SET status='REJECTED' FROM job j
        WHERE j.id=s.job_id AND j.employer_id=p_member AND s.status='SUBMITTED';
END $$;
-- Đơn đã kẹt từ trước cũng được gỡ.
UPDATE tb.job_submission s SET status='REJECTED' FROM tb.job j JOIN tb.account a ON a.id=j.employer_id
    WHERE j.id=s.job_id AND a.closed_at IS NOT NULL AND s.status='SUBMITTED';

-- B04, B05. Mã xác minh email và mã đặt lại mật khẩu không còn hủy hay chặn lẫn nhau.
ALTER TABLE tb.password_reset_token ADD COLUMN kind text NOT NULL DEFAULT 'RESET' CHECK (kind IN ('RESET','VERIFY'));
