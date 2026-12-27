# F08 · Tố cáo và xử lý tranh chấp

## Chạy thử trên Windows

Dùng Git Bash ở thư mục chứa pom.xml. Cần JDK 21, Maven 3.9 và PostgreSQL 17.

~~~bash
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File ./build.ps1
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File ./tools/identity.ps1 -Demo -DemoF08
~~~

Mở http://127.0.0.1:8080 trong hai cửa sổ riêng, trong đó có một cửa sổ ẩn danh.
Tùy chọn -DemoF08 chỉ hoạt động cùng -Demo. Script chạy trên máy cục bộ, tạo một cụm tạm rồi xóa khi dừng.
Không chạy tests/demo-f08.sql trên cơ sở dữ liệu dùng lâu dài.

1. Tạo tài khoản mới. Trong **Việc làm**, bấm **Tố cáo tin** trên tin hướng dẫn Java. Chọn **Thông tin sai lệch**, nhập diễn biến cụ thể và đính kèm ảnh mẫu nếu cần. Bấm **Gửi tố cáo**.
2. Trên cửa sổ ẩn danh, đăng nhập admin1@example.test với mật khẩu thử TrangThai123. Mở **Trang quản trị → Xem tố cáo → Xem hồ sơ → Tiếp nhận đơn**.
3. Chọn **Yêu cầu bổ sung**, ghi rõ thông tin cần xác minh rồi bấm **Xác nhận xử lý**.
4. Quay lại cửa sổ thành viên. Bấm **Tải lại** trong hồ sơ hoặc **Đánh giá → Đơn của tôi → Xem hồ sơ**. Nhập câu trả lời rồi **Gửi bổ sung**.
5. Quản trị viên tải lại, chọn **Xác nhận vi phạm** hoặc **Từ chối tố cáo**, ghi lý do và xác nhận. Thành viên tải lại để xem kết luận. Tài khoản chủ tin binh@example.test cùng mật khẩu thử không xem được hồ sơ này.
6. Thử tạo đơn khác từ hồ sơ thành viên, chọn **Rút đơn** khi đơn còn ở trạng thái **Đã gửi**. Mở **Đánh giá → Gửi tố cáo** để tìm lịch hẹn hoặc hợp đồng của chính mình. Trên màn hình hẹp, mục này nằm trong **☰ → Đánh giá & Tố cáo**.

## Quy tắc

- Tố cáo thông thường dùng loại REPORT. Người gửi có thể rút trước khi tiếp nhận. Một người gửi tối đa 5 đơn trong 24 giờ trượt, tính cả đơn đã rút. Mỗi người chỉ có một đơn đang mở cho mỗi thành viên, lịch hẹn hoặc tin đăng. Với hợp đồng, giữ khóa duy nhất theo hợp đồng, người gửi và loại của V32.
- Mục Vấn đề thanh toán chỉ phân loại phản ánh. Để đóng băng tiền, mở tranh chấp từ **Kí quỹ & Ví → Hợp đồng Kí quỹ** khi F13 cho phép. Lệnh này dùng loại DISPUTE, không bị chặn bởi hạn mức tố cáo.
- ADMIN độc lập tiếp nhận đơn. Chỉ người tiếp nhận được yêu cầu bổ sung hoặc kết luận. Yêu cầu bổ sung có thể lặp lại. Mỗi lần thay đổi gửi số revision đang xem. Mọi lý do và nội dung bổ sung dài 10–1.000 ký tự sau khi bỏ khoảng trắng hai đầu. Lý do xử lý hiển thị cho người nộp.
- Tố cáo không thay đổi ví, không khóa tài khoản và không tự gỡ tin. Với DISPUTE, không rút hay từ chối để tránh làm kẹt tiền. ADMIN nhập số TimeCoin nguyên cho người làm trước phí trong khoảng 0 đến giá trị hợp đồng. Hàm tb.admin_resolve của F13 phân xử và hoàn phần còn lại theo quy tắc ví. Phán quyết tạo qua API cũ cũng cập nhật lịch sử. Trường hợp UNCLEAR trước V32 cần đối soát riêng qua API quản trị cũ.
- Trạng thái đi từ SUBMITTED sang UNDER_REVIEW rồi RESOLVED hoặc REJECTED. Khi yêu cầu thêm thông tin, đơn chuyển từ UNDER_REVIEW sang NEED_MORE_INFO và trở lại UNDER_REVIEW sau khi bổ sung. WITHDRAWN chỉ đi từ SUBMITTED. Không tự mở lại đơn đã kết thúc.
- Hệ thống lưu thông báo cho người gửi vào tb.notification khi quản trị viên cập nhật. Mở lại hồ sơ hoặc tải lại để lấy trạng thái mới. Chưa có thông báo đẩy hoặc tự động xử phạt.

## API

Các đường dẫn dưới đây dùng tiền tố /api/v1 và Bearer JWT của F01. Không truyền mã người gửi hay vai trò. Các danh sách trả tối đa 21 hàng, hiển thị 20 và dùng hàng dư để xác định còn trang sau. Trang bắt đầu ở 0.

| Phương thức | Đường dẫn | Dữ liệu |
|---|---|---|
| GET | /disputes/subjects | type là bookingId, contractId hoặc jobId. q và page tùy chọn |
| POST | /disputes | category, reason và duy nhất một trong targetId, jobId, bookingId, contractId. Trả 201 và id |
| GET | /me/disputes | status, page |
| GET | /disputes/{id} | report và events theo thứ tự revision |
| GET | /disputes/{id}/images/{revision} | Ảnh PNG riêng tư, không lưu cache |
| POST | /disputes/{id}/withdraw | revision |
| POST | /disputes/{id}/supplement | revision, note, ảnh tùy chọn |
| GET | /admin/disputes | kind, status, page |
| POST | /admin/disputes/{id}/{action} | CLAIM, REQUEST_INFO, REJECT hoặc RESOLVE. Gửi revision, note trừ CLAIM, award chỉ khi phân xử DISPUTE |

Ví dụ tạo tố cáo thành viên trong demo khi đăng nhập bằng tài khoản mới

~~~json
{"targetId":"aaaaaaaa-0000-4000-8000-000000000002","category":"MISREPRESENTATION","reason":"Nội dung giới thiệu kỹ năng không đúng với trao đổi."}
~~~

Các loại khác gồm NO_SHOW, HARASSMENT, FRAUD, PAYMENT_DISPUTE và OTHER. Khi đính kèm ảnh, gửi multipart/form-data có phần entry kiểu application/json và phần image kiểu image/png hoặc image/jpeg. Mỗi lần một ảnh, tối đa 3 ảnh mỗi đơn. Giới hạn 8 triệu điểm ảnh, 5 MB trước và sau khi ghi lại PNG. Không giữ EXIF và tên tệp gốc. Ảnh phục vụ đối chiếu trực quan, không phải bản sao nguyên vẹn theo byte.

Lỗi thường gặp gồm 400 dữ liệu sai, 401 thiếu phiên, 403 không đủ quyền, 404 không có quyền xem hoặc không tồn tại, 409 trùng đơn hay trạng thái cũ, 413 ảnh quá lớn, 415 sai định dạng, 429 vượt hạn mức và 503 thiếu khóa ảnh.

## Vận hành và kiểm thử

Chạy migration F08 tiếp theo V38 và cập nhật ops/grants.sql theo [quy trình database](database.md).
V39 mở rộng tb.report, giữ đơn cũ, thêm tb.report_event chỉ ghi nối tiếp và tb.report_image.
Ảnh dùng khóa CREDENTIAL_KEY_BASE64 32 byte của hệ thống với AES-GCM, nonce riêng và dữ liệu xác thực gắn với mã đơn và lần cập nhật. Bảo quản khóa ngoài Git. Lý do và ghi chú lưu dạng văn bản trong database, cần giới hạn người có quyền sao lưu và đọc trực tiếp. Các bản ghi tài khoản chỉ đọc theo quyền hiện có.

Dừng demo bằng Ctrl+C trước khi chạy

~~~bash
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File ./tools/identity.ps1
~~~

Bộ thử tích hợp chạy tests/dispute.sql, ReportPolicyTest và DisputeHttpTest. Để chạy thêm trình duyệt, cài phụ thuộc theo [hướng dẫn giao diện](frontend.md) rồi thêm -WithBrowser. Bài thử frontend/disputes-check.cjs dùng ba phiên độc lập và lưu ảnh vào .runtime.
