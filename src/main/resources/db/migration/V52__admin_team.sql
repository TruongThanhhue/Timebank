-- V52. Xóa mềm giữ nguyên tham chiếu của quyết định duyệt, giao dịch và tin nhắn.
INSERT INTO tb.schema_version VALUES (52);
ALTER TABLE tb.account
    ADD COLUMN admin_removed_at timestamptz,
    ADD COLUMN admin_removed_by uuid REFERENCES tb.account(id),
    ADD CONSTRAINT removed_admin_inactive CHECK (
      (admin_removed_at IS NULL AND admin_removed_by IS NULL) OR
      (admin_removed_at IS NOT NULL AND admin_removed_by IS NOT NULL AND admin_removed_by <> id
       AND NOT active AND closed_at IS NULL AND role = 'USER'));

CREATE FUNCTION tb.remove_admin(p_actor uuid, p_id uuid) RETURNS boolean
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog, pg_temp AS $$
BEGIN
    IF p_actor = p_id THEN RETURN false; END IF;
    -- Cùng thứ tự khóa cho cả hai hướng. Người ra lệnh phải vẫn là ADMIN sau khi chờ.
    PERFORM id FROM tb.account WHERE id IN (p_actor,p_id) ORDER BY id FOR UPDATE;
    IF NOT EXISTS (SELECT FROM tb.account WHERE id=p_actor AND role='ADMIN' AND active)
       OR NOT EXISTS (SELECT FROM tb.account WHERE id=p_id AND role='ADMIN' AND active)
       THEN RETURN false; END IF;
    IF EXISTS (SELECT FROM tb.wallet WHERE member_id=p_id AND balance<0)
       OR EXISTS (SELECT FROM tb.contract c JOIN tb.escrow e ON e.contract_id=c.id
                  WHERE p_id IN (c.employer_id,c.worker_id) AND e.closed_at IS NULL)
       THEN RETURN false; END IF;

    UPDATE tb.account SET role='USER', active=false, closed_at=NULL, new_email=NULL,
        admin_removed_at=clock_timestamp(), admin_removed_by=p_actor WHERE id=p_id;
    UPDATE tb.password_reset_token SET used_at=clock_timestamp() WHERE member_id=p_id AND used_at IS NULL;
    PERFORM tb.stop_account(p_id);
    RETURN true;
END $$;
REVOKE ALL ON FUNCTION tb.remove_admin(uuid,uuid) FROM PUBLIC;

-- Chỉ mở lại tài khoản bị khóa thông thường. Xóa quản trị viên không phải khóa do vi phạm.
CREATE OR REPLACE FUNCTION tb.unlock_account(p_admin uuid,p_member uuid) RETURNS boolean
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    UPDATE account SET active=true WHERE id=p_member AND NOT active AND closed_at IS NULL
        AND admin_removed_at IS NULL
        AND EXISTS (SELECT FROM account WHERE id=p_admin AND active AND role='ADMIN');
    IF NOT FOUND THEN RETURN false; END IF;
    INSERT INTO notification(member_id,body) VALUES(p_member,'Quản trị viên đã mở khóa tài khoản của bạn.');
    RETURN true;
END $$;

CREATE TABLE tb.admin_message (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sender_id uuid NOT NULL REFERENCES tb.account(id),
    recipient_id uuid NOT NULL REFERENCES tb.account(id),
    body text NOT NULL CHECK (char_length(body) BETWEEN 1 AND 2000),
    sent_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK (sender_id <> recipient_id)
);
CREATE INDEX admin_message_pair ON tb.admin_message
    (least(sender_id,recipient_id), greatest(sender_id,recipient_id), id DESC);
REVOKE ALL ON tb.admin_message FROM PUBLIC;
