-- Use only in a new, disposable database. This file is never executed by the app.
BEGIN;
CREATE SCHEMA tb;
CREATE TABLE tb.skill (
    code text PRIMARY KEY CHECK (code ~ '^[a-z][a-z0-9_-]{0,39}$'),
    label text NOT NULL CHECK (btrim(label) <> '')
);
INSERT INTO tb.skill(code, label) VALUES ('java', 'Java (PostgreSQL)');
COMMIT;
