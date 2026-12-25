CREATE TABLE tb.report (
    contract_id uuid NOT NULL REFERENCES tb.contract, reporter_id uuid NOT NULL REFERENCES tb.member,
    reason text NOT NULL CHECK (length(btrim(reason)) BETWEEN 10 AND 1000),
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY (contract_id,reporter_id));
CREATE FUNCTION tb.report_contract(p_contract uuid,p_reporter uuid,p_reason text) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    INSERT INTO report(contract_id,reporter_id,reason)
    SELECT id,p_reporter,p_reason FROM contract WHERE id=p_contract AND p_reporter IN (employer_id,worker_id);
    IF NOT FOUND THEN RAISE EXCEPTION 'REPORT_NOT_ALLOWED'; END IF;
END $$;
REVOKE ALL ON FUNCTION tb.report_contract(uuid,uuid,text) FROM PUBLIC;
