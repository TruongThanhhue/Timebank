-- F04: tái sử dụng availability, job_schedule, free_time của V6.
-- Pending là lời mời, không giữ chỗ; khi chờ đổi giờ vẫn giữ lịch đã xác nhận.
CREATE TABLE tb.booking (
    id uuid PRIMARY KEY,
    requester_id uuid NOT NULL REFERENCES tb.member(id),
    recipient_id uuid NOT NULL REFERENCES tb.member(id),
    title text NOT NULL CHECK(length(btrim(title)) BETWEEN 1 AND 160),
    skill_code text NOT NULL REFERENCES tb.skill(code),
    work_mode text NOT NULL CHECK (work_mode IN ('ONLINE','OFFLINE')),
    note text NOT NULL DEFAULT '' CHECK (length(note)<=500),
    starts_at timestamptz NOT NULL,
    ends_at timestamptz NOT NULL,
    status text NOT NULL CHECK(status IN ('PENDING','CONFIRMED','RESCHEDULE_PENDING','REJECTED','CANCELLED','COMPLETED')),
    change_author uuid,
    change_start timestamptz,
    change_end timestamptz,
    requester_done boolean NOT NULL DEFAULT false,
    recipient_done boolean NOT NULL DEFAULT false,
    version integer NOT NULL DEFAULT 0 CHECK (version >= 0),
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CHECK(requester_id <> recipient_id),
    CHECK((status='COMPLETED') = (requester_done AND recipient_done)),
    CHECK((NOT requester_done AND NOT recipient_done) OR (status IN ('CONFIRMED','COMPLETED') AND updated_at>=ends_at)),
    CHECK(
        (status<>'RESCHEDULE_PENDING' AND change_author IS NULL AND change_start IS NULL AND change_end IS NULL)
        OR (status='RESCHEDULE_PENDING' AND change_author IS NOT NULL AND change_author IN (requester_id,recipient_id)
            AND change_start IS NOT NULL AND change_end IS NOT NULL AND change_start>updated_at
            AND isfinite(change_start) AND isfinite(change_end)
            AND change_end-change_start BETWEEN interval '15 minutes' AND interval '8 hours'
            AND mod(extract(epoch FROM change_start),900)=0 AND mod(extract(epoch FROM change_end),900)=0)
    ),
    CHECK(isfinite(starts_at) AND isfinite(ends_at) AND ends_at-starts_at BETWEEN interval '15 minutes' AND interval '8 hours'),
    CHECK(mod(extract(epoch FROM starts_at),900)=0 AND mod(extract(epoch FROM ends_at),900)=0),
    CHECK(starts_at>created_at AND updated_at>=created_at)
);
CREATE TABLE tb.booking_event (
    booking_id uuid NOT NULL REFERENCES tb.booking(id),
    version integer NOT NULL,
    actor_id uuid NOT NULL REFERENCES tb.member(id),
    action text NOT NULL,
    status text NOT NULL,
    starts_at timestamptz NOT NULL,
    ends_at timestamptz NOT NULL,
    created_at timestamptz NOT NULL,
    PRIMARY KEY (booking_id,version)
);
CREATE INDEX booking_rate ON tb.booking(requester_id,created_at);
CREATE INDEX booking_requester_calendar ON tb.booking(requester_id,starts_at);
CREATE INDEX booking_recipient_calendar ON tb.booking(recipient_id,starts_at);
CREATE UNIQUE INDEX booking_pending_pair_slot ON tb.booking(
    (least(requester_id,recipient_id)), (greatest(requester_id,recipient_id)), starts_at,ends_at)
    WHERE status='PENDING';

-- Khóa lịch theo thành viên, lấy khóa theo thứ tự khóa số để ngăn deadlock khi cặp đảo chiều.
-- Dùng cùng hàm trong adapter và trigger availability (bao gồm ghi lịch từ chatbot F10).
CREATE FUNCTION tb.scheduling_lock(p_first uuid,p_second uuid) RETURNS void
LANGUAGE plpgsql SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE
    a bigint := hashtextextended(p_first::text,404);
    b bigint := hashtextextended(p_second::text,404);
BEGIN
    PERFORM pg_advisory_xact_lock(least(a,b));
    IF a<>b THEN PERFORM pg_advisory_xact_lock(greatest(a,b)); END IF;
END $$;

CREATE FUNCTION tb.lock_availability_change() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    IF TG_OP='DELETE' THEN
        PERFORM scheduling_lock(OLD.member_id,OLD.member_id);
        RETURN OLD;
    ELSIF TG_OP='UPDATE' THEN
        PERFORM scheduling_lock(OLD.member_id,NEW.member_id);
    ELSE
        PERFORM scheduling_lock(NEW.member_id,NEW.member_id);
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER scheduling_availability_lock BEFORE INSERT OR UPDATE OR DELETE ON tb.availability
FOR EACH ROW EXECUTE FUNCTION tb.lock_availability_change();

-- Giữ nguyên logic V6 và thêm lịch hẹn đã xác nhận vào lịch bận hiệu lực chung.
CREATE FUNCTION tb.scheduling_free(p_member uuid,p_except uuid) RETURNS tstzmultirange
LANGUAGE sql STABLE SET search_path=pg_catalog,tb,pg_temp AS $$
    WITH slots AS (
        SELECT busy,tstzrange(greatest(starts_at,statement_timestamp()),ends_at) AS span
        FROM availability WHERE member_id=p_member AND ends_at>statement_timestamp()
        UNION ALL
        SELECT true,tstzrange(s.starts_at,s.ends_at)
        FROM contract c JOIN escrow e ON e.contract_id=c.id JOIN job_schedule s ON s.job_id=c.job_id
        WHERE p_member IN(c.worker_id,c.employer_id) AND e.closed_at IS NULL
          AND s.ends_at>statement_timestamp()
        UNION ALL
        SELECT true,tstzrange(starts_at,ends_at)
        FROM booking WHERE p_member IN(requester_id,recipient_id)
          AND status IN ('CONFIRMED','RESCHEDULE_PENDING') AND id IS DISTINCT FROM p_except
          AND ends_at>statement_timestamp()
    )
    SELECT coalesce(range_agg(span) FILTER(WHERE NOT busy),'{}'::tstzmultirange)
         - coalesce(range_agg(span) FILTER(WHERE busy),'{}'::tstzmultirange) FROM slots
$$;

-- Giữ nguyên chữ ký hàm V6 để F02/F10 cũng thấy lịch đã chốt.
CREATE OR REPLACE FUNCTION tb.free_time(p_member uuid) RETURNS tstzmultirange
LANGUAGE sql STABLE SET search_path=pg_catalog,tb,pg_temp AS $$
    SELECT scheduling_free(p_member,NULL::uuid)
$$;

-- Chỉ trả giao của hai lịch rảnh, không chia sẻ chi tiết lịch bận hoặc hợp đồng của đối tác.
-- SECURITY DEFINER tránh cấp SELECT trực tiếp lên escrow/contract cho backend.
CREATE FUNCTION tb.scheduling_common_free(p_first uuid,p_second uuid,p_from timestamptz,p_to timestamptz,p_except uuid)
RETURNS TABLE(starts_at timestamptz,ends_at timestamptz)
LANGUAGE sql STABLE SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
    SELECT lower(span),upper(span)
    FROM unnest(scheduling_free(p_first,p_except) * scheduling_free(p_second,p_except) *
                tstzmultirange(tstzrange(p_from,p_to,'[)'))) AS ranges(span)
    ORDER BY lower(span)
$$;
REVOKE ALL ON FUNCTION tb.scheduling_lock(uuid,uuid),tb.lock_availability_change(),
    tb.scheduling_free(uuid,uuid),tb.scheduling_common_free(uuid,uuid,timestamptz,timestamptz,uuid) FROM PUBLIC;

CREATE OR REPLACE FUNCTION tb.chat_calendar(p_member uuid,p_delete uuid,p_start timestamptz,p_end timestamptz)
RETURNS boolean LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    PERFORM scheduling_lock(p_member,p_member);
    IF p_delete IS NOT NULL THEN
        DELETE FROM availability WHERE member_id=p_member AND id=p_delete AND NOT busy;
    ELSE
        IF p_start IS NULL OR p_end IS NULL OR p_start>=p_end OR p_end<=now()
           OR p_end>now()+interval '1 year' OR p_end-p_start>interval '24 hours' THEN RETURN false; END IF;
        INSERT INTO availability(member_id,starts_at,ends_at) VALUES(p_member,p_start,p_end)
        ON CONFLICT DO NOTHING;
    END IF;
    RETURN FOUND;
END $$;
