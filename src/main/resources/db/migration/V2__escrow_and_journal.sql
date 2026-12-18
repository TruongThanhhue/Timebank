-- Số nguyên TimeCoin. bps = phần vạn. Bảng chính sách có phiên bản, chỉ được thêm.
CREATE TABLE tb.fee_policy (
    version integer PRIMARY KEY CHECK (version > 0),
    fee_bps integer NOT NULL CHECK (fee_bps BETWEEN 300 AND 500),
    reserved_bps integer NOT NULL,
    started_bps integer NOT NULL,
    submitted_bps integer NOT NULL,
    CHECK (0 <= reserved_bps AND reserved_bps <= started_bps
           AND started_bps <= submitted_bps AND submitted_bps <= 10000)
);
-- Mẫu cho đồ án, cần thống nhất trước khi sử dụng thực tế.
INSERT INTO tb.fee_policy VALUES (1,400,0,1000,3000);
CREATE TRIGGER immutable_policy BEFORE UPDATE OR DELETE ON tb.fee_policy
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();

CREATE TABLE tb.contract (
    id uuid PRIMARY KEY,
    job_id uuid NOT NULL UNIQUE,
    employer_id uuid NOT NULL REFERENCES tb.member,
    worker_id uuid NOT NULL REFERENCES tb.member,
    skill_code text NOT NULL,
    required_level smallint NOT NULL,
    credential_id uuid REFERENCES tb.credential,
    amount bigint NOT NULL CHECK (amount > 0),
    policy_version integer NOT NULL REFERENCES tb.fee_policy,
    signed_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    FOREIGN KEY(job_id,worker_id) REFERENCES tb.application(job_id,worker_id),
    FOREIGN KEY(job_id,employer_id,amount,skill_code,required_level)
        REFERENCES tb.job(id,employer_id,price,skill_code,required_level),
    CHECK (employer_id <> worker_id),
    CHECK ((required_level = 0) = (credential_id IS NULL))
);
CREATE TRIGGER immutable_contract BEFORE UPDATE OR DELETE ON tb.contract
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();

CREATE TABLE tb.wallet (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    kind text NOT NULL CHECK (kind IN ('MEMBER','ESCROW','TREASURY')),
    member_id uuid UNIQUE REFERENCES tb.member,
    contract_id uuid UNIQUE REFERENCES tb.contract,
    balance bigint NOT NULL DEFAULT 0,
    credit_limit integer NOT NULL DEFAULT 0 CHECK (credit_limit BETWEEN 0 AND 100),
    CHECK ((kind='MEMBER') = (member_id IS NOT NULL)),
    CHECK ((kind='ESCROW') = (contract_id IS NOT NULL)),
    CHECK (kind='MEMBER' OR credit_limit=0),
    CHECK (balance >= -credit_limit)
);
CREATE UNIQUE INDEX one_treasury ON tb.wallet(kind) WHERE kind='TREASURY';
INSERT INTO tb.wallet(kind) VALUES ('TREASURY');
INSERT INTO tb.wallet(kind,member_id,credit_limit) SELECT 'MEMBER',id,100 FROM tb.member;
CREATE FUNCTION tb.open_wallet() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    INSERT INTO wallet(kind,member_id,credit_limit) VALUES('MEMBER',NEW.id,100);
    RETURN NEW;
END $$;
CREATE TRIGGER new_member AFTER INSERT ON tb.member FOR EACH ROW EXECUTE FUNCTION tb.open_wallet();

CREATE TABLE tb.escrow (
    contract_id uuid PRIMARY KEY REFERENCES tb.contract,
    state text NOT NULL CHECK (state IN ('HELD','STARTED','SUBMITTED','FROZEN',
                                          'RELEASED','REFUNDED','CANCELLED','RESOLVED')),
    started_at timestamptz,
    submitted_at timestamptz,
    evidence_id uuid,
    disputed_at timestamptz,
    closed_at timestamptz,
    fee bigint NOT NULL DEFAULT 0 CHECK (fee >= 0),
    penalty_due bigint NOT NULL DEFAULT 0 CHECK (penalty_due >= 0),
    penalty_paid bigint NOT NULL DEFAULT 0 CHECK (penalty_paid BETWEEN 0 AND penalty_due),
    CHECK ((state IN ('RELEASED','REFUNDED','CANCELLED','RESOLVED')) = (closed_at IS NOT NULL)),
    CHECK ((submitted_at IS NULL) = (evidence_id IS NULL)),
    CHECK (state <> 'SUBMITTED' OR submitted_at IS NOT NULL),
    CHECK (state <> 'FROZEN' OR disputed_at IS NOT NULL)
);
CREATE INDEX auto_release_queue ON tb.escrow(submitted_at) WHERE state='SUBMITTED';

-- Nhật ký lệnh cũng là khóa retry. Nó nằm cùng giao dịch với biến động số dư.
CREATE TABLE tb.command (
    request_id uuid PRIMARY KEY,
    contract_id uuid NOT NULL REFERENCES tb.contract DEFERRABLE INITIALLY DEFERRED,
    action text NOT NULL CHECK (action IN ('HOLD','START','SUBMIT','DISPUTE','ACCEPT',
                                           'AUTO_RELEASE','REFUND','CANCEL','RESOLVE')),
    actor_id uuid REFERENCES tb.member,
    arguments jsonb NOT NULL,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    CHECK ((action='AUTO_RELEASE') = (actor_id IS NULL))
);
CREATE INDEX command_audit ON tb.command(contract_id,created_at);
CREATE UNIQUE INDEX single_settlement ON tb.command(contract_id)
    WHERE action IN ('ACCEPT','AUTO_RELEASE','REFUND','CANCEL','RESOLVE');
CREATE TRIGGER immutable_command BEFORE UPDATE OR DELETE ON tb.command
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();

-- Mỗi dòng luôn có hai vế bằng nhau. Một lệnh có thể tạo nhiều dòng.
CREATE TABLE tb.transfer (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    request_id uuid NOT NULL REFERENCES tb.command,
    reason text NOT NULL CHECK (reason IN ('HOLD','PAYOUT','FEE','REFUND','PENALTY')),
    debit_id uuid NOT NULL REFERENCES tb.wallet,
    credit_id uuid NOT NULL REFERENCES tb.wallet,
    amount bigint NOT NULL CHECK (amount > 0),
    CHECK (debit_id <> credit_id),
    UNIQUE(request_id,reason)
);
CREATE INDEX transfer_from ON tb.transfer(debit_id,id);
CREATE INDEX transfer_to ON tb.transfer(credit_id,id);
CREATE TRIGGER immutable_transfer BEFORE UPDATE OR DELETE ON tb.transfer
    FOR EACH ROW EXECUTE FUNCTION tb.immutable_row();

CREATE VIEW tb.posting AS
    SELECT id,request_id,reason,debit_id AS wallet_id,-amount AS delta FROM tb.transfer
    UNION ALL
    SELECT id,request_id,reason,credit_id,amount FROM tb.transfer;

CREATE VIEW tb.wallet_audit AS
    SELECT w.id,w.kind,w.balance,coalesce(sum(p.delta),0) AS journal_balance
    FROM tb.wallet w LEFT JOIN tb.posting p ON p.wallet_id=w.id GROUP BY w.id;

CREATE FUNCTION tb.apply_transfer() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    UPDATE wallet SET balance=balance-NEW.amount WHERE id=NEW.debit_id;
    UPDATE wallet SET balance=balance+NEW.amount WHERE id=NEW.credit_id;
    RETURN NEW;
END $$;
CREATE TRIGGER book AFTER INSERT ON tb.transfer FOR EACH ROW EXECUTE FUNCTION tb.apply_transfer();

CREATE FUNCTION tb.claim(p_key uuid,p_contract uuid,p_action text,p_actor uuid,p_args jsonb)
RETURNS uuid LANGUAGE plpgsql SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE old_command command%ROWTYPE;
BEGIN
    PERFORM pg_advisory_xact_lock(hashtextextended(p_key::text,0));
    SELECT * INTO old_command FROM command WHERE request_id=p_key;
    IF FOUND THEN
        IF old_command.action IS DISTINCT FROM p_action OR old_command.actor_id IS DISTINCT FROM p_actor
           OR old_command.arguments IS DISTINCT FROM p_args
           OR (p_action<>'HOLD' AND old_command.contract_id IS DISTINCT FROM p_contract)
        THEN RAISE EXCEPTION 'IDEMPOTENCY_CONFLICT'; END IF;
        RETURN old_command.contract_id;
    END IF;
    IF p_action<>'HOLD' AND EXISTS (
        SELECT FROM escrow WHERE contract_id=p_contract AND closed_at IS NOT NULL
    ) THEN RAISE EXCEPTION 'ALREADY_SETTLED'; END IF;
    INSERT INTO command(request_id,contract_id,action,actor_id,arguments)
        VALUES(p_key,p_contract,p_action,p_actor,p_args);
    RETURN NULL;
END $$;

-- Lệnh chốt việc chỉ do backend gọi sau khi có đồng ý của hai bên.
CREATE FUNCTION tb.hold(p_key uuid,p_employer uuid,p_job uuid,p_worker uuid)
RETURNS uuid LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE
    j job%ROWTYPE;
    payer wallet%ROWTYPE;
    v_contract uuid := gen_random_uuid();
    v_escrow uuid;
    v_proof uuid;
    v_retry uuid;
BEGIN
    v_retry := claim(p_key,v_contract,'HOLD',p_employer,jsonb_build_array(p_job,p_worker));
    IF v_retry IS NOT NULL THEN RETURN v_retry; END IF;
    SELECT * INTO j FROM job WHERE id=p_job AND open AND employer_id=p_employer FOR UPDATE;
    IF NOT FOUND THEN RAISE EXCEPTION 'JOB_CLOSED_OR_FORBIDDEN'; END IF;
    IF NOT EXISTS (SELECT FROM application WHERE job_id=j.id AND worker_id=p_worker)
        THEN RAISE EXCEPTION 'APPLICATION_REQUIRED'; END IF;
    SELECT * INTO STRICT payer FROM wallet WHERE member_id=p_employer FOR UPDATE;
    v_proof := require_skill(p_worker,j.skill_code,j.required_level);
    IF payer.balance<0 THEN RAISE EXCEPTION 'REPAY_BEFORE_HIRING'; END IF;
    IF payer.balance-j.price < -payer.credit_limit THEN RAISE EXCEPTION 'CREDIT_LIMIT'; END IF;
    INSERT INTO contract(id,job_id,employer_id,worker_id,skill_code,required_level,credential_id,amount,policy_version)
        VALUES(v_contract,j.id,p_employer,p_worker,j.skill_code,j.required_level,v_proof,j.price,
               (SELECT max(version) FROM fee_policy));
    UPDATE job SET open=false WHERE id=j.id;
    INSERT INTO wallet(kind,contract_id) VALUES('ESCROW',v_contract) RETURNING id INTO v_escrow;
    INSERT INTO escrow(contract_id,state) VALUES(v_contract,'HELD');
    INSERT INTO transfer(request_id,reason,debit_id,credit_id,amount)
        VALUES(p_key,'HOLD',payer.id,v_escrow,j.price);
    RETURN v_contract;
END $$;

-- SUBMIT là xác nhận của người làm, kèm mã bằng chứng do F14 kiểm tra.
CREATE FUNCTION tb.progress(p_key uuid,p_actor uuid,p_contract uuid,p_action text,p_evidence uuid DEFAULT NULL)
RETURNS uuid LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE
    c contract%ROWTYPE;
    e escrow%ROWTYPE;
BEGIN
    IF p_action IS NULL OR p_action NOT IN ('START','SUBMIT','DISPUTE')
       OR ((p_action='START') <> (p_evidence IS NULL))
    THEN RAISE EXCEPTION 'INVALID_PROGRESS'; END IF;
    IF claim(p_key,p_contract,p_action,p_actor,jsonb_build_array(p_evidence)) IS NOT NULL
        THEN RETURN p_contract; END IF;
    SELECT * INTO STRICT c FROM contract WHERE id=p_contract;
    SELECT * INTO STRICT e FROM escrow WHERE contract_id=p_contract FOR UPDATE;
    IF p_actor NOT IN (c.worker_id,c.employer_id) OR (p_action<>'DISPUTE' AND p_actor<>c.worker_id)
        THEN RAISE EXCEPTION 'FORBIDDEN'; END IF;
    IF p_action='START' AND e.state='HELD' THEN
        UPDATE escrow SET state='STARTED',started_at=clock_timestamp() WHERE contract_id=p_contract;
    ELSIF p_action='SUBMIT' AND e.state='STARTED' THEN
        UPDATE escrow SET state='SUBMITTED',submitted_at=clock_timestamp(),evidence_id=p_evidence
            WHERE contract_id=p_contract;
    ELSIF p_action='DISPUTE' AND e.state IN ('HELD','STARTED','SUBMITTED') THEN
        UPDATE escrow SET state='FROZEN',disputed_at=clock_timestamp() WHERE contract_id=p_contract;
    ELSE RAISE EXCEPTION 'INVALID_PROGRESS'; END IF;
    RETURN p_contract;
END $$;

-- Hàm nội bộ. Chỉ cấp quyền cho các hàm bao theo vai trò ở dưới.
CREATE FUNCTION tb.settle(p_key uuid,p_actor uuid,p_contract uuid,p_action text,
                          p_worker_award bigint,p_case uuid)
RETURNS uuid LANGUAGE plpgsql SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE
    c contract%ROWTYPE;
    e escrow%ROWTYPE;
    policy fee_policy%ROWTYPE;
    payer wallet%ROWTYPE;
    worker wallet%ROWTYPE;
    vault wallet%ROWTYPE;
    treasury uuid;
    refund bigint := 0;
    payout bigint := 0;
    charge bigint := 0;
    due bigint := 0;
    paid bigint := 0;
    new_state text;
BEGIN
    SELECT * INTO STRICT c FROM contract WHERE id=p_contract;
    SELECT * INTO STRICT e FROM escrow WHERE contract_id=p_contract FOR UPDATE;
    IF claim(p_key,p_contract,p_action,p_actor,jsonb_build_array(p_worker_award,p_case)) IS NOT NULL
        THEN RETURN p_contract; END IF;
    SELECT * INTO STRICT policy FROM fee_policy WHERE version=c.policy_version;
    IF e.closed_at IS NOT NULL THEN RAISE EXCEPTION 'ALREADY_SETTLED'; END IF;
    IF e.state='FROZEN' AND p_action<>'RESOLVE' THEN RAISE EXCEPTION 'FUNDS_FROZEN'; END IF;

    -- Cùng thứ tự khóa cho cả hai bên. Quỹ phí chỉ có thể nhận, khóa sau cùng.
    PERFORM id FROM wallet WHERE member_id IN (c.employer_id,c.worker_id)
        OR contract_id=p_contract ORDER BY id FOR UPDATE;
    SELECT * INTO STRICT payer FROM wallet WHERE member_id=c.employer_id;
    SELECT * INTO STRICT worker FROM wallet WHERE member_id=c.worker_id;
    SELECT * INTO STRICT vault FROM wallet WHERE contract_id=p_contract;
    IF vault.balance<>c.amount THEN RAISE EXCEPTION 'CORRUPT_ESCROW'; END IF;

    CASE p_action
    WHEN 'ACCEPT','AUTO_RELEASE' THEN
        IF e.state<>'SUBMITTED' OR (p_action='ACCEPT' AND p_actor<>c.employer_id)
           OR (p_action='AUTO_RELEASE' AND e.submitted_at+interval '48 hours'>clock_timestamp())
        THEN RAISE EXCEPTION 'RELEASE_NOT_ALLOWED'; END IF;
        charge := c.amount*policy.fee_bps/10000;
        payout := c.amount-charge;
        new_state := 'RELEASED';
    WHEN 'REFUND' THEN
        -- Người làm đồng ý trả lại toàn bộ trước khi bắt đầu.
        IF p_actor<>c.worker_id OR e.state<>'HELD' OR policy.reserved_bps<>0
            THEN RAISE EXCEPTION 'REFUND_NOT_ALLOWED'; END IF;
        refund := c.amount;
        new_state := 'REFUNDED';
    WHEN 'CANCEL' THEN
        IF p_actor NOT IN (c.employer_id,c.worker_id)
           OR (p_actor=c.employer_id AND e.state='SUBMITTED')
            THEN RAISE EXCEPTION 'CANCEL_REQUIRES_DISPUTE'; END IF;
        due := c.amount * (CASE e.state WHEN 'HELD' THEN policy.reserved_bps
                    WHEN 'STARTED' THEN policy.started_bps
                    WHEN 'SUBMITTED' THEN policy.submitted_bps END) / 10000;
        IF p_actor=c.employer_id THEN
            paid := due;
            refund := c.amount-paid;
        ELSE
            -- Không tạo thấu chi mới để nộp phạt. Chỉ thu phần khả dụng dương.
            paid := least(due,greatest(0,worker.balance));
            refund := c.amount;
        END IF;
        new_state := 'CANCELLED';
    WHEN 'RESOLVE' THEN
        IF e.state<>'FROZEN' OR p_actor IN (c.employer_id,c.worker_id)
            OR p_case IS NULL OR p_worker_award IS NULL OR p_worker_award NOT BETWEEN 0 AND c.amount
            OR NOT EXISTS (SELECT FROM command WHERE contract_id=p_contract AND action='DISPUTE'
                           AND arguments=jsonb_build_array(p_case))
            THEN RAISE EXCEPTION 'INVALID_AWARD'; END IF;
        payout := p_worker_award;
        refund := c.amount-payout;
        new_state := 'RESOLVED';
    ELSE RAISE EXCEPTION 'UNKNOWN_ACTION';
    END CASE;

    SELECT id INTO STRICT treasury FROM wallet WHERE kind='TREASURY';
    INSERT INTO transfer(request_id,reason,debit_id,credit_id,amount)
    SELECT p_key,v.reason,v.src,v.dst,v.amount FROM (VALUES
        ('PAYOUT', vault.id,worker.id,payout),
        ('REFUND', vault.id,payer.id, refund),
        ('FEE',    vault.id,treasury, charge),
        ('PENALTY',CASE WHEN p_actor=c.employer_id THEN vault.id ELSE worker.id END,
                   CASE WHEN p_actor=c.employer_id THEN worker.id ELSE payer.id END, paid)
    ) AS v(reason,src,dst,amount) WHERE v.amount>0;
    IF (SELECT balance FROM wallet WHERE id=vault.id)<>0 THEN RAISE EXCEPTION 'UNBALANCED'; END IF;
    UPDATE escrow SET state=new_state,closed_at=clock_timestamp(),fee=charge,
        penalty_due=due,penalty_paid=paid WHERE contract_id=p_contract;
    RETURN p_contract;
END $$;

CREATE FUNCTION tb.finish(p_key uuid,p_actor uuid,p_contract uuid,p_action text)
RETURNS uuid LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    IF p_action IS NULL OR p_action NOT IN ('ACCEPT','CANCEL','REFUND')
        THEN RAISE EXCEPTION 'FORBIDDEN'; END IF;
    RETURN settle(p_key,p_actor,p_contract,p_action,NULL,NULL);
END $$;

CREATE FUNCTION tb.arbitrate(p_key uuid,p_admin uuid,p_contract uuid,p_case uuid,p_award bigint)
RETURNS uuid LANGUAGE sql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
    SELECT settle(p_key,p_admin,p_contract,'RESOLVE',p_award,p_case)
$$;

-- Mỗi giao dịch xử lý một hợp đồng để giải phóng khóa ví trước khi lấy việc tiếp.
CREATE FUNCTION tb.release_due()
RETURNS SETOF uuid LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE v_id uuid;
BEGIN
    FOR v_id IN SELECT contract_id FROM escrow
        WHERE state='SUBMITTED' AND submitted_at<=clock_timestamp()-interval '48 hours'
        ORDER BY submitted_at LIMIT 1 FOR UPDATE SKIP LOCKED
    LOOP
        RETURN NEXT settle(gen_random_uuid(),NULL,v_id,'AUTO_RELEASE',NULL,NULL);
    END LOOP;
END $$;

REVOKE ALL ON ALL FUNCTIONS IN SCHEMA tb FROM PUBLIC;
