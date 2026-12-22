-- Chạy một lần trong cụm PostgreSQL mới. Các nhóm này không có mật khẩu và không thể tự đăng nhập.
CREATE ROLE tb_chatbot NOLOGIN;
CREATE ROLE tb_backend NOLOGIN;
CREATE ROLE tb_reviewer NOLOGIN;
CREATE ROLE tb_chain NOLOGIN;
CREATE ROLE tb_judge NOLOGIN;
CREATE ROLE tb_timer NOLOGIN;
CREATE ROLE tb_indexer NOLOGIN;

CREATE ROLE tb_signer NOLOGIN;
