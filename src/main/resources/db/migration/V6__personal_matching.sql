-- F02/F04/F09. Lịch có múi giờ, khoảng nửa mở [bắt đầu, kết thúc).
CREATE TABLE tb.member_profile (
    member_id uuid PRIMARY KEY REFERENCES tb.member ON DELETE CASCADE,
    display_name text NOT NULL CHECK (length(btrim(display_name)) BETWEEN 1 AND 80),
    preferred_skill text REFERENCES tb.skill,
    preferred_mode text CHECK (preferred_mode IN ('ONLINE','OFFLINE')),
    show_employer boolean NOT NULL DEFAULT false
);

CREATE TABLE tb.availability (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    member_id uuid NOT NULL REFERENCES tb.member ON DELETE CASCADE,
    starts_at timestamptz NOT NULL,
    ends_at timestamptz NOT NULL,
    busy boolean NOT NULL DEFAULT false,
    CHECK (isfinite(starts_at) AND isfinite(ends_at) AND ends_at>starts_at),
    UNIQUE(member_id,starts_at,ends_at,busy)
);
CREATE INDEX member_calendar ON tb.availability(member_id,ends_at);

CREATE TABLE tb.job_schedule (
    job_id uuid PRIMARY KEY REFERENCES tb.job ON DELETE CASCADE,
    starts_at timestamptz NOT NULL,
    ends_at timestamptz NOT NULL,
    CHECK (isfinite(starts_at) AND isfinite(ends_at) AND ends_at>starts_at)
);

-- Chỉ công bố dịch vụ mà thành viên chủ động đăng. Giá mỗi buổi 60 phút.
CREATE TABLE tb.service_offer (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    member_id uuid NOT NULL REFERENCES tb.member_profile ON DELETE CASCADE,
    skill_code text NOT NULL REFERENCES tb.skill,
    teaching boolean NOT NULL DEFAULT false,
    title text NOT NULL CHECK (length(btrim(title)) BETWEEN 1 AND 160),
    description text NOT NULL CHECK (length(btrim(description)) BETWEEN 1 AND 1000),
    work_mode text NOT NULL CHECK (work_mode IN ('ONLINE','OFFLINE')),
    price bigint NOT NULL CHECK (price BETWEEN 1 AND 1000000000),
    published boolean NOT NULL DEFAULT false
);
CREATE INDEX offer_filter ON tb.service_offer(skill_code,work_mode,price) WHERE published;
ALTER TABLE tb.search_doc DROP CONSTRAINT search_doc_kind_check,
    ADD CONSTRAINT search_doc_kind_check CHECK(kind IN ('FAQ','JOB','OFFER')),
    ADD COLUMN offer_id uuid UNIQUE REFERENCES tb.service_offer ON DELETE CASCADE,
    ADD CHECK ((kind='OFFER')=(offer_id IS NOT NULL));

CREATE FUNCTION tb.sync_offer() RETURNS trigger LANGUAGE plpgsql SECURITY DEFINER
SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    INSERT INTO search_doc(kind,offer_id,title,body,tags,published)
    VALUES ('OFFER',NEW.id,NEW.title,NEW.description,NEW.skill_code||' '||NEW.work_mode,NEW.published)
    ON CONFLICT (offer_id) DO UPDATE SET title=excluded.title,body=excluded.body,
        tags=excluded.tags,published=excluded.published;
    RETURN NEW;
END $$;
CREATE TRIGGER index_offer AFTER INSERT OR UPDATE ON tb.service_offer
    FOR EACH ROW EXECUTE FUNCTION tb.sync_offer();

-- Trừ lịch bận và các hợp đồng chưa tất toán, kể cả khi là bên thuê.
CREATE FUNCTION tb.free_time(p_member uuid) RETURNS tstzmultirange
LANGUAGE sql STABLE SET search_path=pg_catalog,tb,pg_temp AS $$
    WITH slots AS (
        SELECT busy,tstzrange(greatest(starts_at,statement_timestamp()),ends_at) AS span
        FROM availability WHERE member_id=p_member AND ends_at>statement_timestamp()
        UNION ALL
        SELECT true,tstzrange(s.starts_at,s.ends_at)
        FROM contract c JOIN escrow e ON e.contract_id=c.id JOIN job_schedule s ON s.job_id=c.job_id
        WHERE p_member IN(c.worker_id,c.employer_id) AND e.closed_at IS NULL
          AND s.ends_at>statement_timestamp()
    )
    SELECT coalesce(range_agg(span) FILTER(WHERE NOT busy),'{}'::tstzmultirange)
         - coalesce(range_agg(span) FILTER(WHERE busy),'{}'::tstzmultirange) FROM slots
$$;

-- Khung giờ theo giờ Việt Nam. Không cắt ngắn ca việc hoặc buổi học.
CREATE FUNCTION tb.time_filter(p_day date,p_period text,p_from integer,p_to integer) RETURNS tstzmultirange
LANGUAGE sql STABLE SET search_path=pg_catalog,tb,pg_temp SET timezone='Asia/Ho_Chi_Minh' AS $$
    SELECT CASE WHEN p_day IS NULL AND p_period IS NULL AND p_from IS NULL THEN '{(,)}'::tstzmultirange
    ELSE coalesce(range_agg(tstzrange(
          d + make_interval(hours=>coalesce(p_from,CASE p_period WHEN 'MORNING' THEN 6
              WHEN 'AFTERNOON' THEN 12 WHEN 'EVENING' THEN 18 ELSE 0 END)),
          d + make_interval(hours=>coalesce(p_to,CASE p_period WHEN 'MORNING' THEN 12
              WHEN 'AFTERNOON' THEN 18 ELSE 24 END)))), '{}'::tstzmultirange) END
    FROM (SELECT coalesce(p_day,current_date)+i AS d
          FROM generate_series(0,CASE WHEN p_day IS NOT NULL OR (p_period IS NULL AND p_from IS NULL)
               THEN 0 ELSE 29 END) i) days
$$;

CREATE FUNCTION tb.match_suggestions(p_member uuid,p_kind text,p_filter jsonb,p_model text,p_vector real[])
RETURNS jsonb LANGUAGE plpgsql STABLE SECURITY DEFINER
SET search_path=pg_catalog,tb,tb_ext,pg_temp SET timezone='Asia/Ho_Chi_Minh' AS $$
DECLARE
    mine tstzmultirange := free_time(p_member);
    wanted tstzmultirange := time_filter((p_filter->>'day')::date,p_filter->>'period',
        (p_filter->>'from_hour')::integer,(p_filter->>'to_hour')::integer);
    need_free boolean := coalesce((p_filter->>'free')::boolean,false);
    timed boolean := coalesce(p_filter->>'day',p_filter->>'period',p_filter->>'from_hour') IS NOT NULL;
    need_teacher boolean := coalesce((p_filter->>'teaching')::boolean,false);
    skill text := p_filter->>'skill';
    mode text := p_filter->>'mode';
    low integer := coalesce((p_filter->>'min_price')::integer,1);
    high integer := coalesce((p_filter->>'max_price')::integer,1000000000);
    lvl integer := (p_filter->>'level')::integer;
    at_least boolean := coalesce((p_filter->>'at_least')::boolean,false);
    sorting text := p_filter->>'sort';
    n integer := coalesce((p_filter->>'count')::integer,5);
    skip integer := coalesce((p_filter->>'offset')::integer,0);
    q text := normalize_query(coalesce(p_filter->>'keywords',''));
    compact_q text := replace(q,' ','');
    ts tsquery;
    hits jsonb;
    pref member_profile%ROWTYPE;
BEGIN
    SELECT * INTO pref FROM member_profile WHERE member_id=p_member;
    IF p_member IS NULL OR NOT EXISTS(SELECT FROM member WHERE id=p_member)
       OR p_kind IS NULL OR p_kind NOT IN ('JOB','CANDIDATE','EMPLOYER')
       OR p_filter IS NULL OR jsonb_typeof(p_filter)<>'object'
       OR p_filter - ARRAY['skill','mode','min_price','max_price','level','at_least','free',
            'teaching','keywords','day','period','sort','count','offset','from_hour','to_hour'] <> '{}'::jsonb
       OR mode NOT IN ('ONLINE','OFFLINE') OR lvl NOT BETWEEN 0 AND 3
       OR p_filter->>'period' NOT IN ('MORNING','AFTERNOON','EVENING')
       OR skill !~ '^[a-z][a-z0-9_-]{0,39}$' OR length(q)>1500
       OR low<1 OR high>1000000000 OR low>high OR n NOT BETWEEN 1 AND 5 OR skip NOT BETWEEN 0 AND 100
       OR (p_vector IS NULL)<>(p_model IS NULL) OR NOT valid_vector(p_vector)
    THEN RAISE EXCEPTION 'INVALID_MATCH'; END IF;
    IF need_free AND isempty(mine) THEN
        RETURN jsonb_build_object('status','NO_CALENDAR','sources','[]'::jsonb,
            'message','Chưa có giờ rảnh sắp tới. Hãy thêm khung giờ vào Lịch của tôi rồi thử lại.');
    END IF;
    IF q<>'' THEN ts:=plainto_tsquery('simple',q); END IF;
    WITH verified AS MATERIALIZED (
        SELECT member_id,skill_code,max(level) AS grade FROM verified_skill
        WHERE (p_kind='CANDIDATE' OR member_id=p_member) AND (skill IS NULL OR skill_code=skill)
        GROUP BY member_id,skill_code
    ), available AS (
        SELECT j.id,j.employer_id AS person,j.skill_code,j.work_mode,j.price,j.required_level AS grade,
               CASE WHEN m.show_employer THEN m.display_name END AS name,
               s.starts_at,s.ends_at,coalesce(tstzrange(s.starts_at,s.ends_at)<@mine AND s.job_id IS NOT NULL,false) AS fits
        FROM job j LEFT JOIN job_schedule s ON s.job_id=j.id
        LEFT JOIN member_profile m ON m.member_id=j.employer_id
        LEFT JOIN verified v ON v.member_id=p_member AND v.skill_code=j.skill_code
        WHERE p_kind IN ('JOB','EMPLOYER') AND j.open AND j.employer_id<>p_member
          AND (p_kind<>'EMPLOYER' OR m.show_employer)
          AND (s.job_id IS NULL OR s.starts_at>=statement_timestamp())
          AND (NOT timed OR s.job_id IS NOT NULL AND tstzrange(s.starts_at,s.ends_at)<@wanted)
          AND j.required_level<=coalesce(v.grade,0)
          AND NOT EXISTS(SELECT FROM application a WHERE a.worker_id=p_member AND a.job_id=j.id)
        UNION ALL
        SELECT o.id,o.member_id,o.skill_code,o.work_mode,o.price,v.grade,m.display_name,
               slot.t,slot.t+interval '1 hour',slot.t IS NOT NULL
        FROM service_offer o JOIN member_profile m ON m.member_id=o.member_id
        JOIN verified v ON v.member_id=o.member_id AND v.skill_code=o.skill_code
        LEFT JOIN LATERAL (
            SELECT min(t) AS t FROM (
                SELECT date_trunc('minute',lower(r)+interval '59.999999 seconds') AS t,upper(r) AS until
                FROM unnest(mine * free_time(o.member_id) * wanted) r
            ) spans WHERE t+interval '1 hour'<=until
        ) slot ON true
        WHERE p_kind='CANDIDATE' AND o.published AND o.member_id<>p_member
          AND (NOT need_teacher OR o.teaching) AND (NOT timed OR slot.t IS NOT NULL)
    ), allowed AS MATERIALIZED (
        SELECT a.*,d.title,d.body,d.tokens,d.folded,d.compact,d.embedding,d.model,k.label
        FROM available a JOIN search_doc d ON coalesce(d.job_id,d.offer_id)=a.id AND d.published
            AND d.kind=CASE WHEN p_kind='CANDIDATE' THEN 'OFFER' ELSE 'JOB' END
        JOIN tb.skill k ON k.code=a.skill_code
        WHERE (NOT need_free OR a.fits) AND (skill IS NULL OR a.skill_code=skill)
          AND (mode IS NULL OR a.work_mode=mode) AND a.price BETWEEN low AND high
          AND (lvl IS NULL OR a.grade=lvl OR at_least AND a.grade>=lvl)
    ), scores AS (
        SELECT a.id,ts_rank_cd(a.tokens,ts) AS lex,
          greatest(word_similarity(q,a.folded),word_similarity(compact_q,a.compact)) AS fuzzy,
          CASE WHEN p_vector IS NOT NULL AND a.model=p_model THEN cosine(a.embedding,p_vector) END AS sem
        FROM allowed a WHERE q<>''
    ), relevance AS (
        SELECT id,CASE WHEN lex>0 THEN 1.0/(60+rank() OVER(ORDER BY lex DESC)) ELSE 0 END
          + CASE WHEN length(compact_q)>=3 AND fuzzy>=0.48 THEN 0.8/(60+rank() OVER(ORDER BY fuzzy DESC)) ELSE 0 END
          + CASE WHEN sem>=0.65 THEN 1.0/(60+rank() OVER(ORDER BY sem DESC NULLS LAST)) ELSE 0 END AS score
        FROM scores
    ), ranked AS (
        SELECT a.*,row_number() OVER(ORDER BY
            CASE sorting WHEN 'CHEAP' THEN a.price WHEN 'HIGH' THEN -a.price END,
            CASE WHEN sorting='SOON' THEN a.starts_at END,
            r.score DESC NULLS LAST,a.fits DESC,
            (a.skill_code=pref.preferred_skill) DESC,(a.work_mode=pref.preferred_mode) DESC,
            a.starts_at NULLS LAST,a.price,a.id) AS pos
        FROM allowed a LEFT JOIN relevance r ON r.id=a.id WHERE q='' OR r.score>0
    ), unique_hits AS (
        SELECT DISTINCT ON (CASE WHEN p_kind='JOB' THEN id ELSE person END) *
        FROM ranked ORDER BY (CASE WHEN p_kind='JOB' THEN id ELSE person END),pos
    ), page AS (
        SELECT * FROM unique_hits ORDER BY pos LIMIT n OFFSET skip
    )
    SELECT jsonb_agg(jsonb_build_object('source_id',id,'source_type',p_kind,'title',title,
        'answer',body,'name',name,'skill_code',skill_code,'skill',label,'work_mode',work_mode,
        'price',price,'required_level',grade,'starts_at',starts_at,'ends_at',ends_at,'fits',fits,
        'preferred',coalesce(skill_code=pref.preferred_skill,false)) ORDER BY pos)
    INTO hits FROM page;
    IF hits IS NULL THEN
        RETURN jsonb_build_object('status','NO_MATCH','message',CASE WHEN skip>0 THEN 'Đã hết kết quả phù hợp.'
            WHEN need_free THEN 'Chưa có kết quả đủ điều kiện và khớp trọn khung giờ rảnh. Bạn có thể đổi mức TC hoặc thời gian.'
            ELSE 'Chưa có kết quả phù hợp. Bạn có thể đổi kỹ năng, cấp độ hoặc mức TC.' END,'sources','[]'::jsonb);
    END IF;
    RETURN jsonb_build_object('status','OK','sources',hits);
END $$;

REVOKE ALL ON ALL FUNCTIONS IN SCHEMA tb FROM PUBLIC;
