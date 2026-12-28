SET LOCAL plpgsql.check_asserts = on;
DO $test$
BEGIN
    ASSERT (SELECT count(*)=1 FROM tb.member_profile WHERE display_name='Tùng V8'
        AND preferred_skill='java' AND preferred_mode='ONLINE' AND show_employer AND bio='');
    ASSERT (SELECT label='Java (V8)' FROM tb.skill WHERE code='java');
    ASSERT NOT has_table_privilege('tb_app_test','tb.wallet','UPDATE');
    ASSERT NOT has_column_privilege('tb_app_test','tb.account','active','UPDATE');
    ASSERT NOT has_table_privilege('tb_app_test','tb.skill','INSERT');
    ASSERT NOT has_table_privilege('tb_chatbot','tb.account','SELECT');
    ASSERT NOT has_table_privilege('tb_chatbot','tb.password_reset_token','SELECT');
    RAISE NOTICE 'PASS V8 -> V9, permissions';
END $test$;
-- Gây lỗi có kiểm soát ở bước cuối đăng ký để chứng minh rollback cả ví và tài khoản.
CREATE FUNCTION tb.test_reject_profile() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF EXISTS (SELECT FROM tb.account WHERE id=NEW.member_id AND email='rollback@example.test') THEN
        RAISE EXCEPTION 'TEST_PROFILE_REJECTED';
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER test_reject_profile BEFORE INSERT ON tb.member_profile
    FOR EACH ROW EXECUTE FUNCTION tb.test_reject_profile();

-- Kiểm tra tệp và bản ghi cùng hoàn tác nếu bước ghi nhật ký không thành công.
CREATE FUNCTION tb.test_reject_file_audit() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.action = 'UPLOAD' AND EXISTS (
        SELECT FROM tb.credential_document WHERE id = NEW.document_id AND title = 'TEST_AUDIT_ROLLBACK'
    ) THEN
        RAISE EXCEPTION 'TEST_AUDIT_REJECTED';
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER test_reject_file_audit BEFORE INSERT ON tb.credential_access_log
    FOR EACH ROW EXECUTE FUNCTION tb.test_reject_file_audit();

INSERT INTO tb.skill(code,label) SELECT 'test-'||n,'Kỹ năng '||n FROM generate_series(1,31) n;

-- Quà cho EscrowHttpTest thử đổi và đảo đồng thời.
INSERT INTO tb.reward(name,cost,stock) VALUES('Quà thử 1',10,5),('Quà thử 2',20,5);
-- F05 chỉ nhận TimeCoin kiếm được. Hàm này cho p_worker làm xong một việc giá 50 của người thuê mới, nhận 48.
CREATE FUNCTION tb.test_earn(p_worker uuid) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE boss uuid:=gen_random_uuid(); j uuid; c uuid;
BEGIN
    INSERT INTO member VALUES(boss); INSERT INTO member_profile(member_id,display_name) VALUES(boss,'Người thuê thử');
    INSERT INTO account(id,email,password_hash) VALUES(boss,boss||'@earn.test','x');
    PERFORM confirm_email(boss);
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price)
        VALUES(boss,'Việc của F05','Mô tả','java','ONLINE',0,50) RETURNING id INTO j;
    PERFORM apply_for_job(p_worker,j);
    c := hold(gen_random_uuid(),boss,j,p_worker);
    PERFORM progress(gen_random_uuid(),p_worker,c,'START');
    PERFORM submit_file(gen_random_uuid(),p_worker,c,'xong');
    PERFORM finish(gen_random_uuid(),boss,c,'ACCEPT');
END $$;

-- F07: hợp đồng 1 TimeCoin đã giải ngân từ p_days ngày trước, NULL là đã nộp bài và còn chờ duyệt.
-- Dùng cho RatingHttpTest và frontend/ratings-check.cjs.
CREATE FUNCTION tb.test_finished(p_employer uuid,p_worker uuid,p_days integer) RETURNS uuid
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE j uuid; c uuid;
BEGIN
    PERFORM confirm_email(p_employer);
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price)
        VALUES(p_employer,'Việc của F07','Mô tả','java','ONLINE',0,1) RETURNING id INTO j;
    PERFORM apply_for_job(p_worker,j);
    INSERT INTO job_submission(job_id,worker_id,message,status,submitted_at) VALUES(j,p_worker,'Nhận','ACCEPTED',now());
    c := hold(gen_random_uuid(),p_employer,j,p_worker);
    PERFORM progress(gen_random_uuid(),p_worker,c,'START');
    PERFORM submit_file(gen_random_uuid(),p_worker,c,'xong');
    IF p_days IS NULL THEN RETURN c; END IF;
    PERFORM finish(gen_random_uuid(),p_employer,c,'ACCEPT');
    UPDATE escrow SET closed_at=now()-p_days*interval '1 day' WHERE contract_id=c;
    RETURN c;
END $$;
REVOKE ALL ON FUNCTION tb.test_finished(uuid,uuid,integer) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION tb.test_finished(uuid,uuid,integer) TO tb_app_test;

-- V36 chỉ cho bắt đầu từ giờ đã chốt. Hàm này dời lịch về hiện tại để EscrowHttpTest không phải chờ.
CREATE FUNCTION tb.test_arrive(p_contract uuid) RETURNS void
LANGUAGE sql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
    UPDATE job_schedule SET starts_at=now()-interval '1 second',ends_at=now()+interval '1 hour'
    WHERE job_id=(SELECT job_id FROM contract WHERE id=p_contract)
$$;
-- Nhiều đơn đã được chọn, cứ 50 đơn trùng một thời điểm nộp, để thử phân trang.
CREATE FUNCTION tb.test_many_rooms(p_employer uuid,p_worker uuid,p_count integer) RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE j uuid;
BEGIN
    FOR i IN 1..p_count LOOP
        INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price)
            VALUES(p_employer,'Việc '||i,'Mô tả','java','ONLINE',0,1) RETURNING id INTO j;
        PERFORM apply_for_job(p_worker,j);
        INSERT INTO job_submission(job_id,worker_id,message,status,submitted_at)
            VALUES(j,p_worker,'Nhận','ACCEPTED',now()+(i/50)*interval '1 second');
    END LOOP;
END $$;
-- V37 chỉ cho bắt đầu trong khung giờ. Hàm này cho khung giờ vừa kết thúc.
CREATE FUNCTION tb.test_slot_over(p_contract uuid) RETURNS void
LANGUAGE sql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
    UPDATE job_schedule SET starts_at=now()-interval '3 hours',ends_at=now()-interval '1 hour'
    WHERE job_id=(SELECT job_id FROM contract WHERE id=p_contract)
$$;
-- Hợp đồng 50 TimeCoin đã nộp bài, để DisputeHttpTest thử tố cáo và tranh chấp.
CREATE FUNCTION tb.test_submitted(p_employer uuid,p_worker uuid) RETURNS uuid
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog,tb,pg_temp AS $$
DECLARE j uuid; c uuid;
BEGIN
    PERFORM confirm_email(p_employer);
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price)
        VALUES(p_employer,'Việc của F08','Mô tả','java','ONLINE',0,50) RETURNING id INTO j;
    PERFORM apply_for_job(p_worker,j);
    INSERT INTO job_submission(job_id,worker_id,message,status,submitted_at) VALUES(j,p_worker,'Nhận','ACCEPTED',now()); -- phòng chat
    c := hold(gen_random_uuid(),p_employer,j,p_worker);
    PERFORM progress(gen_random_uuid(),p_worker,c,'START');
    PERFORM submit_file(gen_random_uuid(),p_worker,c,'xong');
    RETURN c;
END $$;
REVOKE ALL ON FUNCTION tb.test_earn(uuid),tb.test_arrive(uuid),tb.test_many_rooms(uuid,uuid,integer),tb.test_slot_over(uuid),tb.test_submitted(uuid,uuid) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION tb.test_earn(uuid),tb.test_arrive(uuid),tb.test_many_rooms(uuid,uuid,integer),tb.test_slot_over(uuid),tb.test_submitted(uuid,uuid) TO tb_app_test;
