-- Nâng cấp từ V8. Giữ nguyên thành viên, ví, hồ sơ và danh mục hiện có.
ALTER TABLE tb.account ADD COLUMN session_stamp uuid NOT NULL DEFAULT gen_random_uuid();

CREATE FUNCTION tb.rotate_session_stamp() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog, pg_temp AS $$
BEGIN
    NEW.session_stamp := gen_random_uuid();
    RETURN NEW;
END $$;

CREATE TRIGGER invalidate_sessions BEFORE UPDATE OF password_hash, active ON tb.account
FOR EACH ROW WHEN (OLD.password_hash IS DISTINCT FROM NEW.password_hash
                OR OLD.active IS DISTINCT FROM NEW.active)
EXECUTE FUNCTION tb.rotate_session_stamp();

ALTER TABLE tb.member_profile
    ADD COLUMN bio varchar(500) NOT NULL DEFAULT '',
    ADD COLUMN updated_at timestamptz NOT NULL DEFAULT now();

INSERT INTO tb.member_profile(member_id, display_name)
SELECT id, 'Thành viên' FROM tb.account
ON CONFLICT (member_id) DO NOTHING;

ALTER TABLE tb.skill ADD COLUMN category varchar(40) NOT NULL DEFAULT 'Khác'
    CHECK (btrim(category) <> '');

INSERT INTO tb.skill(code, label, category) VALUES
    ('java', 'Lập trình Java', 'Công nghệ'),
    ('python', 'Lập trình Python', 'Công nghệ'),
    ('web-design', 'Thiết kế web', 'Công nghệ'),
    ('excel', 'Excel nâng cao', 'Công nghệ'),
    ('english', 'Tiếng Anh giao tiếp', 'Ngoại ngữ'),
    ('ielts', 'Luyện thi IELTS', 'Ngoại ngữ'),
    ('math', 'Toán cao cấp', 'Học thuật'),
    ('cv', 'Viết CV và phỏng vấn', 'Kỹ năng mềm'),
    ('design', 'Thiết kế đồ họa', 'Sáng tạo'),
    ('video', 'Dựng video', 'Sáng tạo'),
    ('photography', 'Chụp ảnh', 'Sáng tạo'),
    ('guitar', 'Guitar', 'Âm nhạc')
ON CONFLICT (code) DO UPDATE SET category = EXCLUDED.category;

CREATE TABLE tb.member_skill (
    member_id uuid NOT NULL REFERENCES tb.member_profile(member_id) ON DELETE CASCADE,
    skill_code text NOT NULL REFERENCES tb.skill(code),
    self_declared_level smallint NOT NULL CHECK (self_declared_level BETWEEN 1 AND 5),
    PRIMARY KEY (member_id, skill_code)
);
CREATE INDEX member_skill_by_code ON tb.member_skill(skill_code, member_id);
COMMENT ON TABLE tb.member_skill IS 'F09 tự khai 1–5. Chỉ tb.verified_skill của F11 cấp quyền nhận việc chuyên môn.';
