-- Additive upgrade. Only this function may grant ADMIN to a newly created account.
INSERT INTO tb.schema_version VALUES (51);

CREATE TABLE tb.admin_creation (
    member_id uuid PRIMARY KEY REFERENCES tb.account(id),
    created_by uuid NOT NULL REFERENCES tb.account(id),
    created_at timestamptz NOT NULL DEFAULT now(),
    CHECK (member_id <> created_by)
);
REVOKE ALL ON tb.admin_creation FROM PUBLIC;

CREATE FUNCTION tb.create_admin_account(p_actor uuid, p_id uuid, p_email text, p_hash text)
RETURNS boolean LANGUAGE plpgsql SECURITY DEFINER
SET search_path = pg_catalog, pg_temp AS $$
BEGIN
    PERFORM 1 FROM tb.account WHERE id = p_actor AND active AND role = 'ADMIN' FOR UPDATE;
    IF NOT FOUND THEN RETURN false; END IF;

    -- V10 requires USER on insertion. Never promote an existing row, even on a duplicate email.
    INSERT INTO tb.member(id) VALUES (p_id);
    INSERT INTO tb.account(id, email, password_hash, created_at) VALUES (p_id, p_email, p_hash, now());
    UPDATE tb.account SET role = 'ADMIN' WHERE id = p_id;
    INSERT INTO tb.admin_creation(member_id, created_by) VALUES (p_id, p_actor);
    RETURN true;
END $$;

REVOKE ALL ON FUNCTION tb.create_admin_account(uuid,uuid,text,text) FROM PUBLIC;
