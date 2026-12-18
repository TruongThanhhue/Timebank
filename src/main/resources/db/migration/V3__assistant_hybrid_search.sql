-- Chỉ dùng hai extension đi kèm PostgreSQL 17. Cài trong schema cố định.
CREATE SCHEMA tb_ext;
REVOKE ALL ON SCHEMA tb_ext FROM PUBLIC;
CREATE EXTENSION unaccent WITH SCHEMA tb_ext;
CREATE EXTENSION pg_trgm WITH SCHEMA tb_ext;

CREATE FUNCTION tb.fold_vi(p_text text) RETURNS text
LANGUAGE sql STABLE STRICT SET search_path = pg_catalog,tb,pg_temp AS $$
    SELECT btrim(regexp_replace(lower(tb_ext.unaccent('tb_ext.unaccent'::regdictionary,
        normalize(p_text,NFC))),'[^a-z0-9]+',' ','g'))
$$;

-- Không thay thế viết tắt bên trong một từ khác.
CREATE TABLE tb.alias (
    token text PRIMARY KEY CHECK (token ~ '^[a-z0-9]+$'),
    expansion text NOT NULL CHECK (expansion ~ '^[a-z0-9 ]*$')
);
INSERT INTO tb.alias VALUES
('k','khong'),('ko','khong'),('kh','khong'),('hong','khong'),('hok','khong'),
('khum','khong'),('dc','duoc'),('dk','dang ky'),('mn','moi nguoi'),('ntn',''),
('lm','lam'),('cv','cong viec'),('vieclam','viec lam'),('vieconline','viec online'),
('tc','timecoin'),('tt','thanh toan'),('kn','ky nang'),('knang','ky nang'),
('xmk','xac minh ky nang'),('xacminh','xac minh'),('kynang','ky nang'),
('xacminhkynang','xac minh ky nang'),('blockchain','blockchain'),
('kq','ky quy'),('kyquy','ky quy'),('vikyquy','vi ky quy'),('escrow','ky quy'),
('thauchi','thau chi'),('hanmuc','han muc'),('huykeo','huy keo'),('phathuykeo','phat huy keo'),
('giaingan','giai ngan'),('hoantien','hoan tien'),('giucoin','giu coin'),
('minh','minh'),('toi',''),('muon',''),('can',''),('hoi',''),('cho',''),('a',''),
('la',''),('gi',''),('sao',''),('vay',''),('the',''),('nao',''),('tim',''),('voi','');

CREATE FUNCTION tb.normalize_query(p_query text) RETURNS text
LANGUAGE sql STABLE SET search_path = pg_catalog,tb,pg_temp AS $$
    SELECT coalesce(string_agg(nullif(coalesce(a.expansion,t.token),''),' ' ORDER BY t.n),'')
    FROM regexp_split_to_table(fold_vi(p_query),' +') WITH ORDINALITY AS t(token,n)
    LEFT JOIN alias a ON a.token=t.token
$$;

CREATE FUNCTION tb.valid_vector(v real[]) RETURNS boolean
LANGUAGE sql IMMUTABLE STRICT AS $$
    SELECT coalesce(array_ndims(v)=1 AND array_lower(v,1)=1 AND cardinality(v) BETWEEN 2 AND 4096
        AND (SELECT bool_and(x IS NOT NULL AND abs(x)< 'Infinity'::real)
             AND bool_or(x<>0) FROM unnest(v) AS u(x)),false)
$$;

CREATE FUNCTION tb.cosine(a real[],b real[]) RETURNS double precision
LANGUAGE sql IMMUTABLE STRICT AS $$
    SELECT CASE WHEN cardinality(a)=cardinality(b) THEN
        sum(x::float8*y::float8)/nullif(sqrt(sum(x::float8*x::float8)*sum(y::float8*y::float8)),0)
        END FROM unnest(a,b) AS t(x,y)
$$;

-- FAQ do biên tập viên phê duyệt. JOB chỉ chứa trường công khai, không có định danh người đăng.
CREATE TABLE tb.search_doc (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    kind text NOT NULL CHECK (kind IN ('FAQ','JOB')),
    job_id uuid UNIQUE REFERENCES tb.job ON DELETE CASCADE,
    title text NOT NULL CHECK (length(btrim(title)) BETWEEN 1 AND 160),
    body text NOT NULL CHECK (length(btrim(body)) BETWEEN 1 AND 3000),
    tags text NOT NULL DEFAULT '' CHECK (length(tags)<=500),
    published boolean NOT NULL DEFAULT false,
    folded text NOT NULL,
    compact text NOT NULL,
    tokens tsvector NOT NULL,
    revision uuid NOT NULL DEFAULT gen_random_uuid(),
    model text,
    embedding real[],
    CHECK ((kind='JOB') = (job_id IS NOT NULL)),
    CHECK ((embedding IS NULL) = (model IS NULL)),
    CHECK (model IS NULL OR length(btrim(model)) BETWEEN 1 AND 120),
    CHECK (embedding IS NULL OR tb.valid_vector(embedding))
);
CREATE INDEX search_text ON tb.search_doc USING gin(tokens) WHERE published;
CREATE INDEX search_typo ON tb.search_doc USING gin(folded tb_ext.gin_trgm_ops) WHERE published;
CREATE INDEX search_glued ON tb.search_doc USING gin(compact tb_ext.gin_trgm_ops) WHERE published;

CREATE FUNCTION tb.index_text() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    NEW.folded := fold_vi(NEW.title||' '||NEW.tags);
    NEW.compact := replace(NEW.folded,' ','');
    NEW.tokens := setweight(to_tsvector('simple',NEW.folded),'A')
              || setweight(to_tsvector('simple',fold_vi(NEW.body)),'B');
    NEW.revision := gen_random_uuid();
    NEW.model := NULL;
    NEW.embedding := NULL;
    RETURN NEW;
END $$;
CREATE TRIGGER index_doc BEFORE INSERT OR UPDATE OF title,body,tags ON tb.search_doc
    FOR EACH ROW EXECUTE FUNCTION tb.index_text();

CREATE FUNCTION tb.sync_job() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    IF TG_OP='UPDATE' AND (NEW.title,NEW.description,NEW.skill_code,NEW.work_mode)
        IS NOT DISTINCT FROM (OLD.title,OLD.description,OLD.skill_code,OLD.work_mode) THEN
        UPDATE search_doc SET published=NEW.open WHERE job_id=NEW.id;
    ELSE
        INSERT INTO search_doc(kind,job_id,title,body,tags,published)
        VALUES('JOB',NEW.id,NEW.title,NEW.description,NEW.skill_code||' '||NEW.work_mode,NEW.open)
        ON CONFLICT(job_id) DO UPDATE SET title=excluded.title,body=excluded.body,
            tags=excluded.tags,published=excluded.published;
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER index_job AFTER INSERT OR UPDATE ON tb.job
    FOR EACH ROW EXECUTE FUNCTION tb.sync_job();
INSERT INTO tb.search_doc(kind,job_id,title,body,tags,published)
SELECT 'JOB',id,title,description,skill_code||' '||work_mode,open FROM tb.job;

CREATE VIEW tb.embedding_queue AS
    SELECT id,revision,title,body,tags,model FROM tb.search_doc WHERE published;
CREATE FUNCTION tb.save_embedding(p_id uuid,p_revision uuid,p_model text,p_embedding real[])
RETURNS boolean LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    IF p_model IS NULL OR p_embedding IS NULL THEN RAISE EXCEPTION 'MISSING_VECTOR'; END IF;
    UPDATE search_doc SET model=p_model,embedding=p_embedding
        WHERE id=p_id AND revision=p_revision AND published;
    RETURN FOUND;
END $$;

-- Chỉ hai loại nguồn. Lọc điều kiện bắt buộc TRƯỚC xếp hạng trong từng nhánh.
-- RRF dùng thứ hạng thay cho việc cộng trực tiếp các điểm khác thang đo.
CREATE FUNCTION tb.search(p_query text, p_kind text DEFAULT 'FAQ', p_skill text DEFAULT NULL,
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
        FROM search_doc d LEFT JOIN job j ON d.job_id=j.id
        WHERE d.published AND d.kind=p_kind AND (d.kind='FAQ' OR j.open)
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

INSERT INTO tb.search_doc(kind,title,body,tags,published) VALUES
('FAQ','Ví ký quỹ hoạt động thế nào?',
 'Khi hai bên chốt việc, hệ thống giữ toàn bộ giá hợp đồng trong ví ký quỹ. Người làm nhận TimeCoin sau nghiệm thu, trừ phí sàn.',
 'escrow hold giu coin dong bang vi ky quy thanh toan',true),
('FAQ','Hạn mức thấu chi và số dư âm',
 'Ví mới có 0 TimeCoin và được thấu chi tối đa 100 TimeCoin. Khi số dư âm, bạn phải đưa số dư về ít nhất 0 để thuê tiếp.',
 'am tien no coin thue viec khong du so du han muc tin dung',true),
('FAQ','Xác minh kỹ năng để nhận việc chuyên môn cao',
 'Gửi bằng chứng cho người thẩm định. Sau khi hồ sơ được duyệt và sự kiện cấp trên blockchain đủ xác nhận, bạn có thể nhận việc đúng kỹ năng, đủ cấp và còn hạn.',
 'chung chi blockchain mo khoa xac thuc ky nang',true),
('FAQ','Khi nào giải ngân?',
 'Người làm nộp bằng chứng. Nếu người thuê xác nhận, hệ thống giải ngân. Nếu người thuê im lặng và không có tranh chấp, hợp đồng đủ điều kiện giải ngân sau 48 giờ kể từ lúc nộp.',
 'auto release 48h nghiem thu nhan tien',true),
('FAQ','Phạt hủy kèo và hoàn tiền',
 'Mức phạt theo tiến độ và chính sách lúc ký. Nếu người thuê hủy khi đang làm, phần phạt chuyển cho người làm, phần còn lại được hoàn. Sau khi nộp, người thuê phải mở tranh chấp nếu không đồng ý.',
 'refund huy hop dong huy viec',true),
('FAQ','Tranh chấp hợp đồng',
 'Khi một bên mở tranh chấp, tiền ký quỹ bị đóng băng. Trọng tài kiểm tra bằng chứng và quyết định phần TimeCoin của mỗi bên.',
 'khieu nai phan xu trong tai',true);

REVOKE ALL ON ALL FUNCTIONS IN SCHEMA tb FROM PUBLIC;
