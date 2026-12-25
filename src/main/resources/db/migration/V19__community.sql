CREATE TABLE tb.message (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    job_id uuid NOT NULL, worker_id uuid NOT NULL, sender_id uuid NOT NULL REFERENCES tb.member,
    body text NOT NULL CHECK (length(btrim(body)) BETWEEN 1 AND 1000),
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    FOREIGN KEY (job_id,worker_id) REFERENCES tb.application(job_id,worker_id));
CREATE TABLE tb.rating (
    contract_id uuid NOT NULL REFERENCES tb.contract, rater_id uuid NOT NULL REFERENCES tb.member,
    ratee_id uuid NOT NULL REFERENCES tb.member, stars smallint NOT NULL CHECK (stars BETWEEN 1 AND 5),
    PRIMARY KEY (contract_id,rater_id));
CREATE TABLE tb.notification (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    member_id uuid NOT NULL REFERENCES tb.member, body text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp());

CREATE FUNCTION tb.rate(p_contract uuid,p_rater uuid,p_stars integer) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    INSERT INTO rating SELECT c.id,p_rater,
        CASE WHEN p_rater=c.employer_id THEN c.worker_id ELSE c.employer_id END,p_stars
    FROM contract c JOIN escrow e ON e.contract_id=c.id
    WHERE c.id=p_contract AND p_rater IN (c.employer_id,c.worker_id) AND e.state IN ('RELEASED','RESOLVED');
    IF NOT FOUND THEN RAISE EXCEPTION 'RATING_NOT_ALLOWED'; END IF;
END $$;
CREATE FUNCTION tb.notify_message() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    INSERT INTO notification(member_id,body)
    SELECT CASE WHEN NEW.sender_id=a.worker_id THEN a.employer_id ELSE a.worker_id END,'Bạn có tin nhắn mới'
    FROM application a WHERE a.job_id=NEW.job_id AND a.worker_id=NEW.worker_id;
    RETURN NEW;
END $$;
CREATE TRIGGER notify AFTER INSERT ON tb.message FOR EACH ROW EXECUTE FUNCTION tb.notify_message();
REVOKE ALL ON FUNCTION tb.rate(uuid,uuid,integer),tb.notify_message() FROM PUBLIC;
