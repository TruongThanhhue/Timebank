-- Tài khoản do F01 xác thực. Mã một lần cho trường hợp chạy chatbot độc lập.
CREATE TABLE tb.chat_ticket (
    digest bytea PRIMARY KEY,
    member_id uuid NOT NULL REFERENCES tb.member ON DELETE CASCADE,
    expires_at timestamptz NOT NULL
);
CREATE FUNCTION tb.issue_chat_ticket(p_member uuid) RETURNS uuid
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE token uuid:=gen_random_uuid();
BEGIN
    INSERT INTO chat_ticket VALUES(sha256(uuid_send(token)),p_member,now()+interval '5 minutes');
    RETURN token;
END $$;
CREATE FUNCTION tb.use_chat_ticket(p_token uuid) RETURNS uuid
LANGUAGE sql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
    DELETE FROM chat_ticket WHERE digest=sha256(uuid_send(p_token)) AND expires_at>now()
    RETURNING member_id
$$;

CREATE TABLE tb.chat_thread (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    member_id uuid NOT NULL REFERENCES tb.member ON DELETE CASCADE,
    title text NOT NULL CHECK(length(title) BETWEEN 1 AND 120),
    revision integer NOT NULL DEFAULT 1,
    context jsonb NOT NULL CHECK(jsonb_typeof(context)='object'),
    turns jsonb NOT NULL CHECK(jsonb_typeof(turns)='array' AND jsonb_array_length(turns)<=40),
    touched timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX recent_chats ON tb.chat_thread(member_id,touched DESC);
CREATE INDEX expired_chats ON tb.chat_thread(touched);
CREATE FUNCTION tb.chat_cleanup() RETURNS void
LANGUAGE sql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
    DELETE FROM chat_ticket WHERE expires_at<=now();
    DELETE FROM chat_thread WHERE touched<=now()-interval '7 days'
$$;
CREATE FUNCTION tb.chat_home(p_member uuid) RETURNS jsonb LANGUAGE sql STABLE SECURITY DEFINER
SET search_path=pg_catalog,tb,pg_temp SET timezone='Asia/Ho_Chi_Minh' AS $$
    SELECT jsonb_build_object('name',coalesce(p.display_name,'Thành viên'),'mode',p.preferred_mode,
        'skill',s.label,'slots',coalesce((SELECT jsonb_agg(jsonb_build_object('id',a.id,
        'start',a.starts_at,'end',a.ends_at,'busy',a.busy) ORDER BY a.starts_at)
        FROM availability a WHERE a.member_id=p_member AND a.ends_at>now()),'[]'::jsonb),
        'sessions',coalesce((SELECT jsonb_agg(jsonb_build_object('id',id,'title',title) ORDER BY touched DESC)
        FROM chat_thread WHERE member_id=p_member AND touched>now()-interval '7 days'),'[]'::jsonb))
    FROM member m LEFT JOIN member_profile p ON p.member_id=m.id LEFT JOIN skill s ON s.code=p.preferred_skill
    WHERE m.id=p_member
$$;
CREATE FUNCTION tb.chat_read(p_member uuid,p_thread uuid) RETURNS jsonb LANGUAGE sql STABLE SECURITY DEFINER
SET search_path=pg_catalog,tb,pg_temp AS $$
    SELECT jsonb_build_object('id',id,'context',context,'revision',revision,'turns',turns)
    FROM chat_thread WHERE id=p_thread AND member_id=p_member AND touched>now()-interval '7 days'
$$;
CREATE FUNCTION tb.chat_save(p_member uuid,p_thread uuid,p_revision integer,p_context jsonb,p_turn jsonb)
RETURNS uuid LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE saved uuid;
BEGIN
    IF jsonb_typeof(p_turn)<>'object' OR length(p_turn::text)>80000 OR length(p_context::text)>6000
       THEN RAISE EXCEPTION 'BAD_TURN'; END IF;
    IF p_thread IS NULL AND p_revision=0 THEN
        PERFORM 1 FROM member WHERE id=p_member FOR UPDATE;
        INSERT INTO chat_thread(member_id,title,context,turns)
        VALUES (p_member,left(p_turn->>'display',120),p_context,jsonb_build_array(p_turn)) RETURNING id INTO saved;
        DELETE FROM chat_thread WHERE id IN (SELECT id FROM chat_thread WHERE member_id=p_member
            ORDER BY touched DESC,id OFFSET 20);
    ELSE
        UPDATE chat_thread SET context=p_context,touched=now(),revision=revision+1,
            turns=(CASE WHEN jsonb_array_length(turns)>=40 THEN turns-0 ELSE turns END)||jsonb_build_array(p_turn)
        WHERE id=p_thread AND member_id=p_member AND revision=p_revision AND touched>now()-interval '7 days'
        RETURNING id INTO saved;
    END IF;
    RETURN saved;
END $$;
CREATE FUNCTION tb.chat_delete(p_member uuid,p_thread uuid) RETURNS boolean LANGUAGE sql SECURITY DEFINER
SET search_path=pg_catalog,tb,pg_temp AS $$
    WITH removed AS (DELETE FROM chat_thread WHERE member_id=p_member AND id=p_thread RETURNING id)
    SELECT EXISTS(SELECT FROM removed)
$$;
CREATE FUNCTION tb.chat_calendar(p_member uuid,p_delete uuid,p_start timestamptz,p_end timestamptz)
RETURNS boolean LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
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

REVOKE ALL ON ALL FUNCTIONS IN SCHEMA tb FROM PUBLIC;
