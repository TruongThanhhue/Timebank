-- F03. Mỗi phòng chat là một đơn ứng tuyển của F12 nên không cần bảng phòng riêng.
-- Tin nhắn thường: hours, price, status đều NULL. Đề xuất: cả ba đều có giá trị, kèm giờ bắt đầu.
CREATE TABLE tb.negotiation_message (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    room_id uuid NOT NULL REFERENCES tb.job_submission,
    sender_id uuid NOT NULL REFERENCES tb.member,
    body text NOT NULL CHECK (length(btrim(body)) BETWEEN 1 AND 1000),
    hours integer CHECK (hours BETWEEN 1 AND 24),
    price bigint CHECK (price BETWEEN 1 AND 1000000000),
    status text CHECK (status IN ('PENDING','COUNTERED','ACCEPTED')),
    sent_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    starts_at timestamptz,
    CHECK (num_nulls(hours,price,status) IN (0,3)),
    CHECK (starts_at IS NULL OR (status IS NOT NULL AND isfinite(starts_at)))
);
CREATE INDEX negotiation_history ON tb.negotiation_message(room_id,id DESC);
-- Mỗi phòng có tối đa một đề xuất đang chờ và một đề xuất đã chốt.
CREATE UNIQUE INDEX one_pending_offer ON tb.negotiation_message(room_id) WHERE status='PENDING';
CREATE UNIQUE INDEX one_accepted_offer ON tb.negotiation_message(room_id) WHERE status='ACCEPTED';
