-- Các kịch bản viết trước V30 cho mọi ví nợ tới 100. Giữ mức cũ trong giao dịch thử, ROLLBACK sẽ bỏ.
-- Luật thật của V30 được thử ở tests/trust.sql.
CREATE OR REPLACE FUNCTION tb.hiring_limit(p_member uuid) RETURNS integer LANGUAGE sql STABLE AS 'SELECT 100';
