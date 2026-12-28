\set ON_ERROR_STOP 1
-- F07 (V46): đánh giá theo vai, ẩn tới khi cả hai đã gửi hoặc hết 14 ngày, điểm uy tín. Kết thúc bằng ROLLBACK.
BEGIN;
\ir old-limit.sql
SET LOCAL search_path = pg_catalog,tb,pg_temp;
CREATE FUNCTION pg_temp.person() RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE m uuid:=gen_random_uuid(); BEGIN
    INSERT INTO member VALUES(m); INSERT INTO member_profile(member_id,display_name) VALUES(m,'Người thử');
    INSERT INTO account(id,email,password_hash) VALUES(m,m||'@f07.test','x'); PERFORM confirm_email(m);
    RETURN m; END $$;
-- Hợp đồng 1 TimeCoin: p_boss thuê p_worker. p_end là cách kết thúc, NULL thì còn đang chờ duyệt.
CREATE FUNCTION pg_temp.deal(p_boss uuid,p_worker uuid,p_end text DEFAULT 'ACCEPT') RETURNS uuid LANGUAGE plpgsql AS $$
DECLARE j uuid; c uuid; BEGIN
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price)
        VALUES(p_boss,'Việc F07','M','java','ONLINE',0,1) RETURNING id INTO j;
    PERFORM apply_for_job(p_worker,j);
    c := hold(gen_random_uuid(),p_boss,j,p_worker);
    IF p_end IN ('REFUND','CANCEL') THEN PERFORM finish(gen_random_uuid(),p_worker,c,p_end); RETURN c; END IF;
    PERFORM progress(gen_random_uuid(),p_worker,c,'START');
    PERFORM submit_file(gen_random_uuid(),p_worker,c,'xong');
    IF p_end='ACCEPT' THEN PERFORM finish(gen_random_uuid(),p_boss,c,'ACCEPT'); END IF;
    RETURN c; END $$;
-- Mã lỗi khi gửi đánh giá, NULL nếu gửi được.
CREATE FUNCTION pg_temp.rate(p_contract uuid,p_rater uuid,p_stars integer) RETURNS text LANGUAGE plpgsql AS $$
BEGIN PERFORM tb.rate(p_contract,p_rater,p_stars,'Đúng giờ','Nhận xét để thử'); RETURN NULL;
EXCEPTION WHEN raise_exception THEN RETURN SQLERRM; WHEN check_violation THEN RETURN 'CHECK'; END $$;
-- Điểm uy tín dạng "số người x số sao".
CREATE FUNCTION pg_temp.score(p_member uuid,p_role text) RETURNS text LANGUAGE sql AS
    'SELECT ratings||''x''||stars FROM tb.reputation WHERE member_id=p_member AND role=p_role';
-- Coi như hợp đồng đã kết thúc từ p_ago trước.
CREATE FUNCTION pg_temp.ended(p_contract uuid,p_ago interval) RETURNS void LANGUAGE sql AS
    'UPDATE tb.escrow SET closed_at=now()-p_ago WHERE contract_id=p_contract';
DO $$
DECLARE a uuid:=pg_temp.person(); b uuid:=pg_temp.person(); x uuid:=pg_temp.person(); ad uuid:=pg_temp.person();
        c uuid; d uuid; j uuid;
BEGIN
    -- 1. Chỉ hai bên, chỉ khi hợp đồng đã xong.
    c := pg_temp.deal(a,b);
    ASSERT pg_temp.rate(c,x,5)='RATING_NOT_ALLOWED','người ngoài';
    ASSERT pg_temp.rate(gen_random_uuid(),a,5)='RATING_NOT_ALLOWED','không có hợp đồng';
    ASSERT pg_temp.rate(pg_temp.deal(a,b,NULL),a,5)='RATING_NOT_ALLOWED','còn chờ duyệt';
    ASSERT pg_temp.rate(pg_temp.deal(a,b,'CANCEL'),a,1)='RATING_NOT_ALLOWED','đã hủy';
    ASSERT pg_temp.rate(pg_temp.deal(a,b,'REFUND'),a,1)='RATING_NOT_ALLOWED','đã trả lại';
    ASSERT pg_temp.rate(c,a,0)='CHECK' AND pg_temp.rate(c,a,6)='CHECK','từ 1 đến 5 sao';

    -- 2. Một bên gửi: chưa ai thấy, điểm chưa đổi, đối tác chỉ biết là đã có đánh giá.
    ASSERT pg_temp.rate(c,a,5) IS NULL AND pg_temp.rate(c,a,1)='ALREADY_RATED','mỗi bên một lần';
    ASSERT (SELECT stars=5 AND role='WORKER' AND NOT visible FROM rating_board WHERE contract_id=c AND rater_id=a),'còn ẩn';
    ASSERT (SELECT stars IS NULL AND role='EMPLOYER' AND answered FROM rating_board WHERE contract_id=c AND rater_id=b),'dòng của đối tác';
    ASSERT pg_temp.score(b,'WORKER') IS NULL,'chưa tính vào điểm';
    ASSERT (SELECT count(*)=1 FROM notification WHERE member_id=b AND body LIKE 'Đối tác đã đánh giá bạn ở việc "Việc F07"%'),'báo một lần';
    ASSERT NOT EXISTS (SELECT FROM notification WHERE member_id=b AND body LIKE '%5 sao%'),'không lộ số sao';

    -- 3. Bên kia gửi: cả hai cùng hiện, mỗi người có điểm ở đúng vai của mình.
    ASSERT pg_temp.rate(c,b,2) IS NULL,'chiều ngược lại';
    ASSERT (SELECT bool_and(visible) FROM rating_board WHERE contract_id=c),'cùng hiện';
    ASSERT pg_temp.score(b,'WORKER')='1x5' AND pg_temp.score(b,'EMPLOYER') IS NULL,'điểm của người làm';
    ASSERT pg_temp.score(a,'EMPLOYER')='1x2' AND pg_temp.score(a,'WORKER') IS NULL,'điểm của người thuê';

    -- 4. Hạn 14 ngày. Hết hạn thì không ai gửi thêm được, và đánh giá của một bên tự hiện.
    d := pg_temp.deal(x,b);
    PERFORM pg_temp.ended(d,interval '14 days'-interval '1 minute');
    ASSERT pg_temp.rate(d,x,3) IS NULL,'phút cuối';
    ASSERT pg_temp.score(b,'WORKER')='1x5','chưa hết hạn thì còn ẩn';
    PERFORM pg_temp.ended(d,interval '14 days');
    ASSERT pg_temp.rate(d,b,1)='RATING_CLOSED','hết hạn, không trả đũa được';
    ASSERT pg_temp.score(b,'WORKER')='2x4','trung bình của hai người';

    -- 5. Một người chấm nhiều lần chỉ có một phiếu, là phiếu mới nhất. Thuê qua thuê lại không đẩy được điểm.
    FOR i IN 1..4 LOOP
        d := pg_temp.deal(a,b);
        PERFORM pg_temp.rate(d,a,CASE i WHEN 4 THEN 1 ELSE 5 END), pg_temp.rate(d,b,5);
    END LOOP;
    ASSERT pg_temp.score(b,'WORKER')='2x2','a: 1 sao, x: 3 sao';
    d := pg_temp.deal(b,a); -- đổi vai: b thuê a
    PERFORM pg_temp.rate(d,a,4), pg_temp.rate(d,b,3);
    ASSERT pg_temp.score(b,'EMPLOYER')='1x4' AND pg_temp.score(b,'WORKER')='2x2','hai vai tính riêng';
    ASSERT pg_temp.score(a,'WORKER')='1x3' AND pg_temp.score(a,'EMPLOYER')='1x5','hai vai tính riêng';

    -- 6. F02 đọc đúng vai và không nhân đôi dòng với người có điểm ở cả hai vai.
    INSERT INTO job(employer_id,title,description,skill_code,work_mode,required_level,price,deadline,max_applicants)
        VALUES(b,'Tin F07','M','java','ONLINE',0,1,now()+interval '1 day',5) RETURNING id INTO j;
    ASSERT (SELECT count(*)=1 AND min(employer_ratings||'x'||employer_stars)='1x4' AND min(worker_ratings||'x'||worker_stars)='1x3'
            FROM match_pair WHERE job_id=j AND worker_id=a),'uy tín trong gợi ý';

    -- 7. Phân xử xong cũng được đánh giá.
    d := pg_temp.deal(a,b,NULL);
    UPDATE account SET role='ADMIN' WHERE id=ad;
    PERFORM open_dispute(gen_random_uuid(),a,d,'Bài làm sai yêu cầu.');
    ASSERT pg_temp.rate(d,a,1)='RATING_NOT_ALLOWED','đang tranh chấp';
    PERFORM admin_resolve(gen_random_uuid(),ad,d,0,'Bài làm sai yêu cầu.');
    ASSERT pg_temp.rate(d,a,2) IS NULL AND pg_temp.rate(d,b,2) IS NULL,'đã phân xử';

    -- 8. Ẩn nhận xét thì chữ biến mất, số sao vẫn tính.
    UPDATE rating SET hidden_by=ad WHERE contract_id=d AND rater_id=a;
    ASSERT (SELECT hidden AND comment IS NULL AND stars=2 FROM rating_board WHERE contract_id=d AND rater_id=a),'ẩn chữ';
    ASSERT pg_temp.score(b,'WORKER')='2x2.5','vẫn tính sao';

    -- 9. Quyền của ứng dụng: chỉ gửi qua hàm, không sửa hay xóa được.
    ASSERT NOT has_table_privilege('tb_backend','tb.rating','INSERT') AND NOT has_table_privilege('tb_backend','tb.rating','DELETE'),'không tự thêm, xóa';
    ASSERT NOT has_column_privilege('tb_backend','tb.rating','stars','UPDATE') AND NOT has_column_privilege('tb_backend','tb.rating','comment','UPDATE'),'không sửa';
    RAISE NOTICE 'PASS F07';
END $$;
ROLLBACK;
