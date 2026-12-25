-- F02 · Tìm kiếm và ghép cặp.
-- SQL chỉ làm hai việc: LỌC điều kiện bắt buộc và GOM số liệu. Điểm hợp do Java chấm (matching/domain/Fit).

-- 1. Người làm tự bật thì chủ tin mới thấy mình trong gợi ý. Mặc định tắt.
ALTER TABLE tb.member_profile ADD COLUMN open_to_work boolean NOT NULL DEFAULT false;

-- 2. Lời mời: mỗi người một lần cho mỗi tin. Có lời mời thì báo ngay cho người được mời.
CREATE TABLE tb.job_invite (
    job_id uuid NOT NULL REFERENCES tb.job,
    worker_id uuid NOT NULL REFERENCES tb.member,
    invited_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY (job_id,worker_id));
CREATE FUNCTION tb.notify_invite() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    INSERT INTO notification(member_id,body)
        SELECT NEW.worker_id,'Bạn được mời nhận việc "'||title||'". Xem ở Việc làm, tab Hợp với tôi.' FROM job WHERE id=NEW.job_id;
    RETURN NEW;
END $$;
CREATE TRIGGER notify AFTER INSERT ON tb.job_invite FOR EACH ROW EXECUTE FUNCTION tb.notify_invite();

-- 3. Uy tín: số lượt và điểm trung bình các đánh giá mà một người NHẬN được.
CREATE INDEX rating_received ON tb.rating(ratee_id);
CREATE VIEW tb.reputation AS
    SELECT ratee_id AS member_id,count(*)::integer AS ratings,avg(stars)::float8 AS stars FROM tb.rating GROUP BY ratee_id;

-- 4. Mỗi dòng là một cặp (tin, người làm) mà người đó NỘP ĐƯỢC ĐƠN ngay lúc này.
--    Điều kiện giống hệt tb.reserve_job_application của F12. Cả hai chiều ghép cặp đều đọc từ đây.
CREATE VIEW tb.match_pair AS
SELECT j.id AS job_id,j.title,j.skill_name,j.work_mode,j.price,j.deadline,j.posted_at,
       j.employer_id,CASE WHEN b.show_employer THEN b.display_name END AS employer_name, -- F09: chủ tin tự chọn hiện tên
       p.member_id AS worker_id,p.display_name AS worker_name,p.open_to_work,
       coalesce(s.self_declared_level,0)::integer AS self_level,coalesce(v.level,0)::integer AS verified_level,
       coalesce(p.preferred_mode=j.work_mode,true) AS mode_ok,
       coalesce(p.preferred_skill=j.skill_code,false) AS preferred,
       EXISTS (SELECT FROM tb.job_invite WHERE job_id=j.id AND worker_id=p.member_id) AS invited,
       coalesce(rb.ratings,0) AS employer_ratings,coalesce(rb.stars,0) AS employer_stars,
       coalesce(rp.ratings,0) AS worker_ratings,coalesce(rp.stars,0) AS worker_stars
FROM tb.job_board j
JOIN tb.member_profile b ON b.member_id=j.employer_id
JOIN tb.account ab ON ab.id=b.member_id AND ab.active
JOIN tb.member_profile p ON p.member_id<>j.employer_id
JOIN tb.account ap ON ap.id=p.member_id AND ap.active
LEFT JOIN tb.reputation rb ON rb.member_id=b.member_id
LEFT JOIN tb.reputation rp ON rp.member_id=p.member_id
LEFT JOIN tb.member_skill s ON s.member_id=p.member_id AND s.skill_code=j.skill_code
LEFT JOIN LATERAL (SELECT max(level) AS level FROM tb.verified_skill
                   WHERE member_id=p.member_id AND skill_code=j.skill_code) v ON true
WHERE j.state='OPEN' AND j.required_level<=coalesce(v.level,0)
  AND NOT EXISTS (SELECT FROM tb.job_submission WHERE job_id=j.id AND worker_id=p.member_id);

-- 5. Ai trong p_others có ít nhất một giờ rảnh chung với p_me trong 14 ngày tới. Luật rảnh và bận là của F04.
--    Nhận cả nhóm để lịch mỗi người chỉ tính MỘT lần. Nhờ vậy chấm được mọi cặp mà không phải cắt bớt trước khi chấm.
CREATE FUNCTION tb.free_with(p_me uuid,p_others uuid[]) RETURNS SETOF uuid
LANGUAGE sql STABLE SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
    WITH me AS MATERIALIZED (
        SELECT scheduling_free(p_me,NULL)*tstzmultirange(tstzrange(now(),now()+interval '14 days')) AS free)
    SELECT id FROM me,unnest(p_others) id WHERE me.free<>'{}' AND EXISTS (
        SELECT FROM unnest(me.free*scheduling_free(id,NULL)) both_free WHERE upper(both_free)-lower(both_free)>=interval '1 hour')
$$;
-- scheduling_free tìm hợp đồng theo người. Thiếu hai chỉ mục này thì mỗi lần gọi phải quét cả bảng.
CREATE INDEX contract_employer ON tb.contract(employer_id);
CREATE INDEX contract_worker ON tb.contract(worker_id);

-- 6. Chỉ mục V3 thiếu tên kỹ năng nên gõ "lập trình java" hay "toán" không ra. Thêm tên vào thẻ của mỗi tin.
DO $$ DECLARE old text; new text; BEGIN
    old := pg_get_functiondef('tb.sync_job()'::regprocedure);
    new := replace(old,$sql$NEW.skill_code||' '||NEW.work_mode$sql$,
        $sql$NEW.skill_code||' '||(SELECT label FROM skill WHERE code=NEW.skill_code)||' '||NEW.work_mode$sql$);
    IF new=old THEN RAISE EXCEPTION 'SYNC_JOB_PATCH_FAILED'; END IF;
    EXECUTE new;
END $$;
UPDATE tb.search_doc d SET tags=j.skill_code||' '||k.label||' '||j.work_mode
    FROM tb.job j JOIN tb.skill k ON k.code=j.skill_code WHERE d.job_id=j.id;

-- 7. Tìm theo chữ, không dấu và không cần đúng thứ tự. Có tin chứa ĐỦ MỌI TỪ thì chỉ trả các tin đó.
--    Không có thì coi là gõ sai hoặc dính chữ, trả nhóm gần giống nhất.
--    Chỉ so các tin p_worker nộp được. Nếu không, tin của chính người tìm hay tin đã đóng khớp hơn sẽ đẩy mất tin hợp lệ.
--    Thử cả câu gốc lẫn câu đã thay viết tắt, vì "cv" vừa là viết tắt của "công việc" vừa là kỹ năng Viết CV.
--    Hai câu thường giống nhau, UNION bỏ bớt một để không so hai lần.
CREATE FUNCTION tb.find_jobs(p_query text,p_worker uuid) RETURNS SETOF uuid
LANGUAGE sql STABLE SECURITY DEFINER SET search_path = pg_catalog,tb,tb_ext,pg_temp
SET pg_trgm.word_similarity_threshold = '0.48' AS $$
    WITH near AS (
        SELECT d.job_id,max(CASE WHEN d.tokens @@ plainto_tsquery('simple',q) THEN 2 -- đủ mọi từ
            ELSE greatest(word_similarity(q,d.folded),word_similarity(replace(q,' ',''),d.compact)) END) AS fit
        FROM search_doc d,(SELECT fold_vi(p_query) UNION SELECT normalize_query(p_query)) v(q)
        WHERE d.published AND d.kind='JOB' AND length(q)>=2
          AND (d.tokens @@ plainto_tsquery('simple',q) OR d.folded %> q OR d.compact %> replace(q,' ',''))
          AND EXISTS (SELECT FROM match_pair p WHERE p.job_id=d.job_id AND p.worker_id=p_worker)
        GROUP BY d.job_id)
    SELECT job_id FROM near WHERE fit>=(SELECT max(fit)-0.1 FROM near)
$$;

REVOKE ALL ON FUNCTION tb.notify_invite(),tb.free_with(uuid,uuid[]),tb.find_jobs(text,uuid) FROM PUBLIC;
