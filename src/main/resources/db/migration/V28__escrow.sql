-- F13. Ký quỹ theo giá hai bên đã chốt. V2 giữ nguyên luật quyết toán, phí và phạt.
-- Một nơi duy nhất quyết định giá: đề xuất F03 đã chốt -> giá chốt ở V25 -> giá đăng tin.
CREATE FUNCTION tb.agreed_price(p_job uuid,p_worker uuid) RETURNS bigint
LANGUAGE sql STABLE SET search_path = pg_catalog,tb,pg_temp AS $$
    SELECT coalesce(
        (SELECT m.price FROM negotiation_message m JOIN job_submission s ON s.id=m.room_id
         WHERE s.job_id=p_job AND s.worker_id=p_worker AND m.status='ACCEPTED'),
        (SELECT price FROM offer WHERE job_id=p_job AND worker_id=p_worker AND accepted),
        (SELECT price FROM job WHERE id=p_job))
$$;

-- Giống tb.hold của V2, khác ba chỗ: khóa đơn ứng tuyển, lấy giá đã chốt, báo lỗi khi đã ký quỹ.
CREATE OR REPLACE FUNCTION tb.hold(p_key uuid,p_employer uuid,p_job uuid,p_worker uuid)
RETURNS uuid LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE
    j job%ROWTYPE;
    payer wallet%ROWTYPE;
    v_contract uuid := gen_random_uuid();
    v_escrow uuid;
    v_proof uuid;
    v_retry uuid;
    v_price bigint;
BEGIN
    v_retry := claim(p_key,v_contract,'HOLD',p_employer,jsonb_build_array(p_job,p_worker));
    IF v_retry IS NOT NULL THEN RETURN v_retry; END IF;
    SELECT * INTO j FROM job WHERE id=p_job AND employer_id=p_employer FOR UPDATE;
    IF NOT FOUND THEN RAISE EXCEPTION 'JOB_CLOSED_OR_FORBIDDEN'; END IF;
    IF EXISTS (SELECT FROM contract WHERE job_id=j.id) THEN RAISE EXCEPTION 'ALREADY_HELD'; END IF;
    IF NOT j.open THEN RAISE EXCEPTION 'JOB_CLOSED_OR_FORBIDDEN'; END IF;
    IF NOT EXISTS (SELECT FROM application WHERE job_id=j.id AND worker_id=p_worker)
        THEN RAISE EXCEPTION 'APPLICATION_REQUIRED'; END IF;
    -- Phòng chat F03 khóa cùng dòng này nên không ai chốt giá mới trong lúc ký quỹ.
    PERFORM FROM job_submission WHERE job_id=j.id AND worker_id=p_worker FOR UPDATE;
    v_price := agreed_price(j.id,p_worker);
    SELECT * INTO STRICT payer FROM wallet WHERE member_id=p_employer FOR UPDATE;
    v_proof := require_skill(p_worker,j.skill_code,j.required_level);
    IF payer.balance<0 THEN RAISE EXCEPTION 'REPAY_BEFORE_HIRING'; END IF;
    IF payer.balance-v_price < -payer.credit_limit THEN RAISE EXCEPTION 'CREDIT_LIMIT'; END IF;
    INSERT INTO contract(id,job_id,employer_id,worker_id,skill_code,required_level,credential_id,amount,policy_version)
        VALUES(v_contract,j.id,p_employer,p_worker,j.skill_code,j.required_level,v_proof,v_price,
               (SELECT max(version) FROM fee_policy));
    UPDATE job SET open=false WHERE id=j.id;
    INSERT INTO wallet(kind,contract_id) VALUES('ESCROW',v_contract) RETURNING id INTO v_escrow;
    INSERT INTO escrow(contract_id,state) VALUES(v_contract,'HELD');
    INSERT INTO transfer(request_id,reason,debit_id,credit_id,amount)
        VALUES(p_key,'HOLD',payer.id,v_escrow,v_price);
    RETURN v_contract;
END $$;

-- Mỗi đơn đã được chọn là một dòng. Chưa có hợp đồng thì trạng thái là READY (chờ ký quỹ).
CREATE VIEW tb.escrow_board AS
SELECT s.id AS submission_id,c.id AS contract_id,j.id AS job_id,j.title,j.required_level,
       j.employer_id,s.worker_id,pe.display_name AS employer_name,pw.display_name AS worker_name,
       coalesce(c.amount,tb.agreed_price(j.id,s.worker_id)) AS amount,
       coalesce(e.state,'READY') AS state,e.submitted_at,coalesce(e.penalty_due,0) AS penalty_due,
       p.reserved_bps,p.started_bps,p.submitted_bps,s.submitted_at AS applied_at
FROM tb.job_submission s
JOIN tb.job j ON j.id=s.job_id
JOIN tb.member_profile pe ON pe.member_id=j.employer_id
JOIN tb.member_profile pw ON pw.member_id=s.worker_id
LEFT JOIN tb.contract c ON c.job_id=j.id AND c.worker_id=s.worker_id
LEFT JOIN tb.escrow e ON e.contract_id=c.id
JOIN tb.fee_policy p ON p.version=coalesce(c.policy_version,(SELECT max(version) FROM tb.fee_policy))
WHERE s.status='ACCEPTED';
REVOKE ALL ON FUNCTION tb.agreed_price(uuid,uuid) FROM PUBLIC;
