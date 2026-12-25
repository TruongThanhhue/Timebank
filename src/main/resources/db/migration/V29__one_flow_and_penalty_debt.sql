-- Nhóm chốt ngày 24/12/2026. Sao lưu trước: V29 gộp chat và trả giá cũ của V19, V25 vào F03 rồi xóa hai bảng đó.

-- 1. Chỉ còn chat F03, nên giá chỉ còn hai nguồn: đề xuất F03 đã chốt, rồi giá đăng tin.
CREATE OR REPLACE FUNCTION tb.agreed_price(p_job uuid,p_worker uuid) RETURNS bigint
LANGUAGE sql STABLE SET search_path = pg_catalog,tb,pg_temp AS $$
    SELECT coalesce(
        (SELECT m.price FROM negotiation_message m JOIN job_submission s ON s.id=m.room_id
         WHERE s.job_id=p_job AND s.worker_id=p_worker AND m.status='ACCEPTED'),
        (SELECT price FROM job WHERE id=p_job))
$$;
DROP FUNCTION tb.offer_price(uuid,uuid,uuid,bigint),tb.accept_offer(uuid,uuid,uuid,bigint),tb.set_fixed(uuid,uuid);
-- Chuyển lịch sử cũ sang phòng chat F03 rồi mới xóa bảng. Không chuyển được thì dừng, không mất dữ liệu.
DO $$ BEGIN
    IF EXISTS (SELECT FROM tb.offer o WHERE o.accepted AND NOT EXISTS (SELECT FROM tb.contract c WHERE c.job_id=o.job_id)
               AND EXISTS (SELECT FROM tb.job j WHERE j.id=o.job_id AND j.open))
        THEN RAISE EXCEPTION 'OLD_AGREEMENT_OPEN' USING HINT='Hãy ký quỹ các đơn đã chốt giá trong tb.offer trước khi chạy V29.'; END IF;
    IF EXISTS (SELECT job_id,worker_id FROM tb.message UNION SELECT job_id,worker_id FROM tb.offer
               EXCEPT SELECT job_id,worker_id FROM tb.job_submission)
        THEN RAISE EXCEPTION 'OLD_CHAT_WITHOUT_ROOM' USING HINT='Có tin nhắn hoặc giá cũ của đơn không nằm trong tb.job_submission.'; END IF;
END $$;
INSERT INTO tb.negotiation_message(room_id,sender_id,body,sent_at)
    SELECT s.id,m.sender_id,m.body,m.created_at FROM tb.message m JOIN tb.job_submission s USING(job_id,worker_id) ORDER BY m.id;
INSERT INTO tb.negotiation_message(room_id,sender_id,body)
    SELECT s.id,o.proposed_by,'Giá cũ '||o.price||' TimeCoin'||CASE WHEN o.accepted THEN ' (đã chốt)' ELSE ' (chưa chốt)' END
    FROM tb.offer o JOIN tb.job_submission s USING(job_id,worker_id);
DROP TABLE tb.offer,tb.message;
DROP FUNCTION tb.notify_message();
ALTER TABLE tb.job DROP COLUMN negotiable;

-- 2. Không nạp xu. Giữ ví MINT và loại lệnh TOPUP để đọc và đảo được giao dịch cũ (nếu có).
DROP FUNCTION tb.top_up(uuid,uuid,uuid,bigint);

-- 3. Người làm hủy kèo: ví được âm tới hạn mức thấu chi để trả phạt.
DO $$ DECLARE old text; new text; BEGIN
    old := pg_get_functiondef('tb.settle(uuid,uuid,uuid,text,bigint,uuid)'::regprocedure);
    new := replace(old,'greatest(0,worker.balance)','worker.balance+worker.credit_limit');
    new := replace(new,'-- Không tạo thấu chi mới để nộp phạt. Chỉ thu phần khả dụng dương.',
                       '-- Phạt được ghi nợ vào ví, nhiều nhất tới hạn mức thấu chi.');
    IF new=old THEN RAISE EXCEPTION 'SETTLE_PATCH_FAILED'; END IF;
    EXECUTE new;
END $$;
