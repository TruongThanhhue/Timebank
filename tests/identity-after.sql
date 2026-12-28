SET LOCAL plpgsql.check_asserts = on;
DO $test$
BEGIN
    ASSERT (SELECT count(*) FROM tb.account) > 1;
    ASSERT NOT EXISTS (
        SELECT FROM tb.member m LEFT JOIN tb.account a ON a.id=m.id
        LEFT JOIN tb.member_profile p ON p.member_id=m.id
        LEFT JOIN tb.wallet w ON w.member_id=m.id
        WHERE a.id IS NULL OR p.member_id IS NULL OR w.member_id IS NULL
    );
    ASSERT NOT EXISTS (SELECT FROM tb.member_skill GROUP BY member_id HAVING count(*)>30);
    ASSERT NOT EXISTS (SELECT FROM tb.verified_skill v LEFT JOIN tb.proof_event e
        ON v.id=e.proof_id AND e.kind='ISSUE' WHERE e.seq IS NULL);
    ASSERT NOT EXISTS (SELECT FROM tb.proof_permit);
    ASSERT EXISTS (SELECT FROM tb.contract c JOIN tb.credential p ON c.credential_id=p.id
        JOIN tb.proof_event e ON e.proof_id=p.id AND e.kind='REVOKE'
        WHERE p.review_version IS NOT NULL AND c.required_level=2);
    ASSERT NOT EXISTS (SELECT FROM tb.verified_skill WHERE member_id=
        (SELECT id FROM tb.account WHERE email='files-a@example.test'));
    ASSERT (SELECT count(*)=max(seq) FROM tb.proof_event);
    ASSERT EXISTS (SELECT FROM tb.contract c JOIN tb.proof_event e ON e.proof_id=c.credential_id
        JOIN tb.credential p ON c.credential_id=p.id JOIN tb.redaction_version v ON v.id=p.review_version
        JOIN tb.credential_document d ON d.id=v.document_id
        WHERE c.required_level=1 AND d.title='Hồ sơ thay thế' AND e.kind='ISSUE');
    RAISE NOTICE 'PASS F11 signed events, retained contract and closed permits';
    RAISE NOTICE 'PASS F01 + F09, shared UUID and wallet, skill isolation';
    ASSERT NOT has_table_privilege('tb_chatbot','tb.credential_document','SELECT');
    ASSERT NOT has_table_privilege('tb_chatbot','tb.credential_file','SELECT');
    ASSERT NOT has_table_privilege('tb_backend','tb.credential_access_log','UPDATE,DELETE,SELECT');
    ASSERT NOT has_table_privilege('tb_backend','tb.credential_file','UPDATE,DELETE');
    ASSERT NOT EXISTS (SELECT FROM tb.credential_document d LEFT JOIN tb.credential_file f
        ON d.id=f.document_id WHERE f.document_id IS NULL OR d.status <> 'PRIVATE');
    ASSERT EXISTS (SELECT FROM tb.credential_access_log l JOIN tb.account a ON a.id=l.actor_id
        WHERE a.email='files-b@example.test' AND NOT l.allowed AND l.action='ORIGINAL');
    ASSERT EXISTS (SELECT FROM tb.credential_access_log l JOIN tb.account a ON a.id=l.actor_id
        WHERE a.email='admin1@example.test' AND l.allowed AND l.action='ORIGINAL');
    ASSERT NOT EXISTS (SELECT FROM tb.credential_document d WHERE NOT EXISTS
        (SELECT FROM tb.credential_access_log l WHERE l.document_id=d.id AND l.actor_id=d.owner_id
        AND l.action='UPLOAD' AND l.allowed));
    RAISE NOTICE 'PASS F11 private files, audit and grants';
    ASSERT NOT has_table_privilege('tb_chatbot','tb.redaction_page','SELECT');
    ASSERT NOT has_table_privilege('tb_backend','tb.redaction_decision','UPDATE,DELETE');
    ASSERT EXISTS (SELECT FROM tb.redaction_decision WHERE evidence_ok AND image_ok);
    ASSERT NOT EXISTS (SELECT FROM tb.redaction_decision r
        JOIN tb.redaction_version v ON v.id=r.version_id
        JOIN tb.credential_document d ON d.id=v.document_id WHERE d.owner_id=r.reviewer_id);
    ASSERT NOT EXISTS (SELECT FROM tb.redaction_version v
        JOIN tb.credential_file f ON f.document_id=v.document_id AND f.version=1
        WHERE f.page_count<>(SELECT count(*) FROM tb.redaction_page p WHERE p.version_id=v.id));
    RAISE NOTICE 'PASS F11 private review, distinct reviewer, complete pages and grants';
    ASSERT NOT has_table_privilege('tb_backend','tb.profile_consent','SELECT,INSERT,UPDATE,DELETE')
        AND NOT has_any_column_privilege('tb_backend','tb.profile_consent','INSERT'),'V50: lịch sử đồng ý cũ chỉ để tra cứu';
    ASSERT NOT has_column_privilege('tb_backend','tb.credential_document','requested_level','INSERT')
        AND NOT has_column_privilege('tb_backend','tb.credential_document','owner_id','UPDATE')
        AND has_column_privilege('tb_backend','tb.credential_document','is_public','UPDATE');
    ASSERT NOT has_table_privilege('tb_chatbot','tb.member_media','SELECT');
    ASSERT EXISTS (SELECT FROM tb.credential_access_log l JOIN tb.account a ON a.id=l.actor_id
        WHERE a.email='files-b@example.test' AND l.allowed AND l.action='PREVIEW');
    RAISE NOTICE 'PASS F11 public switch, private defaults and profile reads';
END $test$;
