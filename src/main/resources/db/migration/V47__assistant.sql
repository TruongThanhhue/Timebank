INSERT INTO tb.schema_version VALUES (47);

-- F10. Trợ lý chỉ trả lời bằng dữ liệu trong database. Ba phần ứng với ba bài toán.

-- 1. DỮ LIỆU TRẢ LỜI. Sáu mục hướng dẫn của V3 đã cũ (ví dụ "ví mới được thấu chi 100"), thay bằng luật hiện hành.
--    tags là các cách nói khác, không dấu, ngăn bằng dấu phẩy. Thêm hoặc sửa hướng dẫn chỉ cần sửa bảng này, không phải sửa mã.
DELETE FROM tb.search_doc WHERE kind='FAQ' AND title IN ('Ví ký quỹ hoạt động thế nào?','Hạn mức thấu chi và số dư âm',
    'Xác minh kỹ năng để nhận việc chuyên môn cao','Khi nào giải ngân?','Phạt hủy kèo và hoàn tiền','Tranh chấp hợp đồng');
INSERT INTO tb.search_doc(kind,published,title,body,tags) VALUES
('FAQ',true,'TimeCoin là gì, có nạp hay rút được không?',
 'TimeCoin là điểm đổi thời gian trong TimeBank. Bạn có TimeCoin khi làm xong việc cho người khác và được tặng 50 coin khi xác minh email. TimeCoin chỉ dùng trong TimeBank: không nạp, không rút, không đổi ra tiền, không chuyển thẳng cho người khác.',
 'nap coin, rut coin, rut duoc, rut timecoin, nap tien, rut tien, doi ra tien, tien mat, tien that, tien ao, ngan hang, quy doi, mua coin, ban coin, the cao, momo, kiem coin, chuyen coin, chuyen khoan, gui coin, cho ban coin'),
('FAQ',true,'Nhận 50 coin chào mừng thế nào?',
 'Vào Hồ sơ, bấm Gửi email xác minh rồi mở liên kết trong thư trong vòng 30 phút. Mỗi hộp thư được tặng 50 coin một lần.',
 '50 coin, nhan coin mien phi, coin free, tang coin, thuong, xac minh email, xac minh tai khoan, xac thuc mail, thanh vien moi, moi tham gia, dang ky moi, khuyen mai'),
('FAQ',true,'Tìm việc và ứng tuyển thế nào?',
 'Mở Việc làm, tab Tìm việc, chọn tin rồi bấm Ứng tuyển, viết lời nhắn và Gửi đơn. Mỗi ngày gửi tối đa 5 đơn, mỗi tin chỉ nộp một lần. Rút đơn không được trả lại lượt.',
 'ung tuyen, nop don, gui don, don ung tuyen, xin viec, nhan viec, apply, rut don, luot don, may luot, don moi ngay, viec lam them'),
('FAQ',true,'Đăng tin tìm người làm thế nào?',
 'Mở Việc làm, bấm Đăng nhu cầu, nhập tiêu đề, mô tả, kỹ năng, hình thức, số TimeCoin, số suất và hạn nộp rồi đăng. Đăng tối đa 10 tin trong 60 phút. Chỉ sửa được tin khi chưa có ai nộp đơn.',
 'dang tin, dang bai, dang viec, dang cong viec, dang mot cong viec, dang post, post bai, tao tin, tuyen nguoi, tuyen dung, thue nguoi, can nguoi giup, sua tin, dong tin, xoa tin'),
('FAQ',true,'Chọn ứng viên xong thì làm gì tiếp?',
 'Vào Việc làm, tab Tin của tôi, mở danh sách ứng viên và Chấp nhận một người, các đơn còn lại tự bị từ chối. Lúc này chưa trừ coin. Hai bên chốt giá và giờ ở Tin nhắn, sau đó người thuê bấm Ký quỹ.',
 'chon nguoi, duyet don, chap nhan ung vien, nhan ung vien, nhan mot nguoi, tu choi don, xet don, chon xong'),
('FAQ',true,'Thương lượng giá và giờ làm ở đâu?',
 'Mở Tin nhắn, chọn phòng của đơn ứng tuyển rồi gửi đề xuất gồm giờ bắt đầu, số giờ và TimeCoin. Bên kia bấm Chấp nhận là chốt. Đề xuất hết hạn sau 24 giờ. Trước khi ký quỹ hai bên vẫn chốt lại được.',
 'mac ca, tra gia, dam phan, deal, nhan tin, chat, de xuat, chot gia, chot gio, doi gia, thoa thuan, tin nhan, doc tin nhan, xem tin nhan'),
('FAQ',true,'Ví ký quỹ là gì?',
 'Ký quỹ là khóa TimeCoin của người thuê vào ví giữ hộ và giữ lịch của hai bên trước khi làm. Xong việc thì coin chuyển cho người làm, hủy thì hoàn lại theo luật hủy kèo. Sau khi chốt giá và giờ, người thuê vào Kí quỹ & Ví và bấm Ký quỹ.',
 'ky quy, vi ky quy, escrow, giu coin, giu ho, giu truoc, khoa coin, giu tien, dat coc, dam bao, an toan'),
('FAQ',true,'TimeBank thu phí bao nhiêu?',
 'Phí 4% chỉ thu khi giải ngân, làm tròn xuống. Ví dụ việc 50 TimeCoin thì người làm nhận 48, quỹ nhận 2. Đăng tin và ứng tuyển không mất phí.',
 'phi, phi san, phi nen tang, fee, hoa hong, chiet khau, phan tram, mat phi, ton phi, tra phi, cat phi, cat coin'),
('FAQ',true,'Làm xong khi nào nhận được coin?',
 'Người thuê bấm Duyệt & giải ngân thì coin về ví người làm ngay. Sau 48 giờ kể từ lúc nộp, hệ thống chỉ tự giải ngân nếu không có tranh chấp, có bằng chứng hợp lệ và đáp ứng điều kiện lịch đã chốt. Trường hợp thiếu bằng chứng hoặc mất lịch cần duyệt thủ công.',
 'giai ngan, xong viec, hoan thanh viec, coin ve vi, tra coin, tra cong, tien cong, tien luong, nhan tien, 48 gio, 48 h, tu dong tra, bam duyet, cho duyet, chua thay coin, chua tra, khong duyet, im lang'),
('FAQ',true,'Nộp kết quả và nghiệm thu thế nào?',
 'Việc trực tuyến: người làm nộp tệp kết quả, tối đa 1 MB. Việc tại chỗ: người thuê tạo mã Check-in đầu buổi và Check-out cuối buổi, người làm quét QR hoặc nhập mã 6 số trong 10 phút. Chỉ bấm Bắt đầu làm được trong khung giờ đã chốt.',
 'nop bai, nop file, nop gi, nop san pham, nop viec, tep ket qua, gui ket qua, viec tai cho, lam tai cho, ma otp, ma nghiem thu, xac nhan hoan thanh, bat dau lam, qua gio, bang chung'),
('FAQ',true,'Phạt hủy kèo bao nhiêu?',
 'Chưa bắt đầu thì không bị phạt. Người làm hủy khi đang làm bị phạt 10% giá hợp đồng, hủy sau khi đã nộp bị phạt 30%. Đã bắt đầu thì người thuê không tự hủy được, phải duyệt hoặc mở tranh chấp. Tiền phạt trả cho bên bị hủy.',
 'huy keo, huy hop dong, huy viec, huy don, huy ngang, phan tram, bo keo, bo ngang, giua chung, bi phat, phat bao nhieu, xu phat, tien phat, den bu, boi thuong'),
('FAQ',true,'Khi nào coin ký quỹ được hoàn lại?',
 'Chưa bắt đầu làm thì người thuê bấm Hủy kèo hoặc người làm bấm Trả lại toàn bộ, coin về đủ ví người thuê. Người làm hủy giữa chừng thì coin cũng về ví người thuê, kèm tiền phạt.',
 'hoan lai, hoan coin, hoan tien, tra lai coin, lay lai coin, refund, coin co ve khong, huy keo co mat coin'),
('FAQ',true,'Bên kia làm sai thỏa thuận, mở tranh chấp thế nào?',
 'Khi việc đã bắt đầu, vào Kí quỹ & Ví, ở hợp đồng đó bấm Mở tranh chấp và ghi lý do từ 10 ký tự. Coin bị đóng băng cho tới khi quản trị viên xem bằng chứng và chia phần cho mỗi bên. Người làm việc tại chỗ mở được ngay khi tới giờ hẹn.',
 'tranh chap, khieu nai, lua dao, scam, bung hop dong, bung keo, khong lam, lam au, lam sai, sai yeu cau, co van de, dong bang, freeze, doi tac xau, phan xu, kien, bang chung'),
('FAQ',true,'Tố cáo người dùng hoặc tin đăng thế nào?',
 'Bấm Tố cáo tin trong Việc làm, Tố cáo thành viên trong hồ sơ của người đó, hoặc mở Đánh giá, chọn Gửi tố cáo. Ghi rõ diễn biến, đính kèm tối đa 3 ảnh. Mỗi ngày gửi tối đa 5 đơn và rút được khi chưa ai tiếp nhận. Tố cáo không đóng băng coin, muốn giữ coin lại thì mở tranh chấp ở Kí quỹ & Ví.',
 'to cao, don to cao, bao cao xau, bao cao vi pham, report, bao ai, lua dao, scam, quay roi, gia mao, mao danh, sai su that, tin sai, tin ao, vi pham, chan nguoi dung, block, theo doi don to cao, rut to cao'),
('FAQ',true,'Đánh giá đối tác thế nào?',
 'Hợp đồng xong thì mở Đánh giá, tab Đánh giá đối tác, chọn 1 đến 5 sao và viết nhận xét 10 đến 500 ký tự. Mỗi bên gửi một lần trong 14 ngày, không sửa được. Đánh giá chỉ hiện khi cả hai đã gửi hoặc hết 14 ngày.',
 'danh gia, danh gia nguoi thue, danh gia nguoi lam, xem danh gia, danh gia cua toi, cham sao, cho sao, may sao, rating, review, feedback, nhan xet, sua danh gia, xoa danh gia, han danh gia, het han danh gia, 14 ngay'),
('FAQ',true,'Điểm uy tín là gì?',
 'Điểm uy tín là trung bình số sao người khác đánh giá bạn, tính riêng khi làm và khi thuê. Mỗi người chỉ có một phiếu cho mỗi vai, là lần mới nhất. Xem ở phần Đánh giá và uy tín trong hồ sơ thành viên.',
 'uy tin, diem uy tin, reputation, so sao, diem danh gia, tang uy tin, uy tin thap, dang tin cay, tin tuong'),
('FAQ',true,'Hạn mức thấu chi: khi nào được nợ coin?',
 'Làm xong 3 việc cho 3 người thuê khác nhau thì được nợ khi thuê, tối đa bằng số coin đã kiếm và không quá 100. Ví đang âm thì chưa thuê tiếp được, nhưng vẫn nhận việc được và tiền công tự trừ nợ. Phần nợ không dùng để đổi quà.',
 'thau chi, duoc no, no coin, no toi da, no bao nhieu, con no, am vi, vi am, vay coin, muon coin, khong du coin, minh khong du so du, het coin, tin dung, tra no'),
('FAQ',true,'Xác minh kỹ năng bằng chứng chỉ thế nào?',
 'Vào Hồ sơ, Chứng chỉ của tôi, tải lên PDF, PNG hoặc JPG tối đa 5 MB, che thông tin riêng rồi gửi xét duyệt. Quản trị viên duyệt và ký chứng thực từ cấp 1 đến cấp 3. Việc chuyên môn đòi chứng thực đủ cấp, mức tự khai không thay được.',
 'chung chi, chung thu, bang cap, nop chung chi, gui chung chi, tai chung chi, chung thuc, xac thuc ky nang, xac nhan ky nang, upload, tai len, che thong tin, cap do, chuyen mon, duyet chung chi, toeic, pdf'),
('FAQ',true,'Thêm kỹ năng vào hồ sơ ở đâu?',
 'Vào Hồ sơ, chọn kỹ năng trong danh mục và đặt mức từ 1 đến 5, tối đa 30 kỹ năng. Đây là mức tự khai, không thay cho chứng thực.',
 'them skill, add skill, cap nhat skill, cap nhat ky nang, khai ky nang, cap nhat ho so, sua ho so, profile, doi ten, gioi thieu ban than'),
('FAQ',true,'Làm sao để chủ tin mời tôi nhận việc?',
 'Vào Việc làm, tab Hợp với tôi, bật Cho chủ tin thấy tôi trong gợi ý người làm. Khi được mời, tin đó lên đầu tab Hợp với tôi. Mỗi tin mời tối đa 10 người.',
 'duoc moi, loi moi, goi y nguoi lam, chu tin thay, nguoi ta tim minh, tim thay, moi minh, hien thi, owner, bat goi y, tat goi y'),
('FAQ',true,'Đặt lịch và tìm giờ rảnh chung thế nào?',
 'Mở Đặt lịch, thêm giờ rảnh và giờ bận, dán mã thành viên của người kia rồi tìm giờ chung. Gửi lời mời, bên kia bấm Xác nhận là chốt. Buổi hẹn dài từ 15 đến 480 phút.',
 'dat lich, lich hen, hen gio, hen gap, doi lich, doi gio, sap xep thoi gian, xep lich, trung lich, trung gio, gio chung, gio ranh, thoi gian ranh, thoi khoa bieu, calendar, meeting'),
('FAQ',true,'Đổi quà bằng TimeCoin thế nào?',
 'Mở Ưu đãi để xem số TimeCoin kiếm được có thể dùng và hạn mức từng món. Chọn Đổi quà rồi xác nhận. Đưa mã phiếu cho quản trị viên để nhận quà. Mỗi phiếu dùng một lần.',
 'doi coin lay qua, lay qua, doi thuong, nhan qua, ma qua, voucher, uu dai, ve su kien, hoan qua'),
('FAQ',true,'Xem lịch sử giao dịch, tải sao kê ở đâu?',
 'Vào Kí quỹ & Ví, tab Lịch sử giao dịch. Bạn lọc được theo ngày, theo loại và bấm Tải CSV để lưu sao kê.',
 'sao ke, lich su, history, so cai, bien dong so du, so du, giao dich, kiem tra giao dich, xuat file, tai file, export, csv, excel, hoa don, in sao ke'),
('FAQ',true,'Quên mật khẩu hoặc bị khóa đăng nhập thì làm sao?',
 'Ở màn hình đăng nhập chọn Quên mật khẩu, nhập email rồi mở liên kết trong thư. Liên kết dùng một lần trong 30 phút. Nhập sai 5 lần thì phải đợi 15 phút rồi mới đăng nhập được.',
 'mk, pass, password, login, log in, lock, reset, khong dang nhap duoc, dat lai mat khau, doi mat khau, khoa tai khoan, bi khoa, tk'),
('FAQ',true,'Hủy tài khoản thế nào?',
 'Vào Hồ sơ, bấm Hủy tài khoản. Còn nợ coin hoặc còn hợp đồng đang ký quỹ thì chưa hủy được. Muốn quay lại thì dùng Quên mật khẩu, ví và lịch sử vẫn còn.',
 'xoa tai khoan, xoa acc, huy acc, dong tai khoan, nghi choi, tk, khoi phuc tai khoan');

-- 2. GÕ SAI. Bảng alias của V3: token là cách gõ tắt, expansion là từ đầy đủ, để trống là từ đệm (bỏ khi tìm kiếm).
--    Từ có hai nghĩa như "tk" (tài khoản, thiết kế), "mk" thì không đưa vào đây mà để trong tags.
INSERT INTO tb.alias VALUES
('kg','khong'),('khg','khong'),('hem','khong'),('hk','khong'),('kbiet','khong biet'),('kdc','khong duoc'),
('dcj','duoc gi'),('j','gi'),('ji','gi'),('gj','gi'),('zi','gi'),('lmj','lam gi'),('z','vay'),('zay','vay'),
('r','roi'),('oy','roi'),('rui','roi'),('bit','biet'),('bik','biet'),('bjt','biet'),('nhiu','nhieu'),('bn','bao nhieu'),('bnhiu','bao nhieu'),
('max','toi da'),('min','toi thieu'),('vs','voi'),('zoi','voi'),('hc','hoc'),('lmsao','lam sao'),('lsao','lam sao'),('ng','nguoi'),('mng','moi nguoi'),('vc','viec'),
('mun','muon'),('onl','online'),('ol','online'),('off','offline'),('offl','offline'),('skill','ky nang'),
('hd','hop dong'),('hdong','hop dong'),('gd','giao dich'),('acc','tai khoan'),('nt','nhan tin'),('ib','nhan tin'),('inbox','nhan tin'),
('cc','chung chi'),('sv','sinh vien'),('hdan','huong dan'),('ktra','kiem tra'),('xm','xac minh'),('job','viec'),('vid','video'),
('av','tieng anh'),('gt','giai tich'),('dstt','dai so tuyen tinh'),('xstk','xac suat thong ke'),
('lthdt','lap trinh huong doi tuong'),('pts','photoshop'),('ppt','powerpoint'),('data','du lieu'),('crawl','cao'),
('ki','ky'),('qui','quy'),('li','ly'),('vj','vay'),('lma','nhung ma'),('trc','truoc'),('bh','bao gio'),('ns','noi'),('bt','binh thuong')
ON CONFLICT (token) DO NOTHING;
UPDATE tb.alias SET expansion='nhu the nao' WHERE token='ntn';
-- Tiếng nước ngoài viết đúng thì giữ nguyên, không "sửa" android thành "anh roi". Từ trong tiêu đề tin đang mở được học tự động ở view open_title.
INSERT INTO tb.alias SELECT w,w FROM regexp_split_to_table('access agile android angular arduino autocad aws azure blender blockchain chatgpt cloud content '
    ||'crypto devops discord docker facebook flutter fomo game git github golang gym instagram iphone java jira kotlin laravel latex linux logistics macos '
    ||'marketing matlab messenger node notion php piano podcast pr prompt revit robot ruby sale sales scrum seo server shopee sketchup spss stata swift '
    ||'telegram tennis tensorflow testing tester typescript unity violin voice vue windows word yoga zalo',' ') w ON CONFLICT (token) DO NOTHING;
-- Từ đệm: từ nối, từ hỏi, từ xưng hô. Đứng một mình thì không cho biết câu hỏi nói về chuyện gì.
-- Để bảng riêng vì F02 cũng dùng tb.alias, thêm từ đệm vào đó làm tìm kiếm của F02 kém đi.
CREATE TABLE tb.filler (word text PRIMARY KEY);
INSERT INTO tb.filler SELECT DISTINCT w FROM regexp_split_to_table('a ad admin ah ai ak alo app ay b ban bao bi biet bot cac cach cai can chao chi cho chu chua co con cua cung '
    ||'da dang dau de di do duoc duoi e em gi giup goi ha hay hello hen hey hi hoac hoi hom khi khong kia la lai lam lau len luc luon ma may mih mik minh mot muon nao nay nen neu nha nhe nhi nhieu nhu nhung '
    ||'o oi ok phai qa ra rat roi s sao sau se shop thank thanks the thi thui timebank tks tim to toi tren trong truoc tui v va vao vay vi voi wa xem xin xuong y',' ') w;
CREATE VIEW tb.dictionary AS SELECT token,expansion FROM tb.alias WHERE token NOT IN (SELECT word FROM tb.filler)
    UNION ALL SELECT word,'' FROM tb.filler;
-- Ứng dụng chỉ thấy phần hướng dẫn đã duyệt, không đọc thẳng chỉ mục tìm kiếm.
CREATE VIEW tb.help_doc AS SELECT id,title,body,tags FROM tb.search_doc WHERE kind='FAQ' AND published;

CREATE VIEW tb.open_title AS SELECT title FROM tb.search_doc WHERE kind='JOB' AND published;

-- 3. GỢI Ý THEO MÔ TẢ. Từ gần nghĩa của mỗi kỹ năng: "làm poster" phải ra việc Thiết kế đồ họa dù tin không có chữ poster.
ALTER TABLE tb.skill ADD COLUMN terms text NOT NULL DEFAULT '';
UPDATE tb.skill s SET terms=tb.fold_vi(s.label)||', '||t.terms FROM (VALUES
('java','lap trinh, code, huong doi tuong, oop, ke thua, da hinh, swing, spring boot, jdbc, maven, netbeans, backend'),
('python','lap trinh, code, pandas, numpy, du lieu, csv, cao web, script, tu dong hoa, django, flask'),
('web-design','web, website, trang web, html, css, javascript, js, react, frontend, giao dien, landing page, wordpress'),
('design','do hoa, photoshop, illustrator, figma, canva, vector, logo, banner, poster, to roi, thiep, bia sach, slide, powerpoint, thuyet trinh, ve minh hoa, nhan vat'),
('english','anh van, dich thuat, phien dich, dich bai, luyen noi, luyen nghe, giao tiep, phat am, ngu phap, tu vung, speaking, toeic'),
('ielts','tieng anh, luyen thi, writing, speaking, reading, listening, du hoc, band'),
('math','day toan, hoc toan, mon toan, giai tich, dao ham, tich phan, gioi han, dai so tuyen tinh, ma tran, xac suat thong ke, roi rac'),
('excel','bang tinh, vlookup, pivottable, pivot, ham excel, cong thuc, bieu do, bao cao, so lieu, google sheets'),
('cv','sua cv, lam cv, ho so xin viec, cover letter, linkedin, phong van, thuc tap'),
('video','quay phim, quay video, dung phim, dung video, edit, cat ghep, clip, tiktok, reels, youtube, premiere, capcut, phu de'),
('photography','chup hinh, chup anh, may anh, ky yeu, su kien, san pham, chan dung, lightroom'),
('guitar','dan guitar, ghi ta, hop am, dem hat, am nhac, ukulele, nhac cu')) t(code,terms) WHERE s.code=t.code;

-- Hybrid search: tìm bằng hai cách, mỗi cách trả một bảng xếp hạng. Java gộp lại bằng RRF (assistant/domain/Rrf).
--   TEXT     trùng từ. Từ càng hiếm càng nhiều điểm. Trùng ở tiêu đề, từ khóa, từ gần nghĩa được đủ điểm, trong mô tả được một nửa.
--   MEANING  gần nghĩa theo vector, chỉ có khi đã cấu hình máy chủ embedding.
-- Chỉ giữ mục trùng từ nửa câu hỏi trở lên hoặc đủ 3 điểm, và không kém quá nửa mục đứng đầu.
-- Không mục nào đạt thì trợ lý nói "chưa có dữ liệu" thay vì đưa bừa.
CREATE FUNCTION tb.rankings(p_kind text,p_jobs uuid[],p_question text,p_units text[],p_weights float8[],p_model text,p_vector real[])
RETURNS TABLE(branch text,ref uuid,score float8)
LANGUAGE sql STABLE SECURITY DEFINER SET search_path = pg_catalog,tb,tb_ext,pg_temp AS $$
    WITH doc AS MATERIALIZED (
        SELECT coalesce(d.job_id,d.id) AS ref,d.tokens,ts_filter(d.tokens,'{a}')||to_tsvector('simple',coalesce(k.terms,'')) AS keys,
               d.title,d.model,d.embedding,j.posted_at
        FROM search_doc d LEFT JOIN job j ON j.id=d.job_id LEFT JOIN skill k ON k.code=j.skill_code
        WHERE p_kind IN ('FAQ','JOB') AND d.published AND d.kind=p_kind AND (d.job_id IS NULL OR d.job_id=ANY(p_jobs))
    ), unit AS MATERIALIZED (
        SELECT u,w,q,(SELECT count(*) FROM doc WHERE tokens @@ q OR keys @@ q) AS docs
        FROM unnest(p_units,p_weights) x(u,w),LATERAL phraseto_tsquery('simple',u) q
    ), word AS MATERIALIZED (       -- độ nặng × độ hiếm. Tìm việc thì bỏ từ chỉ có trong hướng dẫn ("tìm", "việc")
        SELECT q,docs,w*ln(1+(SELECT count(*) FROM doc)/(1.0+docs)) AS weight
        FROM unit WHERE docs>0 OR u NOT LIKE '% %'
            AND (p_kind='FAQ' OR NOT EXISTS (SELECT FROM search_doc WHERE kind='FAQ' AND published AND tokens @@ q))
    ), hit AS (
        SELECT d.ref,sum(w.weight*CASE WHEN ts_filter(d.tokens,'{a}') @@ w.q THEN 1 WHEN d.keys @@ w.q THEN 0.9 WHEN d.tokens @@ w.q THEN 0.5 ELSE 0 END) AS score,
               (SELECT sum(weight) FROM word) AS most,d.title
        FROM doc d JOIN word w ON w.docs>0 GROUP BY d.ref,d.title
    )
    SELECT branch,ref,score FROM (
        SELECT 'TEXT',ref,score,similarity(p_question,fold_vi(title)) FROM hit WHERE (score>=3 OR score>=most*0.5) AND score>=(SELECT max(score)*0.5 FROM hit)
        UNION ALL SELECT 'MEANING',ref,cosine(embedding,p_vector),0 FROM doc
                  WHERE model=p_model AND cosine(embedding,p_vector)>=0.55
        UNION ALL SELECT 'ALL',ref,extract(epoch FROM posted_at),0 FROM doc          -- chỉ nêu cấu hình: tin mới trước
                  WHERE p_kind='JOB' AND NOT EXISTS (SELECT FROM word)
    ) r(branch,ref,score,title) ORDER BY branch,score DESC,title DESC,ref   -- bằng điểm thì tiêu đề giống câu hỏi hơn đứng trước
$$;
REVOKE ALL ON FUNCTION tb.rankings(text,uuid[],text,text[],float8[],text,real[]) FROM PUBLIC;

-- Giờ địa phương, chứa trọn ca. Không dùng giờ rảnh của bên thuê để đoán giờ làm.
CREATE FUNCTION tb.assistant_window(f jsonb) RETURNS tstzmultirange
LANGUAGE sql STABLE SET search_path=pg_catalog,tb,pg_temp SET timezone='Asia/Ho_Chi_Minh' AS $$
    SELECT CASE WHEN f->>'day' IS NULL AND f->>'start' IS NULL THEN '{(,)}'::tstzmultirange
    ELSE range_agg(tstzrange(d+make_interval(mins=>coalesce((f->>'start')::int,0)),
                            d+make_interval(mins=>coalesce((f->>'end')::int,1440)))) END
    FROM (SELECT (coalesce((f->>'day')::date,current_date)+i)::timestamptz AS d
          FROM generate_series(0,CASE WHEN f->>'day' IS NULL THEN 29 ELSE 0 END) i) days
$$;

CREATE FUNCTION tb.assistant_calendar(p uuid) RETURNS boolean
LANGUAGE sql STABLE SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
    SELECT free_time(p)<>'{}'
$$;

-- Tái sử dụng toàn bộ điều kiện F02. Lọc trước khi xếp hạng và phân trang.
CREATE FUNCTION tb.assistant_jobs(p uuid, f jsonb)
RETURNS TABLE(id uuid, title text, price bigint, note text, boss uuid, priority integer)
LANGUAGE sql STABLE SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp SET timezone='Asia/Ho_Chi_Minh' AS $$
    WITH slots AS MATERIALIZED (
        SELECT assistant_window(f) *
            CASE WHEN (f->>'free')::boolean THEN free_time(p) ELSE '{(,)}'::tstzmultirange END AS ok,
            (f->>'free')::boolean OR f->>'start' IS NOT NULL OR f->>'day' IS NOT NULL AS timed)
    SELECT m.job_id, CASE WHEN f->>'kind'='EMPLOYERS' THEN m.employer_name||' · '||m.title ELSE m.title END,
        m.price, concat_ws(' • ',m.skill_name,CASE m.work_mode WHEN 'ONLINE' THEN 'Trực tuyến' ELSE 'Gặp trực tiếp' END,
            m.price||' coin',to_char(s.starts_at,'DD/MM HH24:MI')||'–'||to_char(s.ends_at,'HH24:MI'),
            CASE WHEN (f->>'free')::boolean THEN 'Rảnh trọn ca' END,
            CASE WHEN m.preferred THEN 'Kỹ năng ưu tiên' WHEN m.verified_level>0 THEN 'Đã xác minh cấp '||m.verified_level
                 WHEN m.self_level>0 THEN 'Có trong hồ sơ' END,
            'Hạn nộp '||to_char(m.deadline,'DD/MM/YYYY')),
        CASE WHEN f->>'kind'='EMPLOYERS' THEN m.employer_id ELSE m.job_id END,
        4*m.preferred::int+2*(m.self_level>0 OR m.verified_level>0)::int + m.mode_ok::int
    FROM match_pair m JOIN job j ON j.id=m.job_id CROSS JOIN slots
    LEFT JOIN job_schedule s ON s.job_id=m.job_id AND s.starts_at>statement_timestamp()     -- ca đã qua coi như chưa có ca
    WHERE m.worker_id=p AND (f->>'kind'<>'EMPLOYERS' OR m.employer_name IS NOT NULL)
      AND (f->>'skill' IS NULL OR j.skill_code=f->>'skill')
      AND (f->>'mode' IS NULL OR m.work_mode=f->>'mode')
      AND m.price BETWEEN coalesce((f->>'min')::int,1) AND coalesce((f->>'max')::int,1000000000)
      AND (f->>'level' IS NULL OR j.required_level=(f->>'level')::int OR (f->>'atLeast')::boolean AND j.required_level>(f->>'level')::int)
      AND (NOT slots.timed OR s.job_id IS NOT NULL AND slots.ok @> tstzrange(s.starts_at,s.ends_at))
$$;

-- Phân biệt các dịch vụ tự đăng trên trợ lý và các dịch vụ có từ trước.
ALTER TABLE tb.service_offer ADD COLUMN via_assistant boolean NOT NULL DEFAULT false;

-- Dịch vụ do chủ hồ sơ công bố. Chỉ trả tối đa một giờ chung, không lộ lịch riêng của người dạy.
CREATE FUNCTION tb.assistant_people(p uuid,f jsonb)
RETURNS TABLE(id uuid, title text, price bigint, note text)
LANGUAGE sql STABLE SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp SET timezone='Asia/Ho_Chi_Minh' AS $$
    WITH slots AS MATERIALIZED (
        SELECT assistant_window(f) * free_time(p) AS ok,
            (f->>'free')::boolean OR f->>'start' IS NOT NULL OR f->>'day' IS NOT NULL AS timed)
    SELECT o.member_id, mp.display_name||' · '||o.title, o.price,
        concat_ws(' • ',k.label,CASE o.work_mode WHEN 'ONLINE' THEN 'Trực tuyến' ELSE 'Gặp trực tiếp' END,
            o.price||' coin/60 phút',CASE WHEN v.lvl>0 THEN 'Đã xác minh cấp '||v.lvl ELSE 'Chưa xác minh' END,
            to_char(t.slot,'DD/MM HH24:MI')||'–'||to_char(t.slot+interval '1 hour','HH24:MI'))
    FROM service_offer o JOIN member_profile mp ON mp.member_id=o.member_id
    JOIN account a ON a.id=o.member_id AND a.active JOIN skill k ON k.code=o.skill_code CROSS JOIN slots
    LEFT JOIN LATERAL (SELECT max(level) lvl FROM verified_skill
                       WHERE member_id=o.member_id AND skill_code=o.skill_code) v ON true
    LEFT JOIN LATERAL (SELECT min(lower(r)) slot FROM unnest(slots.ok*free_time(o.member_id)) r
                       WHERE slots.timed AND upper(r)-lower(r)>=interval '1 hour') t ON true
    WHERE o.published AND o.member_id<>p AND (f->>'kind'<>'TEACHERS' OR o.teaching)
      AND (NOT o.via_assistant OR EXISTS (SELECT FROM member_skill ms WHERE ms.member_id=o.member_id AND ms.skill_code=o.skill_code))
      AND (f->>'skill' IS NULL OR o.skill_code=f->>'skill')
      AND (f->>'mode' IS NULL OR o.work_mode=f->>'mode')
      AND o.price BETWEEN coalesce((f->>'min')::int,1) AND coalesce((f->>'max')::int,1000000000)
      AND (f->>'level' IS NULL OR CASE WHEN (f->>'atLeast')::boolean THEN v.lvl>=(f->>'level')::int ELSE v.lvl=(f->>'level')::int END)
      AND (NOT slots.timed OR t.slot IS NOT NULL)
    ORDER BY v.lvl DESC NULLS LAST, o.price, o.id
$$;

-- Cả danh sách và tổng số đều tính trên mọi trang của F13.
CREATE VIEW tb.assistant_contracts AS
    SELECT submission_id,employer_id,worker_id,title,amount,state,applied_at FROM tb.escrow_board
    WHERE state IN ('READY','HELD','STARTED','SUBMITTED','FROZEN');

CREATE FUNCTION tb.assistant_threads(p uuid)
RETURNS TABLE(id uuid,title text,revision int) LANGUAGE sql STABLE SECURITY DEFINER
SET search_path=pg_catalog,tb,pg_temp AS $$
    SELECT id,title,revision FROM chat_thread WHERE member_id=p AND touched>now()-interval '7 days'
    ORDER BY touched DESC,id LIMIT 20
$$;

-- Tin F12 chưa có giờ chốt. Chủ tin có thể nêu khung dự kiến, V34 ghi giờ chốt khi ký quỹ.
CREATE FUNCTION tb.assistant_slot(p uuid, j uuid, start_time timestamptz, end_time timestamptz)
RETURNS boolean LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    PERFORM FROM job WHERE id=j AND employer_id=p AND open AND deadline>now() FOR UPDATE;
    IF NOT FOUND OR NOT EXISTS(SELECT FROM job_board WHERE id=j AND state='OPEN') THEN RETURN false; END IF;
    IF start_time IS NULL AND end_time IS NULL THEN DELETE FROM job_schedule WHERE job_id=j;
    ELSIF start_time>now() AND end_time>start_time AND end_time<=start_time+interval '24 hours' AND end_time<=now()+interval '1 year' THEN
        INSERT INTO job_schedule VALUES(j,start_time,end_time) ON CONFLICT (job_id)
            DO UPDATE SET starts_at=excluded.starts_at,ends_at=excluded.ends_at;
    ELSE RETURN false; END IF;
    RETURN true;
END $$;

CREATE FUNCTION tb.assistant_slot(p uuid, j uuid) RETURNS TABLE(starts_at timestamptz, ends_at timestamptz)
LANGUAGE sql STABLE SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
    SELECT s.starts_at,s.ends_at FROM job_schedule s JOIN job ON job.id=s.job_id WHERE job.id=j AND job.employer_id=p
$$;

-- Một dịch vụ do chính thành viên đăng từ trợ lý cho từng kỹ năng. Giữ nguyên các dịch vụ cũ.
CREATE UNIQUE INDEX assistant_offer ON tb.service_offer(member_id,skill_code) WHERE via_assistant;
CREATE FUNCTION tb.assistant_offer(p uuid,skill_id text,caption text,mode text,cost bigint,teach boolean,visible boolean)
RETURNS boolean LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
BEGIN
    IF NOT visible THEN
        UPDATE service_offer SET published=false WHERE member_id=p AND skill_code=skill_id AND via_assistant;
        RETURN FOUND;
    END IF;
    IF NOT EXISTS(SELECT FROM member_skill WHERE member_id=p AND skill_code=skill_id) THEN RETURN false; END IF;
    INSERT INTO service_offer(member_id,skill_code,title,description,work_mode,price,teaching,published,via_assistant)
        VALUES(p,skill_id,caption,caption,mode,cost,teach,true,true)
        ON CONFLICT(member_id,skill_code) WHERE via_assistant DO UPDATE SET title=excluded.title,
        description=excluded.description,work_mode=excluded.work_mode,price=excluded.price,teaching=excluded.teaching,published=true;
    RETURN true;
END $$;
CREATE FUNCTION tb.assistant_offers(p uuid)
RETURNS TABLE(skill text,title text,mode text,price bigint,teaching boolean,published boolean)
LANGUAGE sql STABLE SECURITY DEFINER SET search_path=pg_catalog,tb,pg_temp AS $$
    SELECT skill_code,title,work_mode,price,teaching,published FROM service_offer WHERE member_id=p AND via_assistant ORDER BY skill_code
$$;
REVOKE ALL ON FUNCTION tb.assistant_window(jsonb),tb.assistant_jobs(uuid,jsonb),tb.assistant_people(uuid,jsonb),
    tb.assistant_calendar(uuid),tb.assistant_threads(uuid),tb.assistant_slot(uuid,uuid,timestamptz,timestamptz),tb.assistant_slot(uuid,uuid),
    tb.assistant_offer(uuid,text,text,text,bigint,boolean,boolean),tb.assistant_offers(uuid) FROM PUBLIC;
