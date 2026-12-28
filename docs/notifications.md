# F15 · Thông báo và giám sát giao dịch

Sau khi đăng nhập, mở nút chuông bên cạnh ảnh đại diện để xem thông báo của mình. Chọn **Chưa đọc** để lọc, **Đánh dấu đã đọc** để xử lý một tin hoặc **Đọc tất cả** để đánh dấu đến mốc mới nhất của hộp thư. Mở đường dẫn dưới tin sẽ đưa bạn đến trang nghiệp vụ tương ứng. Chỉ mở chuông không làm mất trạng thái chưa đọc.

## Chạy thử trên Windows

Mở [Demo_F15.cmd](../Demo_F15.cmd). Sau khi Spring Boot khởi động, vào [TimeBank trên máy](http://127.0.0.1:8091). Lệnh dùng JDK 21, PostgreSQL 17 và Maven 3.9 theo hướng dẫn ở [README](../README.md). Nếu chưa có thư viện trong bộ nhớ đệm, chạy `.\build.ps1` lần đầu khi có mạng.

Bản thử nạp dữ liệu giả trên một cụm PostgreSQL tạm, mở web trên loopback và dừng khi nhấn Ctrl+C. Các tài khoản dưới đây chỉ dành cho demo. Mật khẩu chung là `TrangThai123`.

| Đăng nhập | Cách kiểm tra |
|---|---|
| mai@demo.test | Mở chuông để xem đơn ứng tuyển, đề xuất mới, ví và lời nhắc giờ học. Đánh dấu một tin rồi đăng nhập lại để kiểm tra |
| bao@demo.test | Đăng nhập ở cửa sổ riêng. Vào Tin nhắn và nhắn cho Mai ở phòng Hướng dẫn Java cơ bản. Chuông của Mai cập nhật mà không cần tải lại |
| admin@demo.test | Vào Trang quản trị → Giám sát gian lận → Xem cảnh báo. Có ba cảnh báo mới: Mai và Bảo thuê qua lại, ba tài khoản dồn xu cho Lê Gom Xu, hai tài khoản của Mai chung hộp thư. Bấm **Đã xem**, ghi lý do rồi bấm **Bỏ qua**, hoặc bấm **Xử lý** cạnh tên người gian lận |

## Nguồn dữ liệu và thời gian

- Các sự kiện F02, F03, F04, F05, F06, F07, F08, F12, F13 và F14 ghi thông báo cùng giao dịch nghiệp vụ. Chỉ khi giao dịch commit, PostgreSQL mới báo cho ứng dụng qua `LISTEN/NOTIFY`. Một kết nối dùng chung phục vụ các tab đang mở. SSE chỉ truyền tín hiệu cập nhật.
- Hợp đồng: người làm nhận tin khi việc được ký quỹ, bị hủy hoặc hoàn tiền. Người thuê nhận tin khi người làm bắt đầu, nộp bài hoặc trả việc. Tranh chấp và tự giải ngân báo cho cả hai.
- Chat: mỗi phòng chỉ có một tin chưa đọc "Bạn có tin nhắn mới", tin nhắn sau đẩy nó lên đầu. Đọc rồi mới tạo tin khác. Thông báo không chứa nội dung chat. Đề xuất điều khoản luôn báo riêng.
- Lịch hẹn: báo cho đối tác khi tạo, xác nhận, từ chối, đổi giờ, hủy hoặc xác nhận hoàn thành.
- Chứng chỉ: chủ hồ sơ nhận tin khi được duyệt hoặc cần chỉnh sửa. Quản trị viên nhận tin khi có tố cáo, tranh chấp hoặc dấu hiệu gian lận mới, trừ khi chính họ là người trong cuộc.
- Nhắc hai bên trong 15 phút trước giờ hẹn F04 và trước giờ làm của hợp đồng đã ký quỹ. Nếu đề xuất đổi giờ còn chờ, giờ đã chốt trước đó vẫn được dùng.
- Hợp đồng còn chờ nghiệm thu được nhắc trong 2 giờ cuối trước hạn 48 giờ và chỉ khi `tb.can_auto_release` cho phép. Tranh chấp, thiếu chứng cứ, lịch không hợp lệ, đã quá hạn hoặc đã giải ngân đều bị loại.
- Tác vụ nhắc chạy sau 10 giây rồi mỗi 30 giây, tác vụ dò gian lận chạy sau 15 giây rồi mỗi 5 phút. Chỉ mục duy nhất theo người nhận, loại nhắc, mã và thời điểm ngăn gửi trùng khi chạy lại hoặc chạy nhiều máy. Có thể tắt cả hai bằng `TIMEBANK_NOTIFICATIONS_REMINDERS=false`.
- Tab bị ẩn thì đóng luồng, mở lại tab thì nối và đồng bộ ngay. Trình duyệt chỉ cho khoảng 6 kết nối tới một máy chủ, nên nhờ vậy mở nhiều tab không bị treo. Một tài khoản mở tối đa 12 luồng, quá số đó trả 429.
- Trình duyệt kết nối lại SSE sau khi ngắt, có nút **Làm mới**. Nếu máy chủ trung gian có bộ đệm, tắt bộ đệm cho luồng SSE. Đăng xuất đóng luồng, xóa nội dung và bỏ kết quả về muộn. Hết phiên thì chỉ báo và đợi người dùng đăng nhập lại, không xóa chữ đang gõ. Tắt máy chủ thì mọi luồng đóng ngay. Không gửi token qua URL.

## Quyền truy cập và cảnh báo

Mọi API có tiền tố `/api/v1`, yêu cầu Bearer JWT của F01 và lấy người nhận từ tài khoản vừa xác thực. Mã thông báo là chuỗi số để giữ nguyên độ chính xác của bigint. Các API quản trị yêu cầu vai trò ADMIN ở bộ lọc, controller và truy vấn PostgreSQL.

| Phương thức và đường dẫn | Kết quả |
|---|---|
| GET `/me/notifications?size=12&unread=true&before=123` | Danh sách giảm dần theo mã, tối đa 50 tin. Tham số đều tùy chọn. Giữ các trường `body`, `at` và thêm `id`, `category`, `readAt`, `ref` (mã phòng chat, tin tuyển hoặc bài nộp để mở đúng chỗ) |
| GET `/me/notifications/status` | Số chưa đọc và mã mới nhất |
| GET `/me/notifications/events` | Luồng `text/event-stream` gửi tín hiệu `inbox`. Mỗi kết nối kéo dài tối đa hai phút rồi kết nối lại |
| PUT `/me/notifications/{id}/read` | Trả 204 kể cả khi đã đọc. Tin của người khác hoặc không tồn tại trả 404 |
| PUT `/me/notifications/read-all?through=123` | Trả số tin đã thay đổi, giữ các tin có mã lớn hơn mốc đã nhận |
| GET `/admin/alerts` | Tối đa 200 cảnh báo, chưa xử lý lên trước. Mỗi cảnh báo có `kind`, `state`, thành viên, 20 hợp đồng mới nhất, tổng xu, lý do và người xử lý |
| POST `/admin/alerts/scan` | Dò ngay, trả 204 |
| PUT `/admin/alerts/{id}` | Nhận `{"state":"ACKNOWLEDGED","reason":null}` hoặc `{"state":"DISMISSED","reason":"..."}`. Trả 204, thiếu lý do trả 400, đã có người xử lý trả 409 |
| GET `/admin/suspects` | Cặp có hợp đồng đã giải ngân theo cả hai chiều trong 30 ngày, số lần mỗi chiều, tổng giá trị trước phí và lần gần nhất |
| GET `/admin/clones` | Nhóm email cùng hộp thư theo `tb.mailbox` của F01. Bỏ phần +tag, chỉ gộp dấu chấm với Gmail và Googlemail |

`tb.risk_signals` tìm năm dấu hiệu trên các hợp đồng đã giải ngân trong 30 ngày:

| `kind` | Dấu hiệu |
|---|---|
| PAIR | Hai người thuê qua lại |
| REPEAT | Một người thuê cùng một người từ 10 lần |
| RING | A thuê B, B thuê C, C thuê A, mỗi chiều từ 2 lần |
| FUNNEL | Từ 3 người, mỗi người dồn ít nhất 80% số xu đã chi cho cùng một người |
| CLONE | Nhiều tài khoản chung một hộp thư |

Cảnh báo lưu ở `tb.risk_alert` với bốn trạng thái: NEW (cần xem), ACKNOWLEDGED (đã xem), DISMISSED (đã bỏ qua, lý do 10 đến 500 ký tự), HANDLED (đã xử lý, V49). **Đã xem** chỉ là đánh dấu để theo dõi tiếp, không xử lý ai.

**Xử lý** chọn từng người trong cảnh báo: nhắc nhở, trừ 0–100 TimeCoin về quỹ (không vượt số dư), trừ sao uy tín hoặc khóa tài khoản, luôn kèm lý do. Mỗi người bị xử lý một lần cho mỗi lần cảnh báo được tìm thấy. API là `POST /admin/alerts/{id}/penalties`. Cảnh báo đã xử lý chỉ mở lại khi nhóm chung hộp thư có thêm người, hoặc số hợp đồng mới nhiều bằng số đã xem.

Hệ thống không tự khóa tài khoản hay sửa điểm uy tín, quản trị viên quyết định. Người làm giỏi có ba khách mới cũng có thể rơi vào FUNNEL, khi đó quản trị viên ghi lý do rồi bỏ qua. Quản trị viên không thấy và không xử lý được cảnh báo về chính mình.

## Tích hợp

Áp dụng [migration F15](../src/main/resources/db/migration/V48__notifications_risk.sql) sau V47 rồi chạy lại [ops/grants.sql](../ops/grants.sql) theo [hướng dẫn database](database.md). Thông báo cũ được giữ lại và tính là đã đọc. Tránh nạp tệp demo vào cơ sở dữ liệu thật.

Chạy `.\tests\migration.ps1`, `node --test "tests/*.cjs"`, `node frontend/scheduling-check.cjs` và `.\tools\identity.ps1 -Offline -WithBrowser`. Các bài riêng nằm tại [SQL](../tests/notifications.sql), [quy tắc báo tin và cảnh báo](../tests/notifications-rules.sql), [HTTP](../src/test/java/vn/edu/timebank/notification/InboxHttpTest.java), [luồng SSE](../src/test/java/vn/edu/timebank/notification/InboxLifecycleTest.java) và Chrome ([luồng chính](../frontend/notifications-check.cjs), [nhiều tab, hết phiên, mở đúng phòng](../frontend/notifications-regression.cjs)).
