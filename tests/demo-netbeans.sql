-- Dữ liệu mẫu thêm cho bản NetBeans: quà để đổi, việc trực tiếp có vị trí ở Hà Nội. Chỉ nạp vào database trong .runtime/netbeans.
INSERT INTO tb.reward(name,description,cost,stock,per_member) VALUES
    ('Ly sứ TimeBank','Nhận tại văn phòng khoa',20,15,2),
    ('Voucher in 50 trang','Dùng tại tiệm photo cổng trường',10,40,3),
    ('Áo thun câu lạc bộ','Size M, L, XL',80,5,1);
UPDATE tb.job SET latitude=v.lat,longitude=v.lng FROM (VALUES
    ('Dạy Spring Boot cơ bản',21.005,105.843),('Sửa phát âm tiếng Anh',21.037,105.834),('Luyện IELTS Speaking',21.020,105.820),
    ('Kèm giải tích 1',20.981,105.788),('Dạy guitar đệm hát',21.047,105.873)) AS v(title,lat,lng) WHERE job.title=v.title;
