-- F12: expiry does not fire index_job. Apply the deadline at read time, just as
-- job_board does, without closing a job that still has pending applications.
-- Legacy V1 jobs have no deadline. Keep the search_doc.published checks for
-- capacity and selection, independently of the deadline.
CREATE VIEW tb.discoverable_job AS
    SELECT id,employer_id,skill_code,work_mode,price,required_level
    FROM tb.job
    WHERE open AND (deadline IS NULL OR deadline>statement_timestamp());

CREATE OR REPLACE VIEW tb.embedding_queue AS
    SELECT d.id,d.revision,d.title,d.body,d.tags,d.model
    FROM tb.search_doc d
    WHERE d.published AND (d.job_id IS NULL OR EXISTS (
        SELECT FROM tb.discoverable_job j WHERE j.id=d.job_id));

-- Keep V3 ranking and V6 personalization intact. Restrict the candidates before
-- scoring, grouping by employer, and pagination. CREATE OR REPLACE retains grants.
CREATE OR REPLACE FUNCTION tb.search(p_query text, p_kind text DEFAULT 'FAQ', p_skill text DEFAULT NULL,
    p_mode text DEFAULT NULL, p_max_price bigint DEFAULT NULL,
    p_model text DEFAULT NULL, p_vector real[] DEFAULT NULL, p_limit integer DEFAULT 5)
RETURNS TABLE(source_id uuid,source_type text,title text,answer text,skill_code text,
              work_mode text,price bigint,required_level smallint,score double precision)
LANGUAGE plpgsql STABLE SECURITY DEFINER
SET search_path = pg_catalog,tb,tb_ext,pg_temp
SET pg_trgm.word_similarity_threshold = '0.48' AS $$
DECLARE
    q text;
    compact_q text;
    ts tsquery;
BEGIN
    IF p_kind IS NULL OR p_kind NOT IN ('FAQ','JOB') OR p_query IS NULL OR length(p_query)>500
       OR p_limit IS NULL OR p_limit NOT BETWEEN 1 AND 10
       OR p_mode NOT IN ('ONLINE','OFFLINE') OR p_max_price < 1
       OR p_skill !~ '^[a-z][a-z0-9_-]{0,39}$'
       OR (p_kind='FAQ' AND coalesce(p_skill,p_mode,p_max_price::text) IS NOT NULL)
       OR (p_vector IS NULL) <> (p_model IS NULL) OR (p_vector IS NOT NULL AND NOT valid_vector(p_vector))
       OR length(p_model)>120
    THEN RAISE EXCEPTION 'INVALID_SEARCH'; END IF;

    q := normalize_query(p_query);
    compact_q := replace(q,' ','');
    IF q<>'' THEN ts := plainto_tsquery('simple',q); END IF;
    IF length(compact_q)<2 AND p_vector IS NULL
        AND coalesce(p_skill,p_mode,p_max_price::text) IS NULL THEN RETURN; END IF;

    RETURN QUERY
    WITH allowed AS NOT MATERIALIZED (
        SELECT d.*,j.skill_code,j.work_mode,j.price,j.required_level
        FROM search_doc d LEFT JOIN tb.discoverable_job j ON d.job_id=j.id
        WHERE d.published AND d.kind=p_kind AND (d.kind='FAQ' OR j.id IS NOT NULL)
          AND (p_skill IS NULL OR j.skill_code=p_skill)
          AND (p_mode IS NULL OR j.work_mode=p_mode)
          AND (p_max_price IS NULL OR j.price<=p_max_price)
    ), lex AS (
        SELECT a.id,ts_rank_cd(a.tokens,ts) AS rel FROM allowed a
        WHERE q<>'' AND a.tokens @@ ts ORDER BY rel DESC,a.id LIMIT 40
    ), fuzzy AS (
        SELECT a.id,greatest(word_similarity(q,a.folded),
            word_similarity(compact_q,a.compact)) AS rel FROM allowed a
        WHERE length(compact_q)>=3 AND (a.folded %> q OR a.compact %> compact_q
                                          OR a.compact LIKE '%'||compact_q||'%')
        ORDER BY rel DESC,a.id LIMIT 40
    ), semantic AS (
        SELECT a.id,cosine(a.embedding,p_vector) AS rel FROM allowed a
        WHERE p_vector IS NOT NULL AND a.model=p_model
          AND cardinality(a.embedding)=cardinality(p_vector)
        ORDER BY rel DESC NULLS LAST,a.id LIMIT 40
    ), filters_only AS (
        SELECT a.id FROM allowed a
        WHERE q='' AND p_vector IS NULL AND p_kind='JOB' ORDER BY a.price,a.id LIMIT 40
    ), ranks AS (
        SELECT l.id,1.0::float8/(60+row_number() OVER (ORDER BY l.rel DESC,l.id)) AS weight FROM lex l
        UNION ALL
        SELECT f.id,0.8::float8/(60+row_number() OVER (ORDER BY f.rel DESC,f.id)) FROM fuzzy f
        UNION ALL
        SELECT s.id,1.0::float8/(60+row_number() OVER (ORDER BY s.rel DESC,s.id))
            FROM semantic s WHERE s.rel>=0.65
        UNION ALL
        SELECT f.id,1.0::float8/(60+row_number() OVER (ORDER BY a.price,f.id))
            FROM filters_only f JOIN allowed a ON a.id=f.id
    ), best AS (
        SELECT r.id,sum(r.weight) AS total FROM ranks r GROUP BY r.id
        ORDER BY total DESC,r.id LIMIT p_limit
    )
    SELECT coalesce(a.job_id,a.id),a.kind,a.title,a.body,a.skill_code,a.work_mode,
           a.price,a.required_level,b.total
    FROM best b JOIN allowed a ON a.id=b.id ORDER BY b.total DESC,a.id;
END $$;

CREATE OR REPLACE FUNCTION tb.match_suggestions(p_member uuid,p_kind text,p_filter jsonb,p_model text,p_vector real[])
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
        FROM tb.discoverable_job j LEFT JOIN job_schedule s ON s.job_id=j.id
        LEFT JOIN member_profile m ON m.member_id=j.employer_id
        LEFT JOIN verified v ON v.member_id=p_member AND v.skill_code=j.skill_code
        WHERE p_kind IN ('JOB','EMPLOYER') AND j.employer_id<>p_member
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
