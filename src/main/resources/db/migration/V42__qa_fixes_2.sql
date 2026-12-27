-- Sửa tiếp theo báo cáo kiểm thử ngày 26/12/2026 (mã lỗi R06, B10, S02, S04, S05 và cày xu bằng tài khoản phụ).
INSERT INTO tb.schema_version VALUES (42);

-- R06. Đăng nhập sai nay đếm theo người thử, không khóa tài khoản nữa.
COMMENT ON COLUMN tb.account.failed_attempts IS 'Không dùng từ V42';
COMMENT ON COLUMN tb.account.locked_until IS 'Không dùng từ V42';

-- Cày xu: tài khoản phụ nhận việc của tài khoản chính rồi tự hủy, tiền phạt ghi nợ chảy hết vào tài khoản chính.
-- Nay ai chưa xác minh email thì chỉ bị thu phần đang có trong ví, không được nợ tiền phạt.
DO $$ DECLARE old text; new text; BEGIN
    old := pg_get_functiondef('tb.settle(uuid,uuid,uuid,text,bigint,uuid)'::regprocedure);
    new := replace(old,'paid := least(due,worker.balance+worker.credit_limit);',
        'paid := greatest(0,least(due,worker.balance+CASE WHEN EXISTS (SELECT FROM account
                WHERE id=c.worker_id AND email_verified_at IS NOT NULL) THEN worker.credit_limit ELSE 0 END));');
    IF new=old THEN RAISE EXCEPTION 'SETTLE_PATCH_FAILED'; END IF;
    EXECUTE new;
END $$;

-- B10. Một hợp đồng hỏng từng chặn mọi hợp đồng đứng sau nó. Nay ghi cảnh báo, bỏ qua và làm hợp đồng kế tiếp.
-- Mỗi lần gọi vẫn chỉ giải ngân một hợp đồng.
CREATE OR REPLACE FUNCTION tb.release_due() RETURNS SETOF uuid
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE v_id uuid;
BEGIN
    FOR v_id IN SELECT contract_id FROM escrow
        WHERE state='SUBMITTED' AND submitted_at<=clock_timestamp()-interval '48 hours'
          AND can_auto_release(contract_id)
        ORDER BY submitted_at
    LOOP
        PERFORM FROM escrow WHERE contract_id=v_id AND state='SUBMITTED' FOR UPDATE SKIP LOCKED;
        CONTINUE WHEN NOT FOUND; -- người thuê đang duyệt hoặc vừa duyệt xong
        BEGIN
            RETURN NEXT settle(gen_random_uuid(),NULL,v_id,'AUTO_RELEASE',NULL,NULL);
            RETURN;
        EXCEPTION WHEN OTHERS THEN
            RAISE WARNING 'Không tự giải ngân được hợp đồng %: %',v_id,SQLERRM;
        END;
    END LOOP;
END $$;

-- S05. Đã chọn người mà chưa ký quỹ thì hai bên còn đổi ý được: người làm rút đơn, hoặc người thuê bỏ chọn.
CREATE OR REPLACE FUNCTION tb.record_job_event() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
BEGIN
    IF TG_OP='UPDATE' AND (NEW.status IN ('SUBMITTED',OLD.status) OR OLD.status NOT IN ('SUBMITTED','ACCEPTED')
        OR OLD.status='ACCEPTED' AND EXISTS (SELECT FROM contract WHERE job_id=NEW.job_id))
    THEN RAISE EXCEPTION SQLSTATE 'P1207' USING MESSAGE='INVALID_TRANSITION'; END IF;
    INSERT INTO job_application_event(submission_id,status) VALUES(NEW.id,NEW.status);
    IF TG_OP='UPDATE' AND OLD.status='ACCEPTED' THEN -- báo cho bên kia
        INSERT INTO notification(member_id,body)
            SELECT CASE NEW.status WHEN 'WITHDRAWN' THEN employer_id ELSE NEW.worker_id END,
                CASE NEW.status WHEN 'WITHDRAWN' THEN 'Người bạn chọn đã rút khỏi việc "' ELSE 'Người thuê đã bỏ chọn bạn ở việc "' END||title||'".'
            FROM job WHERE id=NEW.job_id;
    END IF;
    UPDATE search_doc d SET published=(j.open AND j.deadline>clock_timestamp()
        AND NOT EXISTS (SELECT FROM job_submission WHERE job_id=j.id AND status='ACCEPTED')
        AND (SELECT count(*) FROM job_submission WHERE job_id=j.id AND status='SUBMITTED')<j.max_applicants)
        FROM job j WHERE j.id=NEW.job_id AND d.job_id=j.id;
    RETURN NEW;
END $$;

-- Hủy tài khoản thì mọi thứ chưa ký quỹ của mình đều dừng: tin đóng, đơn khép lại,
-- chia sẻ chứng chỉ tắt (S02), lịch hẹn sắp tới hủy (S04).
CREATE OR REPLACE FUNCTION tb.close_account(p_member uuid) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE b booking%ROWTYPE;
BEGIN
    UPDATE account SET active=false,closed_at=clock_timestamp() WHERE id=p_member AND active;
    IF NOT FOUND THEN RAISE EXCEPTION 'FORBIDDEN'; END IF;
    IF (SELECT balance FROM wallet WHERE member_id=p_member)<0 THEN RAISE EXCEPTION 'DEBT_OPEN'; END IF;
    IF EXISTS (SELECT FROM contract c JOIN escrow e ON e.contract_id=c.id
               WHERE p_member IN (c.employer_id,c.worker_id) AND e.closed_at IS NULL)
        THEN RAISE EXCEPTION 'ESCROW_OPEN'; END IF;
    UPDATE job SET open=false WHERE employer_id=p_member AND open;
    UPDATE job_submission s SET status=CASE j.employer_id WHEN p_member THEN 'REJECTED' ELSE 'WITHDRAWN' END
        FROM job j WHERE j.id=s.job_id AND p_member IN (j.employer_id,s.worker_id)
          AND (s.status='SUBMITTED' OR s.status='ACCEPTED' AND NOT EXISTS (SELECT FROM contract WHERE job_id=j.id));

    -- Mở lại tài khoản thì chia sẻ cũ không tự chạy lại, chủ phải bật lại. Cùng khóa với V14 nên không sót lần bật vừa xong.
    PERFORM pg_advisory_xact_lock(hashtextextended(p_member::text,1411));
    INSERT INTO profile_consent(document_id,owner_id,version_id,proof_id,proof_seq,change_no,enabled)
        SELECT document_id,owner_id,version_id,proof_id,proof_seq,change_no+1,false
        FROM (SELECT DISTINCT ON (document_id) * FROM profile_consent WHERE owner_id=p_member
              ORDER BY document_id,change_no DESC) latest WHERE enabled;

    PERFORM scheduling_lock(p_member,p_member); -- cùng khóa với F04, không ai kịp gửi thêm lời mời
    FOR b IN SELECT * FROM booking WHERE p_member IN (requester_id,recipient_id) AND starts_at>clock_timestamp()
        AND status IN ('PENDING','CONFIRMED','RESCHEDULE_PENDING')
    LOOP
        UPDATE booking SET status='CANCELLED',version=b.version+1,updated_at=clock_timestamp(),
            change_author=NULL,change_start=NULL,change_end=NULL WHERE id=b.id;
        INSERT INTO booking_event VALUES(b.id,b.version+1,p_member,'CANCEL','CANCELLED',b.starts_at,b.ends_at,clock_timestamp());
        INSERT INTO notification(member_id,body) VALUES(
            CASE p_member WHEN b.requester_id THEN b.recipient_id ELSE b.requester_id END,
            'Lịch hẹn "'||b.title||'" đã hủy vì đối tác ngừng dùng tài khoản.');
    END LOOP;
END $$;
