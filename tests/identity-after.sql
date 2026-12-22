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
    ASSERT NOT EXISTS (SELECT FROM tb.verified_skill);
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
    RAISE NOTICE 'PASS F11 private files, audit, grants and no skill upgrade';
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
END $test$;
