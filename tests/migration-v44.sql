-- Dữ liệu của bản F08 đầu tiên. Chỉ chạy trong cụm tạm của tests/migration.ps1.
DO $$
DECLARE
    reporter uuid := gen_random_uuid();
    target uuid := gen_random_uuid();
    first_admin uuid := gen_random_uuid();
    next_admin uuid := gen_random_uuid();
    ticket uuid;
BEGIN
    INSERT INTO tb.member(id) VALUES (reporter),(target),(first_admin),(next_admin);
    INSERT INTO tb.account(id,email,password_hash) VALUES
        (reporter,'reporter@example.test','x'),(target,'target@example.test','x'),
        (first_admin,'first@example.test','x'),(next_admin,'next@example.test','x');
    UPDATE tb.account SET role='ADMIN' WHERE id IN (first_admin,next_admin);
    INSERT INTO tb.report(reporter_id,target_id,reason) VALUES (reporter,target,'Nội dung ban đầu') RETURNING id INTO ticket;
    -- Dữ liệu nhị phân mẫu, chỉ so sánh byte trước và sau nâng cấp.
    INSERT INTO tb.report_image(report_id,revision,nonce,content)
        VALUES (ticket,0,decode(repeat('01',12),'hex'),decode(repeat('ab',32),'hex'));
    PERFORM tb.change_report(ticket,first_admin,0,'CLAIM',NULL,NULL);
    PERFORM tb.change_report(ticket,first_admin,1,'REQUEST_INFO','Vui lòng bổ sung ảnh',NULL);
    PERFORM tb.close_account(first_admin);
END $$;
