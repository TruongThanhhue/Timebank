-- Sửa theo bản rà soát V35, mục 06: chỉ được bắt đầu từ giờ đã chốt, nên phạt và tự giải ngân không xảy ra trước giờ hẹn.
-- Hợp đồng ký quỹ trước V34 không có lịch thì bắt đầu như cũ.
DO $$ DECLARE old text; new text; BEGIN
    old := pg_get_functiondef('tb.progress(uuid,uuid,uuid,text,uuid)'::regprocedure);
    new := replace(old,'    IF p_action=''START'' AND e.state=''HELD'' THEN',
        '    IF p_action=''START'' AND EXISTS (SELECT FROM job_schedule WHERE job_id=c.job_id AND starts_at>clock_timestamp())
        THEN RAISE EXCEPTION ''TOO_EARLY''; END IF;
    IF p_action=''START'' AND e.state=''HELD'' THEN');
    IF new=old THEN RAISE EXCEPTION 'PROGRESS_PATCH_FAILED'; END IF;
    EXECUTE new;
END $$;
