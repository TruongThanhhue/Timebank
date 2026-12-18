-- F01 Xác thực (PR 02). Dùng bảng chung tb.member (F06/F13/F14 đã tham chiếu) làm "người";
-- tb.account chỉ giữ thông tin đăng nhập, khóa chính là chính id của tb.member.
-- Số phiên bản V8 là tạm: đánh lại cho đúng thứ tự khi gộp với các PR khác.

CREATE TABLE tb.account (
    id              uuid PRIMARY KEY REFERENCES tb.member(id) ON DELETE CASCADE,
    email           varchar(254) NOT NULL CHECK (email = lower(email)),
    password_hash   varchar(100) NOT NULL,
    active          boolean      NOT NULL DEFAULT true,
    failed_attempts integer      NOT NULL DEFAULT 0 CHECK (failed_attempts >= 0),
    locked_until    timestamptz,
    created_at      timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT account_email_key UNIQUE (email)
);

CREATE TABLE tb.password_reset_token (
    id         uuid PRIMARY KEY,
    member_id  uuid        NOT NULL REFERENCES tb.account(id) ON DELETE CASCADE,
    token_hash char(64)    NOT NULL UNIQUE,
    expires_at timestamptz NOT NULL,
    used_at    timestamptz,
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX password_reset_token_member ON tb.password_reset_token (member_id, created_at DESC);
