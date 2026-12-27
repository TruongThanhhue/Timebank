SET LOCAL plpgsql.check_asserts = on;
SET LOCAL ROLE tb_backend;
DO $$
DECLARE
    ticket tb.report;
    replacement uuid;
BEGIN
    SELECT * INTO STRICT ticket FROM tb.report WHERE reason='Nội dung ban đầu';
    SELECT id INTO STRICT replacement FROM tb.account WHERE email='next@example.test';
    ASSERT ticket.status='NEED_MORE_INFO' AND ticket.revision=2 AND tb.can_claim(ticket);
    ASSERT (SELECT count(*)=3 FROM tb.report_event WHERE report_id=ticket.id);
    ASSERT EXISTS (SELECT FROM tb.report_image WHERE report_id=ticket.id AND revision=0
        AND nonce=decode(repeat('01',12),'hex') AND content=decode(repeat('ab',32),'hex'));
    PERFORM tb.change_report(ticket.id,replacement,2,'CLAIM',NULL,NULL);
    PERFORM tb.change_report(ticket.id,replacement,3,'RESOLVE','Xử lý theo hồ sơ hiện có',NULL);
    ASSERT EXISTS (SELECT FROM tb.report WHERE id=ticket.id AND status='RESOLVED'
        AND reviewer_id=replacement AND revision=4);
    ASSERT (SELECT count(*)=5 FROM tb.report_event WHERE report_id=ticket.id);
END $$;
