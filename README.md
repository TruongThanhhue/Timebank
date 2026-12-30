# TimeBank · Java Backend

Ứng dụng Spring Boot 3.5.16 dùng Java 21, PostgreSQL 17 và Maven 3.9. Module `identity` cung cấp xác thực F01, hồ sơ F09 và trang web tại `/`. JAR dùng chung là `target/timebank.jar`.

## Bản Designer56 cho NetBeans 29

Các màn hình dùng 56 cặp tệp Java và `.form` của GUI Builder. Mở `MainForm` để sửa sidebar, `HomeForm` để sửa trang chủ. [Xem trước 56 form](docs/Xem-56-form.html) · [Hướng dẫn kéo thả](docs/netbeans.md#sửa-form).

Trên Windows, mở dự án trong NetBeans 29 rồi nhấn **F6** hoặc mở [Run_Swing.cmd](Run_Swing.cmd). Swing kết nối tới máy chủ trên cổng 8081. Nếu cổng đang trống, Swing tự khởi động máy chủ từ `E:\Timebank\TimeBank` và chờ API sẵn sàng. Dữ liệu PostgreSQL 17 và Gmail OTP dùng chung với web. Xem [cách đổi đường dẫn và kiểm tra kết nối](docs/netbeans.md#dùng-chung-postgresql-với-web).

## F04 · Đặt lịch thông minh

Mở **Demo_F04.cmd** để dựng lại ứng dụng và chạy với PostgreSQL tạm. Tạo hai tài khoản, thêm kỹ năng vào hồ sơ bên cung cấp, rồi vào **Đặt lịch** trên cả hai tài khoản để thêm giờ rảnh. Xem [hướng dẫn thử, API và tích hợp Git](docs/scheduling.md). Nếu chỉ có JDK 21, dùng **Test_F04_Core.cmd** để chạy kiểm tra nghiệp vụ.

## F08 · Tố cáo và xử lý tranh chấp

Đăng nhập để mở **Đánh giá → Gửi tố cáo** hoặc chọn **Tố cáo tin** trong **Việc làm**. Quản trị viên mở **Trang quản trị → Xem tố cáo**. Xem [demo hai tài khoản, API và kiểm thử](docs/disputes.md).

## F12 · Việc làm và ứng tuyển

Dựng lại bằng `powershell.exe -NoProfile -File ./build.ps1`, sau đó chạy demo như bên dưới. Đăng nhập, mở **Việc làm → Đăng nhu cầu**. Dùng tài khoản khác để gửi đơn. Xem [hướng dẫn thử, giới hạn và API](docs/jobs.md).

## F14 · Nghiệm thu hai phía

Vào **Kí quỹ & Ví** bằng hai tài khoản. Việc trực tuyến thì người làm bấm **Bắt đầu làm** rồi nộp tệp. Việc tại chỗ có hai mốc: người thuê bấm **Tạo mã Check-in** khi bắt đầu và **Tạo mã Check-out** khi xong, người làm quét QR hoặc nhập mã 6 số. Người thuê duyệt là coin về ví người làm, im lặng quá 48 giờ thì hệ thống tự giải ngân. Xem [quy tắc, API và mã lỗi](docs/contract.md).

## F02 · Tìm kiếm và ghép cặp

Mở **Việc làm → Hợp với tôi** để xem việc hợp với mình kèm lý do, hoặc **Tin của tôi → Gợi ý người** để tìm và mời người làm. Xem [cách chấm điểm, quyền riêng tư và API](docs/matching.md).

## F05 · Ưu đãi và quà tặng

Mở **Ưu đãi** để đổi quà bằng TimeCoin kiếm được từ việc làm. ADMIN thêm quà, trao quà theo mã phiếu và hủy phiếu trong **Trang quản trị**. Xem [quy tắc, API và mã lỗi](docs/rewards.md).

## Chạy thử trên Windows

Mở **Demo_F01_F09.cmd** rồi truy cập [TimeBank](http://127.0.0.1:8080). Script khởi tạo PostgreSQL tạm, tài khoản ứng dụng và khóa JWT ngẫu nhiên. Khi chưa có JAR, script sẽ gọi Maven. Dùng Ctrl+C trong cửa sổ demo để dừng. Dữ liệu demo chỉ tồn tại trong lần chạy đó.

1. Trang mở ra ở màn hình đăng nhập. Chuyển sang **Đăng ký** rồi dùng email thử. Ứng dụng đưa bạn vào hồ sơ sau khi tạo tài khoản. Mở liên kết xác minh ở dòng `[DEV MAIL]` trong cửa sổ demo để nhận 50 coin, chưa xác minh thì ví là 0 và chưa đăng tin được.
2. Đổi tên hiển thị, thêm giới thiệu và chọn hình thức làm việc. Tự khai Java mức 3 rồi cập nhật lên 4.
3. Bấm tên ở góc phải rồi **Đăng xuất**, chọn **Quên mật khẩu**. Mở liên kết ở dòng `[DEV MAIL]` trong cửa sổ demo. Đặt mật khẩu mới rồi đăng nhập lại. Dùng dữ liệu giả vì liên kết hiển thị trên máy chạy demo.

Muốn gửi thư xác minh thật qua Gmail thay vì in ra cửa sổ, chạy **Cai_Gmail.cmd** một lần. Xem [cách lấy mật khẩu ứng dụng](docs/identity.md#gửi-thư-thật-qua-gmail).

Nếu cổng 8080 đã dùng, có thể chọn cổng khác từ thư mục dự án.

```powershell
powershell.exe -NoProfile -File .\tools\identity.ps1 -Demo -Port 8081
```

### Thử tải chứng chỉ

Chỉ dùng tệp mẫu trong demo. Mở **Hồ sơ → Chứng chỉ của tôi**, chọn PDF, PNG hoặc JPG, nhập tên, kỹ năng, chọn **Riêng tư** hoặc **Công khai** rồi bấm **Lưu chứng chỉ**. Mở **Xem bản gốc** để xem từng trang hoặc tải lại. Dữ liệu thử và khóa mã hóa biến mất khi dừng demo. Chế độ này bỏ qua ClamAV.

### Che thông tin và gửi xét duyệt

Sau khi tải lên, chọn **Che thông tin**, rà soát từng trang, tạo bản xem trước rồi xác nhận gửi. ADMIN khác chủ chọn **Thẩm định** để đối chiếu và duyệt hoặc trả lại. Xem [hướng dẫn PR09](docs/credential-review.md). Quyết định duyệt chưa cấp kỹ năng.

### Cấp chứng thực

ADMIN chọn **Ký và cấp chứng thực**. Chủ hồ sơ mở **Xem chứng thực → Kiểm tra lại**. ADMIN có thể đình chỉ, khôi phục hoặc thu hồi, kèm lý do. Xem [hướng dẫn PR10](docs/credential-signing.md) về Ed25519, chuỗi SHA-256, mốc đối chiếu và cấu hình cho database lâu dài.

### Công khai chứng chỉ

Trong **Chứng chỉ của tôi**, nút trên từng dòng chuyển giữa **Riêng tư** và **Công khai**. Người khác chỉ thấy ảnh đã che và còn hiệu lực, không bao giờ thấy bản gốc. Vào **Tổng quan → Xem trước hồ sơ** để lấy liên kết cho thành viên đã đăng nhập. Xem [quy tắc công khai](docs/credential-profile.md).

Xem [hướng dẫn PR08](docs/credential-upload.md) để thiết lập lưu trữ lâu dài, quyền admin và kiểm thử trình duyệt.

## Kiểm tra lại

Mở **Test_F01_F09.cmd** hoặc chạy lệnh dưới đây khi máy đã có đủ thư viện Maven. Chạy lại kiểm thử sau khi thay mã để cập nhật JAR dùng cho demo.

```powershell
powershell.exe -NoProfile -File .\tools\identity.ps1 -Offline
```

Script chạy mọi migration trong `src/main/resources/db/migration`, kiểm tra dữ liệu chuyển từ V8, vai trò USER/ADMIN, quyền PostgreSQL, các kịch bản SQL, Maven, ArchUnit, HTTP và JAR. Hai bài kiểm thử cố ý gây lỗi khi tạo hồ sơ và ghi nhật ký chứng chỉ để kiểm tra rollback. Các fixture trong `tests/` chỉ dành cho cụm thử tạm. Muốn chỉ biên dịch và kiểm tra Java khi chưa có PostgreSQL, chạy `powershell.exe -NoProfile -File .\build.ps1`. Các bài cần PostgreSQL sẽ được bỏ qua trong chế độ này. GitHub tự chạy đủ các bài trên cho mỗi pull request, xem `.github/workflows/test.yml`.

Script ưu tiên JDK 21 và PostgreSQL 17 đã cài đặt. Maven lấy từ PATH hoặc IntelliJ. Chạy script trong tiến trình PowerShell riêng để cô lập biến môi trường. Thư viện tải về nằm trong `.maven-repo`, dữ liệu tạm nằm trong `.runtime`, kết quả build nằm trong `target`, đều bên trong dự án.

## Tài liệu

- [Giao diện của nhóm, các màn hình đã kết nối và phần còn thiếu](docs/frontend.md)
- [F15 · Chuông thông báo và giám sát giao dịch](docs/notifications.md) · [Bản demo cục bộ](Demo_F15.cmd)
- [Ảnh hồ sơ, CV, việc đã làm và đã đăng](docs/profile.md)
- [API F01 và F09, SMTP và kết nối database lâu dài](docs/identity.md)
- [Tạo database hoặc nâng cấp từ V7, V8](docs/database.md)
- [Bản đồ module F01–F15](docs/architecture.md)
- [Dữ liệu dùng chung](docs/shared-data.md)
- [Quy trình đóng góp](docs/contributing.md)

Module mẫu `example` hoạt động khi bật profile `example` hoặc `example-postgres`. Endpoint `GET /api/v1/examples/skills/java` đòi hỏi Bearer JWT do F01 cấp.

Bản chatbot độc lập trên máy này được giữ ở `chatbot-demo/`. Mở `Demo_Web.cmd` hoặc `Demo_Chatbot.cmd` ở thư mục gốc như trước. Bản demo đó dùng database và tài khoản mẫu riêng. Trên web chính, [trợ lý F10](docs/assistant.md) dùng tài khoản đang đăng nhập. Khách vẫn thấy bản mẫu. Mở `Demo_F10.cmd` để chạy bản tích hợp với lịch và tin mẫu trên PostgreSQL tạm.
