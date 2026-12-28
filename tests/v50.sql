\set ON_ERROR_STOP 1
-- V50: ảnh hồ sơ, CV, công việc trong hồ sơ, chứng chỉ công khai, cấp do quản trị viên chọn, kỹ năng mới. Kết thúc bằng ROLLBACK.
BEGIN;
SET LOCAL search_path = pg_catalog,tb,pg_temp;
CREATE FUNCTION pg_temp.person(p_name text) RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE m uuid:=gen_random_uuid(); BEGIN
    INSERT INTO member VALUES(m); INSERT INTO member_profile(member_id,display_name) VALUES(m,p_name);
    INSERT INTO account(id,email,password_hash) VALUES(m,m||'@v50.test','x');
    PERFORM confirm_email(m); RETURN m; END $$;
CREATE FUNCTION pg_temp.post(p_boss uuid,p_title text) RETURNS uuid LANGUAGE sql AS
    'INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price,max_applicants,deadline)
        VALUES(p_boss,p_title,''M'',''cooking'',''ONLINE'',0,20,1,now()+interval ''1 day'') RETURNING id';
CREATE FUNCTION pg_temp.titles(p_member uuid,p_done boolean) RETURNS text LANGUAGE sql AS
    'SELECT string_agg(title||'' ''||state,'','' ORDER BY title) FROM member_work WHERE member_id=p_member AND done=p_done';
DO $$
DECLARE boss uuid:=pg_temp.person('Người thuê'); worker uuid:=pg_temp.person('Người làm'); j uuid; k uuid; room uuid; other uuid; d uuid;
BEGIN
    -- 1. Mỗi người một tệp mỗi loại, đúng loại, không rỗng, tối đa 4 MB.
    INSERT INTO member_media(member_id,kind,bytes) VALUES(worker,'cv','a');
    BEGIN INSERT INTO member_media(member_id,kind,bytes) VALUES(worker,'cv','b'); RAISE 'SHOULD_FAIL'; EXCEPTION WHEN unique_violation THEN NULL; END;
    BEGIN INSERT INTO member_media(member_id,kind,bytes) VALUES(worker,'video','b'); RAISE 'SHOULD_FAIL'; EXCEPTION WHEN check_violation THEN NULL; END;
    BEGIN INSERT INTO member_media(member_id,kind,bytes) VALUES(worker,'cover',''); RAISE 'SHOULD_FAIL'; EXCEPTION WHEN check_violation THEN NULL; END;
    BEGIN INSERT INTO member_media(member_id,kind,bytes) VALUES(worker,'cover',decode(repeat('00',4194305),'hex')); RAISE 'SHOULD_FAIL';
    EXCEPTION WHEN check_violation THEN NULL; END;

    -- 2. Đăng tin thì có trong "đã đăng tuyển". Người làm chỉ có "đã làm" khi đã được trả coin.
    j := pg_temp.post(boss,'Nấu tiệc'); PERFORM pg_temp.post(boss,'Rửa bát');
    ASSERT pg_temp.titles(boss,false)='Nấu tiệc OPEN,Rửa bát OPEN';
    PERFORM reserve_job_application(worker,j,0,'Nhận'); PERFORM apply_for_job(worker,j);
    ASSERT pg_temp.titles(boss,false)='Nấu tiệc FULL,Rửa bát OPEN','đủ đơn chờ xét';
    UPDATE job_submission SET status='ACCEPTED' WHERE job_id=j RETURNING id INTO room;
    k := hold(gen_random_uuid(),boss,j,worker); PERFORM progress(gen_random_uuid(),worker,k,'START'); PERFORM submit_file(gen_random_uuid(),worker,k,'xong');
    ASSERT pg_temp.titles(worker,true) IS NULL,'chưa trả coin thì chưa tính là đã làm';
    PERFORM finish(gen_random_uuid(),boss,k,'ACCEPT');
    ASSERT pg_temp.titles(worker,true)='Nấu tiệc FILLED' AND pg_temp.titles(boss,true) IS NULL,'chỉ người làm có việc đã làm';

    -- 3. CV chỉ mở trong phòng đã gửi hồ sơ, đóng lại khi gỡ CV hoặc tài khoản ngừng dùng.
    ASSERT NOT EXISTS (SELECT FROM sent_cv WHERE sender_id=worker),'chưa gửi thì đối tác không tải được';
    INSERT INTO negotiation_message(room_id,sender_id,body,with_profile) VALUES(room,worker,'Chào',false),(room,worker,'Hồ sơ của mình',true),(room,worker,'Gửi lại',true);
    ASSERT (SELECT count(*)=1 AND min(room_id::text)=room::text FROM sent_cv WHERE sender_id=worker),'gửi hai lần vẫn một dòng';
    UPDATE account SET active=false WHERE id=worker;
    ASSERT NOT EXISTS (SELECT FROM sent_cv WHERE sender_id=worker),'tài khoản ngừng dùng';
    UPDATE account SET active=true WHERE id=worker;

    -- 4. Tóm tắt gửi trong chat: kỹ năng, việc đã làm, có CV hay không. Người chưa khai gì vẫn có một dòng.
    INSERT INTO member_skill(member_id,skill_code,self_declared_level) VALUES(worker,'cooking',4),(worker,'baking',2);
    ASSERT (SELECT skills=ARRAY['Nấu ăn 4/5','Làm bánh 2/5'] AND done=1 AND cv AND rating IS NULL FROM member_resume WHERE member_id=worker),
        (SELECT row_to_json(m)::text FROM member_resume m WHERE member_id=worker);
    ASSERT (SELECT skills='{}' AND done=0 AND NOT cv FROM member_resume WHERE member_id=boss);

    -- 5. Chứng chỉ mặc định riêng tư, không cần cấp đề nghị. Ngừng dùng tài khoản thì về riêng tư.
    INSERT INTO credential_document(id,owner_id,title,skill_code) VALUES(gen_random_uuid(),worker,'Bằng nấu ăn','cooking') RETURNING id INTO d;
    INSERT INTO credential_document(id,owner_id,title,skill_code,is_public) VALUES(gen_random_uuid(),boss,'Của người khác','cooking',true) RETURNING id INTO other;
    ASSERT (SELECT NOT is_public AND requested_level IS NULL FROM credential_document WHERE id=d);
    UPDATE credential_document SET is_public=true WHERE id=d;
    PERFORM stop_account(worker);
    ASSERT (SELECT NOT is_public FROM credential_document WHERE id=d) AND (SELECT is_public FROM credential_document WHERE id=other),'chỉ của người ngừng dùng';

    -- 6. Ít nhất 68 kỹ năng, mã nào cũng có nhóm và từ gần nghĩa.
    ASSERT (SELECT count(*)>=68 AND bool_and(category<>'' AND terms<>'') FROM skill WHERE code NOT LIKE 'test-%');
    RAISE NOTICE 'PASS V50';
END $$;
SET LOCAL ROLE tb_backend;
DO $$ BEGIN
    ASSERT NOT has_column_privilege('tb.member_media','member_id','UPDATE') AND NOT has_column_privilege('tb.credential_document','owner_id','UPDATE');
    ASSERT NOT has_table_privilege('tb.sent_cv','INSERT') AND NOT has_table_privilege('tb.member_work','UPDATE');
END $$;
ROLLBACK;
