-- Giá thỏa thuận riêng cho từng đơn ứng tuyển; giá tin đăng giữ nguyên.
ALTER TABLE tb.job ADD COLUMN negotiable boolean NOT NULL DEFAULT true;
CREATE TABLE tb.offer (
    job_id uuid NOT NULL, worker_id uuid NOT NULL, price bigint NOT NULL CHECK (price BETWEEN 1 AND 100000),
    proposed_by uuid NOT NULL REFERENCES tb.member, accepted boolean NOT NULL DEFAULT false,
    PRIMARY KEY (job_id,worker_id),
    FOREIGN KEY (job_id,worker_id) REFERENCES tb.application(job_id,worker_id));
CREATE FUNCTION tb.offer_price(p_job uuid,p_worker uuid,p_actor uuid,p_price bigint) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    PERFORM FROM job j JOIN application a ON a.job_id=j.id
    WHERE j.id=p_job AND a.worker_id=p_worker AND j.open AND j.negotiable AND NOT EXISTS (SELECT FROM contract k WHERE k.job_id=j.id) AND p_actor IN (a.worker_id,a.employer_id)
    FOR UPDATE OF j;
    IF NOT FOUND THEN RAISE EXCEPTION 'OFFER_NOT_ALLOWED'; END IF;
    INSERT INTO offer VALUES(p_job,p_worker,p_price,p_actor)
    ON CONFLICT (job_id,worker_id) DO UPDATE SET price=excluded.price,proposed_by=excluded.proposed_by WHERE NOT offer.accepted;
    IF NOT FOUND THEN RAISE EXCEPTION 'ALREADY_AGREED'; END IF;
END $$;
-- Bên còn lại chấp nhận đúng mức giá đã thấy.
CREATE FUNCTION tb.accept_offer(p_job uuid,p_worker uuid,p_actor uuid,p_price bigint) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    UPDATE offer o SET accepted=true FROM application a
    WHERE a.job_id=o.job_id AND a.worker_id=o.worker_id AND o.job_id=p_job AND o.worker_id=p_worker
      AND o.price=p_price AND o.proposed_by<>p_actor AND p_actor IN (a.worker_id,a.employer_id)
      AND NOT EXISTS (SELECT FROM contract k WHERE k.job_id=p_job);
    IF NOT FOUND THEN RAISE EXCEPTION 'ACCEPT_NOT_ALLOWED'; END IF;
END $$;
CREATE FUNCTION tb.set_fixed(p_job uuid,p_employer uuid) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    UPDATE job SET negotiable=false WHERE id=p_job AND employer_id=p_employer AND open;
    IF NOT FOUND THEN RAISE EXCEPTION 'FORBIDDEN'; END IF;
END $$;
-- Hợp đồng không còn buộc amount = giá tin; hold lấy giá đã chốt nếu có.
DO $$ DECLARE c text; old text; new text; BEGIN
    SELECT conname INTO STRICT c FROM pg_constraint WHERE conrelid='tb.contract'::regclass
        AND contype='f' AND confrelid='tb.job'::regclass;
    EXECUTE format('ALTER TABLE tb.contract DROP CONSTRAINT %I',c);
    ALTER TABLE tb.contract ADD FOREIGN KEY (job_id) REFERENCES tb.job(id);
    old := pg_get_functiondef('tb.hold(uuid,uuid,uuid,uuid)'::regprocedure);
    new := replace(old,'SELECT * INTO STRICT payer',
        'j.price := coalesce((SELECT o.price FROM offer o WHERE o.job_id=j.id AND o.worker_id=p_worker AND o.accepted),j.price);
    SELECT * INTO STRICT payer');
    IF new=old THEN RAISE EXCEPTION 'HOLD_PATCH_FAILED'; END IF;
    EXECUTE new;
END $$;
REVOKE ALL ON FUNCTION tb.offer_price(uuid,uuid,uuid,bigint),tb.accept_offer(uuid,uuid,uuid,bigint),
    tb.set_fixed(uuid,uuid) FROM PUBLIC;
