# PR08 · Chứng chỉ riêng tư (F11)

Thành viên tải lên chứng chỉ để chuẩn bị xác minh kỹ năng. Một tài liệu mới có trạng thái `PRIVATE`. Chỉ chủ sở hữu và quản trị viên còn quyền mới xem được bản gốc, kể cả khi chứng chỉ để [Công khai](credential-profile.md). Mức chứng thực từ 1 đến 3 do quản trị viên chọn khi duyệt, độc lập với mức tự khai từ 1 đến 5. Việc tải lên không thay đổi `tb.verified_skill`, quyền ứng tuyển hay quyền ký hợp đồng.

## Demo với dữ liệu giả

1. Trên Windows, chạy `Test_F01_F09.cmd` sau khi sửa nguồn để cập nhật JAR. Lần đầu cần Maven tải cả Apache PDFBox. Mở `Demo_F01_F09.cmd` rồi vào [trang chủ](http://127.0.0.1:8080).
2. Đăng ký tài khoản A, vào **Hồ sơ → Chứng chỉ của tôi**. Chọn một PDF không khóa, PNG hoặc JPEG, tối đa 5 MiB và 10 trang. Ảnh tối đa 16 triệu điểm ảnh, mỗi chiều không quá 10.000 px. Giao diện gửi tệp đến máy chủ để tạo ảnh xem trước trang đầu trong bộ nhớ.
3. Nhập tên, chọn kỹ năng, chọn **Riêng tư** hoặc **Công khai**. Bấm **Lưu chứng chỉ**. Kiểm tra mục **Đã xác minh** vẫn giữ số cũ. Mở **Xem bản gốc**, chuyển trang PDF hoặc chọn **Tải bản gốc**.
4. Đăng xuất rồi đăng ký tài khoản B. Danh sách của B trống. Đăng nhập lại A để xem tệp của A trong cùng lần chạy.
5. Với tài khoản đã được cấp vai trò ADMIN, vào **Trang quản trị → Quản lý chứng chỉ → Xem chứng chỉ**. Chọn **Thẩm định** để xem phiên bản đã gửi của thành viên khác. Demo thông thường không tạo sẵn admin. Bài kiểm thử trình duyệt bên dưới tự tạo dữ liệu thử và kiểm tra cả vai trò này.

Script demo và kiểm thử tạo PostgreSQL tạm cùng khóa ngẫu nhiên, chỉ phục vụ trên 127.0.0.1 và bỏ qua quét virus. Chỉ dùng dữ liệu giả. Khi dừng demo, cụm tạm bị xóa. Bản đã tải về trên máy vẫn do người dùng quản lý.

## Khi dùng database lâu dài

- Cài [V11 và quyền PostgreSQL](database.md) và cấu hình [Spring Boot](identity.md). Cấp quyền quản trị bằng quy trình DBA sẵn có. Không chạy fixture trong `tests/` trên database này.
- Cấu hình `CREDENTIAL_KEY_BASE64` bằng khóa ngẫu nhiên 32 byte mã hóa Base64. Cung cấp qua biến môi trường của tiến trình hoặc kho bí mật. Dùng khóa riêng với JWT. Lưu bản sao khóa tách biệt với bản sao database. Giữ cùng khóa sau mỗi lần khởi động. Đổi hoặc mất khóa khi chưa mã hóa lại sẽ làm bản gốc cũ không đọc được. PR08 chưa hỗ trợ xoay khóa tự động.
- Chạy ClamAV daemon trên 127.0.0.1, biến `CREDENTIAL_CLAMD_PORT` mặc định 3310. Cập nhật dữ liệu nhận diện, cho phép INSTREAM nhận ít nhất 5 MiB. Để `TIMEBANK_CREDENTIAL_DEMO` ở mặc định false. Nếu dịch vụ không xác nhận tệp sạch, máy chủ từ chối tệp. Tệp bị từ chối không được giữ lại.
- Khi triển khai ngoài máy cục bộ, dùng HTTPS. Trước khi nhận dữ liệu thật, thử khôi phục khóa và database cùng nhau, xác nhận quét tệp với clamd thật và áp dụng hạn mức tài nguyên cho xử lý tài liệu.

## API riêng tư

Dùng Bearer JWT của F01 với tiền tố `/api/v1`. Các POST nhận multipart/form-data. Tên trường tệp là `file`. Danh sách nhận `page` từ 0 và `size` từ 1 đến 50, trả về `items` và `hasNext`.

| Phương thức và đường dẫn | Kết quả |
|---|---|
| POST `/credentials/preview` | 200, PNG trang đầu của tệp mới chọn. Không lưu tệp |
| POST `/credentials` | 201, thông tin tài liệu. Gửi thêm `title` dài 1–120 ký tự, `skillCode` trong danh mục và `visible`, mặc định false |
| PUT `/credentials/{id}/public` | 204, chủ chuyển giữa Riêng tư và Công khai bằng `{"visible":true}` |
| GET `/credentials/me` | 200, hồ sơ của chính mình, mới nhất trước |
| GET `/credentials/{id}` | 200, thông tin tài liệu |
| GET `/credentials/{id}/preview?page=1` | 200, PNG của trang đã chọn, đánh số từ 1 |
| GET `/credentials/{id}/original` | 200, tệp gốc tải về. Tên do máy chủ đặt |
| GET `/admin/credentials` | 200, danh sách toàn hệ thống, chỉ ADMIN |

Máy chủ lấy ID chủ từ phiên khi tải lên, lấy chủ hiện tại từ database khi đọc và gọi `AccessPolicy`. Khách nhận 401. Người dùng thường truy cập danh sách admin nhận 403. Người không có quyền đọc tài liệu nhận cùng mã 404 như tài liệu không tồn tại. Đầu vào không hợp lệ trả 400, quá dung lượng trả 413, dịch vụ quét hoặc khóa không khả dụng trả 503.

PDF có JavaScript, tệp đính kèm, biểu mẫu XFA hoặc lệnh mở chương trình bị từ chối với mã `ACTIVE_CONTENT`. Dựng một trang quá 5 giây trả `PDF_TOO_COMPLEX`. Mỗi lúc chỉ đọc hai tệp, tối đa 20 lượt chờ, lượt thừa nhận 429 `RENDER_BUSY`. Quét tệp và dựng ảnh chạy ngoài giao dịch nên không giữ kết nối database. Luật này chỉ áp dụng khi tải lên, các tệp đã lưu trước đó không được quét lại.

PDF được đọc trong một tiến trình Java riêng (`PdfWorker`), tối đa 512 MB bộ nhớ và bị dừng khi quá giờ. PDF vài trăm KB có thể bung ra hàng trăm MB: khi đó chỉ tiến trình này hết bộ nhớ, người tải nhận `PDF_TOO_COMPLEX`, ứng dụng vẫn chạy. Tiến trình con nhận PDF qua stdin, không ghi tệp tạm và không có mật khẩu database hay khóa mã hóa.

Mỗi người lưu tối đa 20 chứng chỉ trong 24 giờ (`TOO_MANY_UPLOADS`) và chỉ được gửi 2 tệp cùng lúc, cả máy chủ nhận 20 tệp (`UPLOAD_BUSY`). Cả hai lỗi đều là 429.

## Dữ liệu và ranh giới PR

- `tb.credential_document` lưu chủ, tiêu đề, kỹ năng và cờ công khai `is_public`. Cột `requested_level` chỉ còn giá trị ở hồ sơ có trước V50. Đây là metadata có thể truy vấn. Không nhập mã số văn bằng vào tiêu đề.
- `tb.credential_file` lưu bản gốc đã mã hóa AES-256-GCM trong PostgreSQL. Mỗi tệp dùng nonce ngẫu nhiên riêng. ID hồ sơ, ID chủ, loại tệp và phiên bản gắn với dữ liệu xác thực. SHA-256 dùng để đối chiếu nội dung sau giải mã. Không lưu tên tệp gốc hay tạo URL công khai.
- `tb.credential_access_log` lưu người thao tác, tài liệu, hành động, thời gian và kết quả cho phép. Ghi cả lần từ chối đọc tài liệu có thật, ở mọi API chứng chỉ, thẩm định, chứng thực và chia sẻ. ADMIN mở bản gốc khi thẩm định được ghi là `ORIGINAL`. Lưu hồ sơ, tệp và nhật ký tải lên trong cùng giao dịch. Vai trò ứng dụng chỉ ghi thêm vào nhật ký.
- [PR09](credential-review.md) thêm che thông tin, xác nhận và xét duyệt. [PR10](credential-signing.md) dùng Ed25519 và Hash Chain với SHA-256. PR08 không công bố ảnh hay gửi tệp cho chatbot.

## Kiểm thử

Chạy từ thư mục dự án với JDK 21, Maven, PostgreSQL 17, Node.js và Chrome hoặc Edge.

```powershell
powershell.exe -NoProfile -File .\tools\frontend.ps1
powershell.exe -NoProfile -File .\tools\identity.ps1 -WithBrowser
```

Sau khi đã tải đủ thư viện, có thể thêm `-Offline` vào mỗi lệnh. Ảnh giao diện mẫu nằm ở `.runtime/ui-credential-*.png` và tệp minh họa ở `.runtime/PR08-chung-chi-mau.png`. Kiểm thử cố ý gây hai lỗi database để kiểm tra hoàn tác. Xem kết quả Maven, JAR, trình duyệt và SQL ở cuối log. Kiểm thử kết nối quét dùng máy chủ giả lập cục bộ.
