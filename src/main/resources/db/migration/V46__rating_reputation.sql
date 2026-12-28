-- F07 · Đánh giá và điểm uy tín.
INSERT INTO tb.schema_version VALUES (46);

-- 1. Từ V19 chỉ có số sao. Thêm nhận xét, điểm nổi bật, giờ gửi và người đã ẩn nhận xét.
ALTER TABLE tb.rating
    ADD COLUMN id uuid NOT NULL DEFAULT gen_random_uuid() UNIQUE,        -- mã đưa ra ngoài, không cho biết là hợp đồng nào
    ADD COLUMN tags text NOT NULL DEFAULT '',
    ADD COLUMN comment text CHECK (length(comment) BETWEEN 10 AND 500),  -- NULL là đánh giá có từ trước V46
    ADD COLUMN created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    ADD COLUMN hidden_by uuid REFERENCES tb.member;                      -- quản trị viên đã ẩn nhận xét
UPDATE tb.rating r SET created_at=e.closed_at FROM tb.escrow e WHERE e.contract_id=r.contract_id;

-- 2. MỌI luật của F07 nằm ở view này. Mỗi hợp đồng đã xong thành hai dòng: người thuê chấm người làm, người làm chấm người thuê.
--    role là vai của người ĐƯỢC chấm. stars NULL là chưa chấm. due là hạn chấm, 14 ngày sau khi hợp đồng kết thúc.
--    Đánh giá chỉ hiện (visible) khi cả hai đã gửi hoặc đã hết hạn, để không ai xem trước rồi chấm trả đũa.
--    LEFT JOIN các bảng chỉ để lấy tên: nơi nào không cần tên thì PostgreSQL tự bỏ qua bảng đó.
CREATE VIEW tb.rating_board AS
SELECT s.contract_id,s.rater_id,s.ratee_id,s.role,d.due,
       r.id,r.stars,r.tags,CASE WHEN r.hidden_by IS NULL THEN r.comment END AS comment,r.hidden_by IS NOT NULL AS hidden,r.created_at,
       back.stars IS NOT NULL AS answered,
       r.stars IS NOT NULL AND (back.stars IS NOT NULL OR d.due<=now()) AS visible,
       j.title,k.label AS skill,pr.display_name AS rater_name,pe.display_name AS ratee_name
FROM (SELECT id AS contract_id,job_id,skill_code,employer_id AS rater_id,worker_id AS ratee_id,'WORKER' AS role FROM tb.contract
      UNION ALL
      SELECT id,job_id,skill_code,worker_id,employer_id,'EMPLOYER' FROM tb.contract) s
JOIN tb.escrow e ON e.contract_id=s.contract_id AND e.state IN ('RELEASED','RESOLVED')
CROSS JOIN LATERAL (SELECT e.closed_at+interval '14 days' AS due) d
LEFT JOIN tb.rating r ON r.contract_id=s.contract_id AND r.rater_id=s.rater_id
LEFT JOIN tb.rating back ON back.contract_id=s.contract_id AND back.rater_id=s.ratee_id
LEFT JOIN tb.job j ON j.id=s.job_id
LEFT JOIN tb.skill k ON k.code=s.skill_code
LEFT JOIN tb.member_profile pr ON pr.member_id=s.rater_id
LEFT JOIN tb.member_profile pe ON pe.member_id=s.ratee_id;

-- 3. Gửi đánh giá. Khóa chính (contract_id, rater_id) giữ cho mỗi bên chỉ chấm một lần, kể cả khi bấm hai lần cùng lúc.
DROP FUNCTION tb.rate(uuid,uuid,integer);
CREATE FUNCTION tb.rate(p_contract uuid,p_rater uuid,p_stars integer,p_tags text DEFAULT '',p_comment text DEFAULT NULL) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE b rating_board%ROWTYPE;
BEGIN
    SELECT * INTO b FROM rating_board WHERE contract_id=p_contract AND rater_id=p_rater;
    IF NOT FOUND THEN RAISE EXCEPTION 'RATING_NOT_ALLOWED'; END IF; -- hợp đồng chưa xong, hoặc không phải của mình
    IF b.due<=clock_timestamp() THEN RAISE EXCEPTION 'RATING_CLOSED'; END IF;
    INSERT INTO rating(contract_id,rater_id,ratee_id,stars,tags,comment)
        VALUES(p_contract,p_rater,b.ratee_id,p_stars,p_tags,p_comment) ON CONFLICT DO NOTHING;
    IF NOT FOUND THEN RAISE EXCEPTION 'ALREADY_RATED'; END IF;
    INSERT INTO notification(member_id,body) VALUES(b.ratee_id,'Đối tác đã đánh giá bạn ở việc "'||b.title
        ||'". Bạn xem được khi cả hai đã gửi, hoặc từ '||to_char(b.due AT TIME ZONE 'Asia/Ho_Chi_Minh','HH24:MI DD/MM/YYYY')||'.');
END $$;
REVOKE ALL ON FUNCTION tb.rate(uuid,uuid,integer,text,text) FROM PUBLIC;

-- 4. Điểm uy tín theo từng vai, tính lúc đọc nên không bao giờ lệch với các đánh giá.
--    Mỗi người chấm chỉ có MỘT phiếu cho mỗi vai, là phiếu mới nhất. Hai tài khoản thuê nhau nhiều lần cũng không đẩy điểm lên được.
CREATE OR REPLACE VIEW tb.reputation AS
SELECT ratee_id AS member_id,count(*)::integer AS ratings,avg(stars)::float8 AS stars,role
FROM (SELECT DISTINCT ON (ratee_id,role,rater_id) ratee_id,role,stars FROM tb.rating_board
      WHERE visible ORDER BY ratee_id,role,rater_id,created_at DESC) newest
GROUP BY ratee_id,role;

-- 5. F02: xét chủ tin theo điểm người thuê, xét người làm theo điểm người làm. Phần còn lại giữ nguyên như V38.
CREATE OR REPLACE VIEW tb.match_pair AS
SELECT j.id AS job_id,j.title,j.skill_name,j.work_mode,j.price,j.deadline,j.posted_at,
       j.employer_id,CASE WHEN b.show_employer THEN b.display_name END AS employer_name,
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
LEFT JOIN tb.reputation rb ON rb.member_id=b.member_id AND rb.role='EMPLOYER'
LEFT JOIN tb.reputation rp ON rp.member_id=p.member_id AND rp.role='WORKER'
LEFT JOIN tb.member_skill s ON s.member_id=p.member_id AND s.skill_code=j.skill_code
LEFT JOIN LATERAL (SELECT max(level) AS level FROM tb.verified_skill
                   WHERE member_id=p.member_id AND skill_code=j.skill_code) v ON true
WHERE j.state='OPEN' AND j.required_level<=coalesce(v.level,0)
  AND NOT EXISTS (SELECT FROM tb.job_submission WHERE job_id=j.id AND worker_id=p.member_id);
