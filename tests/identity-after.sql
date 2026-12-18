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
END $test$;
