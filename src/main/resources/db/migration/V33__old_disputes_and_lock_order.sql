-- Sửa theo bản nghiệm thu V32.

-- 1. V32 gắn nhãn REPORT cho mọi đơn cũ. Đơn do tb.open_dispute của V31 tạo ra có đủ dấu vết:
-- cùng hợp đồng, cùng người, khóa lệnh trùng mã vụ việc, ghi ngay sau lệnh DISPUTE.
-- Thiếu một dấu vết thì giữ nguyên, trang ADMIN hiện thêm dòng UNCLEAR để rà tay.
UPDATE tb.report r SET kind='DISPUTE' FROM tb.command c
WHERE r.kind='REPORT' AND c.action='DISPUTE' AND c.contract_id=r.contract_id AND c.actor_id=r.reporter_id
  AND c.arguments=jsonb_build_array(c.request_id)
  AND r.created_at BETWEEN c.created_at AND c.created_at+interval '1 second'
  AND NOT EXISTS (SELECT FROM tb.report d WHERE d.contract_id=r.contract_id AND d.reporter_id=r.reporter_id AND d.kind='DISPUTE');

-- 2. Một thứ tự khóa cho mọi bút toán: ví thành viên và ví ký quỹ theo id, ví hệ thống sau cùng.
-- Trước đây tặng coin khóa ví hệ thống trước, còn đảo giao dịch khóa ví thành viên trước, nên có thể chờ nhau.
CREATE OR REPLACE FUNCTION tb.stamp_transfer() RETURNS trigger
LANGUAGE plpgsql SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    PERFORM FROM wallet WHERE id IN (NEW.debit_id,NEW.credit_id)
        ORDER BY kind IN ('TREASURY','MINT'),id FOR NO KEY UPDATE;
    NEW.posted_at := clock_timestamp();
    RETURN NEW;
END $$;
