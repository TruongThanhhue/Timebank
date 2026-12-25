\set ON_ERROR_STOP 1
BEGIN;
SET LOCAL ROLE tb_backend;
DO $$ BEGIN
    BEGIN PERFORM tb.rate(gen_random_uuid(),gen_random_uuid(),5); RAISE 'SHOULD_FAIL';
    EXCEPTION WHEN others THEN ASSERT SQLERRM='RATING_NOT_ALLOWED', SQLERRM; END;
END $$;
SELECT count(*) FROM tb.job j JOIN tb.member_skill s USING (skill_code) WHERE j.open AND j.deadline>clock_timestamp();
SELECT count(*) FROM tb.message m JOIN tb.application a USING (job_id,worker_id);
SELECT count(*) FROM tb.notification;
ROLLBACK;
SELECT * FROM tb.clone_hints(gen_random_uuid());
