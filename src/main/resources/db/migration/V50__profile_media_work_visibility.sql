INSERT INTO tb.schema_version VALUES (50);

-- 1. Ảnh đại diện, ảnh bìa và CV. Mỗi người một tệp mỗi loại, tải lên lần nữa là thay tệp cũ.
CREATE TABLE tb.member_media (
    member_id uuid NOT NULL REFERENCES tb.member_profile,
    kind text NOT NULL CHECK (kind IN ('avatar','cover','cv')),
    bytes bytea NOT NULL CHECK (octet_length(bytes) BETWEEN 1 AND 4194304),
    updated_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY (member_id,kind)
);
REVOKE ALL ON tb.member_media FROM PUBLIC;

-- 2. Công việc trong hồ sơ. done=true: đã làm xong và người thuê đã trả coin. done=false: đã đăng tuyển.
CREATE VIEW tb.member_work AS
SELECT c.worker_id AS member_id,true AS done,j.id,j.title,k.label AS skill_name,j.work_mode,j.price,'FILLED' AS state,e.closed_at AS at
FROM tb.escrow e JOIN tb.contract c ON c.id=e.contract_id JOIN tb.job j ON j.id=c.job_id JOIN tb.skill k ON k.code=j.skill_code
WHERE e.state='RELEASED'
UNION ALL
SELECT employer_id,false,id,title,skill_name,work_mode,price,state,posted_at FROM tb.job_board;
REVOKE ALL ON tb.member_work FROM PUBLIC;

-- 3. Gửi CV và kỹ năng trong phòng chat. CV tải được khi người gửi đã gửi hồ sơ vào đúng phòng đó.
ALTER TABLE tb.negotiation_message ADD COLUMN with_profile boolean NOT NULL DEFAULT false;
CREATE VIEW tb.sent_cv AS
SELECT DISTINCT ON (m.room_id,m.sender_id) m.room_id,m.sender_id,f.bytes FROM tb.negotiation_message m
JOIN tb.member_media f ON f.member_id=m.sender_id AND f.kind='cv' JOIN tb.account a ON a.id=m.sender_id AND a.active
WHERE m.with_profile;
-- Tối đa 10 kỹ năng, kỹ năng đã xác minh đứng trước, để tin nhắn không quá 1000 ký tự.
CREATE VIEW tb.member_resume AS
SELECT p.member_id,
    ARRAY(SELECT k.label||coalesce(' '||s.self_declared_level||'/5','')||coalesce(' (đã xác minh cấp '||v.level||')','')
          FROM (SELECT * FROM tb.member_skill WHERE member_id=p.member_id) s
          FULL JOIN (SELECT skill_code,max(level) AS level FROM tb.verified_skill WHERE member_id=p.member_id GROUP BY skill_code) v
              USING (skill_code)
          JOIN tb.skill k ON k.code=skill_code
          ORDER BY v.level DESC NULLS LAST,s.self_declared_level DESC NULLS LAST,k.label LIMIT 10) AS skills,
    (SELECT replace(round(stars::numeric,1)::text,'.',',')||' ★ ('||ratings||' người đánh giá)'
     FROM tb.reputation WHERE member_id=p.member_id AND role='WORKER') AS rating,
    (SELECT count(*) FROM tb.member_work WHERE member_id=p.member_id AND done)::integer AS done,
    EXISTS (SELECT FROM tb.member_media WHERE member_id=p.member_id AND kind='cv') AS cv
FROM tb.member_profile p;
REVOKE ALL ON tb.sent_cv,tb.member_resume FROM PUBLIC;

-- 4. Chứng chỉ: chủ tự bật hoặc tắt công khai lúc nào cũng được, thay cho việc đồng ý từng lần ở V14.
--    Lịch sử đồng ý cũ (tb.profile_consent) giữ nguyên để tra cứu, ứng dụng không dùng nữa.
ALTER TABLE tb.credential_document ADD COLUMN is_public boolean NOT NULL DEFAULT false;
UPDATE tb.credential_document SET is_public=true WHERE id IN (SELECT document_id FROM tb.shared_credential); -- đang hiện trên hồ sơ
DROP VIEW tb.shared_credential;
-- Như V49, chỉ đổi phần chứng chỉ.
CREATE OR REPLACE FUNCTION tb.stop_account(p_member uuid) RETURNS void
LANGUAGE plpgsql SET search_path=pg_catalog,tb,pg_temp AS $$
DECLARE b booking%ROWTYPE;
BEGIN
    UPDATE job SET open=false WHERE employer_id=p_member AND open;
    UPDATE job_submission s SET status=CASE j.employer_id WHEN p_member THEN 'REJECTED' ELSE 'WITHDRAWN' END
        FROM job j WHERE j.id=s.job_id AND p_member IN (j.employer_id,s.worker_id)
          AND (s.status='SUBMITTED' OR s.status='ACCEPTED' AND NOT EXISTS (SELECT FROM contract WHERE job_id=j.id));

    -- Mở lại tài khoản thì chứng chỉ không tự công khai lại, chủ phải bật lại.
    UPDATE credential_document SET is_public=false WHERE owner_id=p_member AND is_public;

    PERFORM scheduling_lock(p_member,p_member); -- cùng khóa với F04, không ai kịp gửi thêm lời mời
    FOR b IN SELECT * FROM booking WHERE p_member IN (requester_id,recipient_id) AND starts_at>clock_timestamp()
        AND status IN ('PENDING','CONFIRMED','RESCHEDULE_PENDING')
    LOOP
        UPDATE booking SET status='CANCELLED',version=b.version+1,updated_at=clock_timestamp(),
            change_author=NULL,change_start=NULL,change_end=NULL WHERE id=b.id;
        INSERT INTO booking_event VALUES(b.id,b.version+1,p_member,'CANCEL','CANCELLED',b.starts_at,b.ends_at,clock_timestamp());
        INSERT INTO notification(member_id,body) VALUES(
            CASE p_member WHEN b.requester_id THEN b.recipient_id ELSE b.requester_id END,
            'Lịch hẹn "'||b.title||'" đã hủy vì đối tác ngừng dùng tài khoản.');
    END LOOP;
END $$;

--    Cấp do quản trị viên chọn lúc duyệt, chủ hồ sơ không phải đề nghị nữa. Hồ sơ cũ vẫn dùng cấp đã đề nghị,
--    vì cấp nằm trong nội dung đã ký.
ALTER TABLE tb.credential_document ALTER COLUMN requested_level DROP NOT NULL;
ALTER TABLE tb.redaction_decision ADD COLUMN level smallint CHECK (level BETWEEN 1 AND 3),
    ADD CONSTRAINT approved_has_level CHECK (level IS NOT NULL OR NOT (evidence_ok AND image_ok)) NOT VALID;
CREATE OR REPLACE VIEW tb.latest_redaction WITH (security_invoker=true) AS -- như V12, thêm cột cuối
SELECT DISTINCT ON (v.document_id) v.document_id,v.id,v.revision,
    CASE WHEN s.version_id IS NULL THEN 'DRAFT'
         WHEN d.version_id IS NULL THEN 'PENDING'
         WHEN d.evidence_ok AND d.image_ok THEN 'APPROVED'
         ELSE 'RETURNED' END AS review_state,
    d.decided_at,d.evidence_ok,d.image_ok,d.issuer,d.valid_until,d.feedback,d.level
FROM tb.redaction_version v
LEFT JOIN tb.redaction_submission s ON s.version_id=v.id
LEFT JOIN tb.redaction_decision d ON d.version_id=v.id
ORDER BY v.document_id,v.revision DESC;
CREATE OR REPLACE VIEW tb.proof_source AS -- như V41, chỉ đổi cách lấy cấp
SELECT v.id AS version_id, v.document_id, v.revision, d.owner_id, d.skill_code, coalesce(r.level,d.requested_level) AS requested_level,
       f.sha256 AS evidence, pages.digest AS redacted, r.reviewer_id, r.issuer,
       (r.valid_until+1)::timestamp AT TIME ZONE 'Asia/Ho_Chi_Minh' AS expires_at
FROM tb.redaction_version v
JOIN tb.credential_document d ON d.id=v.document_id
JOIN tb.credential_file f ON f.document_id=d.id AND f.version=1
JOIN tb.redaction_decision r ON r.version_id=v.id AND r.valid_until < '10000-01-01'
JOIN LATERAL (
    SELECT sha256(string_agg(p.digest,''::bytea ORDER BY page_no)) AS digest
    FROM tb.redaction_page p WHERE p.version_id=v.id
    HAVING count(*)=f.page_count AND max(page_no)=f.page_count
) pages ON true
WHERE r.evidence_ok AND r.image_ok AND r.reviewer_id<>d.owner_id AND isfinite(r.valid_until)
  AND NOT EXISTS (SELECT FROM tb.redaction_version newer
                  WHERE newer.document_id=v.document_id AND newer.revision>v.revision);

-- 5. Thêm kỹ năng. terms là các từ gần nghĩa, không dấu, để trợ lý hiểu "làm bánh kem" là kỹ năng Làm bánh.
INSERT INTO tb.skill(code,label,category,terms)
SELECT code,label,category,tb.fold_vi(label)||', '||terms FROM (VALUES
('javascript','Lập trình JavaScript','Công nghệ','typescript, nodejs, vue, angular'),
('cpp','Lập trình C/C++','Công nghệ','ngon ngu c, cau truc du lieu, giai thuat, con tro'),
('csharp','Lập trình C#','Công nghệ','dotnet, winforms, unity'),
('php','Lập trình PHP','Công nghệ','laravel'),
('sql','SQL và cơ sở dữ liệu','Công nghệ','database, mysql, postgresql, truy van'),
('mobile-app','Lập trình ứng dụng di động','Công nghệ','android, ios, flutter, kotlin, react native'),
('data-analysis','Phân tích dữ liệu','Công nghệ','power bi, tableau, thong ke'),
('software-testing','Kiểm thử phần mềm','Công nghệ','tester, test case, selenium, qa'),
('network','Mạng máy tính','Công nghệ','router, wifi, cisco, ccna'),
('computer-repair','Cài đặt và sửa máy tính','Công nghệ','cai win, laptop, phan cung, phan mem'),
('word','Soạn thảo Word','Công nghệ','dinh dang van ban, trinh bay bao cao, muc luc'),
('powerpoint','Làm slide PowerPoint','Công nghệ','trinh chieu, bai thuyet trinh'),
('translation','Dịch thuật','Ngoại ngữ','phien dich, bien dich, ban dich'),
('toeic','Luyện thi TOEIC','Ngoại ngữ','part 7, chung chi tieng anh'),
('japanese','Tiếng Nhật','Ngoại ngữ','jlpt, n3, kanji'),
('korean','Tiếng Hàn','Ngoại ngữ','topik'),
('chinese','Tiếng Trung','Ngoại ngữ','hsk, hoa ngu'),
('french','Tiếng Pháp','Ngoại ngữ','delf'),
('german','Tiếng Đức','Ngoại ngữ','goethe'),
('school-math','Toán phổ thông','Học thuật','toan cap 2, toan cap 3, thi dai hoc'),
('statistics','Xác suất thống kê','Học thuật','kiem dinh, spss, hoi quy'),
('physics','Vật lý','Học thuật','ly 12, co hoc, dien hoc'),
('chemistry','Hóa học','Học thuật','hoa huu co, hoa vo co'),
('biology','Sinh học','Học thuật','di truyen, sinh 12'),
('literature','Ngữ văn','Học thuật','van hoc, viet van, nghi luan'),
('history','Lịch sử và địa lý','Học thuật','su dia, on thi su'),
('essay','Viết tiểu luận và báo cáo','Học thuật','luan van, khoa luan, trich dan'),
('public-speaking','Thuyết trình','Kỹ năng mềm','noi truoc dam dong, mc, dan chuong trinh'),
('content-writing','Viết nội dung','Kỹ năng mềm','content, viet bai, blog, copywriting'),
('event','Tổ chức sự kiện','Kỹ năng mềm','su kien, hoi thao, tiec'),
('marketing','Marketing online','Kinh doanh','quang cao, facebook ads, seo, fanpage'),
('accounting','Kế toán','Kinh doanh','so sach, thue, misa, bao cao tai chinh'),
('sales','Bán hàng','Kinh doanh','tu van khach hang, livestream, shopee'),
('ui-ux','Thiết kế UI/UX','Sáng tạo','figma, trai nghiem nguoi dung, wireframe'),
('drawing','Vẽ tranh','Sáng tạo','ky hoa, mau nuoc, chan dung'),
('handmade','Đồ thủ công','Sáng tạo','dan len, moc len, lam thiep'),
('makeup','Trang điểm và làm tóc','Sáng tạo','make up, trang diem co dau'),
('piano','Piano và organ','Âm nhạc','dan piano, dan organ'),
('singing','Thanh nhạc','Âm nhạc','hoc hat, luyen giong'),
('fitness','Tập gym','Thể thao','the hinh, giam can, tang co, huan luyen vien'),
('yoga','Yoga','Thể thao','thien, gian co'),
('badminton','Cầu lông','Thể thao','danh cau, vot cau'),
('football','Bóng đá','Thể thao','da bong, futsal'),
('swimming','Bơi lội','Thể thao','day boi, boi ech, boi sai'),
('chess','Cờ vua','Thể thao','danh co, co tuong'),
('cooking','Nấu ăn','Đời sống','dau bep, mon an, nau tiec'),
('baking','Làm bánh','Đời sống','banh kem, banh ngot, bakery'),
('cleaning','Dọn dẹp nhà cửa','Đời sống','don nha, ve sinh nha, giat giu'),
('delivery','Giao hàng và chuyển đồ','Đời sống','ship do, van chuyen, chuyen tro, chuyen nha'),
('home-repair','Sửa điện nước tại nhà','Đời sống','sua ong nuoc, bong den, tho dien, lap dat'),
('vehicle-repair','Sửa xe','Đời sống','xe may, xe dap, thay nhot'),
('childcare','Trông trẻ','Đời sống','giu tre, cham be, bao mau'),
('elder-care','Chăm sóc người già','Đời sống','nguoi cao tuoi, nguoi benh'),
('pet-care','Chăm sóc thú cưng','Đời sống','cho meo, dat cho, tam cho'),
('gardening','Làm vườn','Đời sống','trong cay, cay canh, cat co'),
('sewing','May vá','Đời sống','may do, sua quan ao')) s(code,label,category,terms)
ON CONFLICT (code) DO NOTHING;

-- 6. Hướng dẫn của trợ lý theo giao diện mới.
UPDATE tb.search_doc d SET body=replace(d.body,t.old,t.new) FROM (VALUES
('Đánh giá đối tác thế nào?','Hợp đồng xong thì mở Đánh giá, tab Đánh giá đối tác,','Hợp đồng xong thì mở Hồ sơ, tab Đánh giá,'),
('Tố cáo người dùng hoặc tin đăng thế nào?','hoặc mở Đánh giá, chọn Gửi tố cáo.','hoặc mở Hồ sơ, bấm Tố cáo rồi chọn Gửi tố cáo.'),
('Tìm việc và ứng tuyển thế nào?','chọn tin rồi bấm Ứng tuyển, viết lời nhắn và Gửi đơn.',
    'hoặc tab Việc ở gần để xem trên bản đồ. Chọn tin rồi bấm Ứng tuyển, viết lời nhắn và Gửi đơn, hoặc bấm Thương lượng để nhắn cho người thuê.'),
('Xác minh kỹ năng bằng chứng chỉ thế nào?','che thông tin riêng rồi gửi xét duyệt.',
    'che thông tin riêng rồi gửi xét duyệt. Mỗi chứng chỉ có nút chuyển giữa Riêng tư và Công khai, bản gốc luôn riêng tư.')
) t(title,old,new) WHERE d.kind='FAQ' AND d.title=t.title;
