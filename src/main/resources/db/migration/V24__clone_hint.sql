-- F15: gợi ý tài khoản trùng (email bỏ dấu chấm và phần +tag). Chỉ để admin xem xét, không tự khóa.
CREATE FUNCTION tb.clone_hints(p_admin uuid) RETURNS TABLE(mailbox text,members uuid[])
LANGUAGE sql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
    SELECT replace(split_part(split_part(lower(email),'@',1),'+',1),'.','')||'@'||split_part(lower(email),'@',2),
           array_agg(id)
    FROM account WHERE EXISTS (SELECT FROM account WHERE id=p_admin AND role='ADMIN' AND active)
    GROUP BY 1 HAVING count(*)>1
$$;
REVOKE ALL ON FUNCTION tb.clone_hints(uuid) FROM PUBLIC;
