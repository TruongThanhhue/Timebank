-- 30 tin mẫu của F10. AssistantQualityTest dùng để đo chất lượng, bản demo dùng để thử khung chat. CHỈ chạy trên database tạm.
-- ha@demo.test là chủ tin, nam@demo.test là người hỏi. Mật khẩu đều là TrangThai123.
INSERT INTO tb.member VALUES('eeeeeeee-0000-4000-8000-000000000001'),('eeeeeeee-0000-4000-8000-000000000002');
INSERT INTO tb.member_profile(member_id,display_name) VALUES
    ('eeeeeeee-0000-4000-8000-000000000001','Lê Thu Hà'),('eeeeeeee-0000-4000-8000-000000000002','Nguyễn Văn Nam');
INSERT INTO tb.account(id,email,password_hash) VALUES
    ('eeeeeeee-0000-4000-8000-000000000001','ha@demo.test','$2a$10$rhFV9k/RmvzFRzG6idqup.fp3cE50z4QcnosfVK6Meq0NwlKTPaxS'),
    ('eeeeeeee-0000-4000-8000-000000000002','nam@demo.test','$2a$10$rhFV9k/RmvzFRzG6idqup.fp3cE50z4QcnosfVK6Meq0NwlKTPaxS');
SELECT tb.confirm_email(id) FROM tb.account WHERE email IN ('ha@demo.test','nam@demo.test');
INSERT INTO tb.job(employer_id,title,description,skill_code,work_mode,price,required_level,max_applicants,deadline)
SELECT 'eeeeeeee-0000-4000-8000-000000000001',title,description,skill,mode,price,0,5,now()+interval '9 days' FROM (VALUES
    ('Ôn Java OOP cuối kỳ','Cần người kèm phần kế thừa, đa hình, interface','java','ONLINE',30),
    ('Sửa lỗi bài tập lớn Java Swing','Ứng dụng quản lý thư viện bị lỗi khi lưu dữ liệu','java','ONLINE',60),
    ('Dạy Spring Boot cơ bản','Làm REST API, kết nối PostgreSQL','java','OFFLINE',80),
    ('Viết script Python lọc dữ liệu','Đọc file csv, gộp cột, xuất báo cáo','python','ONLINE',45),
    ('Học Python cho người mới','Biến, vòng lặp, hàm, bài tập nhỏ mỗi buổi','python','ONLINE',25),
    ('Cào dữ liệu trang bán hàng','Thu thập giá sản phẩm mỗi ngày, lưu vào csv','python','ONLINE',70),
    ('Thiết kế logo câu lạc bộ','Tối giản, tông xanh, gửi file vector','design','ONLINE',50),
    ('Làm poster cho đêm nhạc','Khổ A3, có sẵn nội dung và ảnh','design','ONLINE',35),
    ('Chỉnh lại slide thuyết trình','20 trang, làm lại bố cục và màu cho đẹp','design','ONLINE',20),
    ('Vẽ minh họa nhân vật cho truyện ngắn','Phong cách hoạt hình, 5 nhân vật','design','ONLINE',90),
    ('Làm trang giới thiệu cá nhân','Một trang, xem được trên điện thoại','web-design','ONLINE',75),
    ('Sửa giao diện trang bán hàng','HTML, CSS bị vỡ trên điện thoại','web-design','ONLINE',55),
    ('Luyện nói tiếng Anh theo cặp','45 phút mỗi buổi, chủ đề hằng ngày','english','ONLINE',15),
    ('Dịch bài báo tiếng Anh','3 trang về môi trường, dịch sang tiếng Việt','english','ONLINE',40),
    ('Sửa phát âm tiếng Anh','Gặp ở thư viện trường','english','OFFLINE',30),
    ('Chữa bài viết IELTS Task 2','Góp ý từ vựng, ngữ pháp, bố cục','ielts','ONLINE',35),
    ('Luyện IELTS Speaking','Mục tiêu 6.5, hỏi đáp như phòng thi','ielts','OFFLINE',50),
    ('Kèm giải tích 1','Giới hạn, đạo hàm, tích phân','math','OFFLINE',40),
    ('Giải bài tập đại số tuyến tính','Ma trận, định thức, hệ phương trình','math','ONLINE',30),
    ('Ôn xác suất thống kê','Biến ngẫu nhiên, ước lượng, kiểm định','math','ONLINE',35),
    ('Làm báo cáo Excel có PivotTable','Tổng hợp doanh thu, vẽ biểu đồ','excel','ONLINE',40),
    ('Dạy hàm Excel cho người mới','VLOOKUP, IF, SUMIFS','excel','OFFLINE',25),
    ('Sửa CV xin thực tập','Rà lại phần dự án và kinh nghiệm','cv','ONLINE',20),
    ('Phỏng vấn thử vị trí bán hàng','Hỏi như thật rồi góp ý','cv','ONLINE',30),
    ('Dựng video giới thiệu câu lạc bộ','2 phút, có nhạc nền và phụ đề','video','ONLINE',60),
    ('Cắt ghép clip TikTok','5 clip ngắn dưới 60 giây','video','ONLINE',35),
    ('Chụp ảnh kỷ yếu lớp','40 người, nửa ngày ở trường','photography','OFFLINE',100),
    ('Chụp sản phẩm đồ thủ công','15 món, nền trắng','photography','OFFLINE',45),
    ('Dạy guitar đệm hát','Hợp âm cơ bản, 4 buổi','guitar','OFFLINE',40),
    ('Thay dây đàn guitar','Có sẵn dây mới','guitar','OFFLINE',10)
) j(title,description,skill,mode,price);
