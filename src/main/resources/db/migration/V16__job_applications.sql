-- F12. NULL deadline identifies pre-F12 jobs and V1/F11 fixtures. No backfill of invented deadlines.
ALTER TABLE tb.job
    ADD COLUMN deadline timestamptz,
    ADD COLUMN max_applicants integer,
    ADD COLUMN posted_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    ADD COLUMN revision integer NOT NULL DEFAULT 0 CHECK (revision >= 0),
    ADD CONSTRAINT job_intake_fields CHECK (
        (deadline IS NULL AND max_applicants IS NULL) OR
        (deadline IS NOT NULL AND max_applicants IS NOT NULL AND max_applicants BETWEEN 1 AND 50));
CREATE INDEX job_board_recent ON tb.job(posted_at DESC,id) WHERE deadline IS NOT NULL;
CREATE INDEX job_board_owner ON tb.job(employer_id,posted_at DESC) WHERE deadline IS NOT NULL;
CREATE INDEX job_board_deadline ON tb.job(deadline,id) WHERE deadline IS NOT NULL AND open;

-- V1 still owns the unique (job_id,worker_id) and the price/skill snapshot used by V2.
-- The deferred FK never lets an intake reservation commit without the real application.
CREATE TABLE tb.job_submission (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    job_id uuid NOT NULL REFERENCES tb.job,
    worker_id uuid NOT NULL REFERENCES tb.member,
    message text NOT NULL CHECK (length(btrim(message)) BETWEEN 1 AND 1000),
    status text NOT NULL DEFAULT 'SUBMITTED' CHECK (status IN ('SUBMITTED','WITHDRAWN','REJECTED','ACCEPTED')),
    submitted_at timestamptz NOT NULL,
    UNIQUE(job_id,worker_id),
    FOREIGN KEY(job_id,worker_id) REFERENCES tb.application(job_id,worker_id) DEFERRABLE INITIALLY DEFERRED
);
CREATE INDEX submission_daily ON tb.job_submission(worker_id,submitted_at DESC);
CREATE INDEX submission_review ON tb.job_submission(job_id,status,submitted_at);
-- V2 has UNIQUE(contract.job_id): at most one worker is selected, even if many may apply.
CREATE UNIQUE INDEX one_selected_worker ON tb.job_submission(job_id) WHERE status='ACCEPTED';

CREATE TABLE tb.job_application_event (
    event_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    submission_id uuid NOT NULL REFERENCES tb.job_submission,
    status text NOT NULL,
    happened_at timestamptz NOT NULL DEFAULT clock_timestamp()
);

-- Reuse V3 normalization without granting the business role access to tb_ext.
CREATE FUNCTION tb.job_search_key(value text) RETURNS text LANGUAGE sql STABLE STRICT
SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
    SELECT coalesce(nullif(tb.fold_vi(value),''),lower(value))
$$;

CREATE FUNCTION tb.job_daily_limit() RETURNS integer LANGUAGE sql IMMUTABLE AS $$ SELECT 5 $$;

-- ALWAYS get the member lock before the job lock. A new statement after waiting sees
-- all committed submissions at READ COMMITTED, including those made on other jobs.
CREATE FUNCTION tb.reserve_job_application(p_worker uuid, p_job uuid, p_revision integer, p_message text)
RETURNS uuid LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE
    j job%ROWTYPE;
    stamp timestamptz;
    day_start timestamptz;
    new_id uuid;
BEGIN
    PERFORM pg_advisory_xact_lock(1212,hashtext(p_worker::text));
    SELECT * INTO j FROM job WHERE id=p_job AND deadline IS NOT NULL FOR UPDATE;
    IF NOT FOUND THEN RAISE EXCEPTION SQLSTATE 'P1201' USING MESSAGE='JOB_NOT_FOUND'; END IF;
    stamp := clock_timestamp();
    IF j.employer_id=p_worker THEN RAISE EXCEPTION SQLSTATE 'P1202' USING MESSAGE='OWN_JOB'; END IF;
    IF j.revision IS DISTINCT FROM p_revision OR NOT j.open OR j.deadline<=stamp
        OR EXISTS (SELECT FROM job_submission WHERE job_id=j.id AND status='ACCEPTED') THEN
        RAISE EXCEPTION SQLSTATE 'P1203' USING MESSAGE='JOB_CHANGED';
    END IF;
    IF EXISTS (SELECT FROM job_submission WHERE job_id=j.id AND worker_id=p_worker) THEN
        RAISE EXCEPTION SQLSTATE 'P1204' USING MESSAGE='ALREADY_APPLIED';
    END IF;
    IF (SELECT count(*) FROM job_submission WHERE job_id=j.id AND status='SUBMITTED')>=j.max_applicants THEN
        RAISE EXCEPTION SQLSTATE 'P1205' USING MESSAGE='JOB_FULL';
    END IF;
    day_start := date_trunc('day',stamp,'Asia/Ho_Chi_Minh');
    IF (SELECT count(*) FROM job_submission WHERE worker_id=p_worker AND submitted_at>=day_start)>=job_daily_limit() THEN
        RAISE EXCEPTION SQLSTATE 'P1206' USING MESSAGE='DAILY_LIMIT';
    END IF;
    INSERT INTO job_submission(job_id,worker_id,message,submitted_at)
        VALUES(j.id,p_worker,p_message,stamp) RETURNING id INTO new_id;
    RETURN new_id;
END $$;

-- Both V1 apply_for_job (general) and V13 verified_job (specialist) reach this trigger.
-- V2 hold must never create a contract with a withdrawn/rejected/unselected applicant.
CREATE FUNCTION tb.check_job_link() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    IF EXISTS (SELECT FROM job WHERE id=NEW.job_id AND deadline IS NOT NULL) THEN
        IF NOT EXISTS (SELECT FROM job_submission WHERE job_id=NEW.job_id AND worker_id=NEW.worker_id
            AND status=CASE WHEN TG_TABLE_NAME='contract' THEN 'ACCEPTED' ELSE 'SUBMITTED' END)
        THEN RAISE EXCEPTION SQLSTATE 'P1207' USING MESSAGE='APPLICATION_STATE_REQUIRED'; END IF;
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER require_submission BEFORE INSERT ON tb.application FOR EACH ROW EXECUTE FUNCTION tb.check_job_link();
CREATE TRIGGER require_selection BEFORE INSERT ON tb.contract FOR EACH ROW EXECUTE FUNCTION tb.check_job_link();

-- Keep job.open for V2 hold until an actual contract exists. Discovery uses published.
CREATE FUNCTION tb.record_job_event() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    IF TG_OP='UPDATE' AND (OLD.status<>'SUBMITTED' OR NEW.status='SUBMITTED') THEN
        RAISE EXCEPTION SQLSTATE 'P1207' USING MESSAGE='INVALID_TRANSITION';
    END IF;
    INSERT INTO job_application_event(submission_id,status) VALUES(NEW.id,NEW.status);
    UPDATE search_doc d SET published=(j.open AND j.deadline>clock_timestamp()
        AND NOT EXISTS (SELECT FROM job_submission WHERE job_id=j.id AND status='ACCEPTED')
        AND (SELECT count(*) FROM job_submission WHERE job_id=j.id AND status='SUBMITTED')<j.max_applicants)
        FROM job j WHERE j.id=NEW.job_id AND d.job_id=j.id;
    RETURN NEW;
END $$;
CREATE TRIGGER record_submission AFTER INSERT OR UPDATE OF status ON tb.job_submission
    FOR EACH ROW EXECUTE FUNCTION tb.record_job_event();

CREATE VIEW tb.job_board AS
SELECT j.id,j.employer_id,j.title,j.description,j.skill_code,k.label AS skill_name,j.work_mode,
    j.required_level,j.price,j.max_applicants,j.deadline,j.posted_at,j.revision,
    p.display_name AS owner_name,c.pending,c.total,
    CASE WHEN c.selected THEN 'FILLED' WHEN NOT j.open THEN 'CLOSED'
         WHEN j.deadline<=statement_timestamp() THEN 'EXPIRED'
         WHEN c.pending>=j.max_applicants THEN 'FULL' ELSE 'OPEN' END AS state
FROM tb.job j JOIN tb.skill k ON k.code=j.skill_code
JOIN tb.member_profile p ON p.member_id=j.employer_id
CROSS JOIN LATERAL (
    SELECT count(*) FILTER (WHERE status='SUBMITTED') AS pending,
        count(*) AS total, bool_or(status='ACCEPTED') AS selected
    FROM tb.job_submission WHERE job_id=j.id
) c WHERE j.deadline IS NOT NULL;
REVOKE ALL ON FUNCTION tb.reserve_job_application(uuid,uuid,integer,text),tb.job_daily_limit(),
    tb.check_job_link(),tb.record_job_event(),tb.job_search_key(text) FROM PUBLIC;
