-- Sau khi nâng dữ liệu của tests/migration-old.sql lên bản mới nhất: xu, hợp đồng và sổ cái phải còn nguyên.
SET LOCAL plpgsql.check_asserts = on;
DO $$
BEGIN
    ASSERT (SELECT array_agg(balance ORDER BY member_id)=ARRAY[-20,20,-20]::bigint[] FROM tb.wallet
        WHERE member_id::text LIKE '00000000-0000-4000-8000-0000000000a_'), 'vi thanh vien';
    ASSERT (SELECT count(*)=2 FROM tb.contract), 'hop dong';
    ASSERT (SELECT array_agg(balance ORDER BY balance)=ARRAY[0,20]::bigint[] FROM tb.wallet WHERE kind='ESCROW'), 'xu dang giu';
    ASSERT (SELECT count(*)=1 FROM tb.escrow WHERE closed_at IS NULL), 'mot ca con mo';
    ASSERT (SELECT sum(balance)=0 FROM tb.wallet), 'tong xu toan he thong';
    ASSERT NOT EXISTS (SELECT FROM tb.wallet_audit WHERE balance<>journal_balance), 'vi khop so cai';
    ASSERT NOT EXISTS (SELECT FROM tb.posting GROUP BY request_id HAVING sum(delta)<>0), 'moi lenh can bang';
    ASSERT (SELECT label IN ('Java cũ','Java (V8)') FROM tb.skill WHERE code='java'), 'nhan ky nang cu';
    ASSERT NOT EXISTS (SELECT FROM tb.account WHERE role<>'USER' OR active), 'tai khoan V8 giu trang thai, vai tro USER';
END $$;
