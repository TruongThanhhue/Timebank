# F04 · Đặt lịch thông minh

Bản tích hợp với mã nguồn [TimeBank develop](https://github.com/TruongThanhhue/Timebank/tree/develop), nền V1–V14. Java 21, Spring Boot 3.5.16, JDBC và PostgreSQL 17. Dùng tài khoản F01 và kỹ năng F09. Không cần khóa API AI.

## Chạy thử trên Windows

Giải nén ZIP vào thư mục riêng, ví dụ `D:\TimeBank-F04`. Thư mục gốc của project là nơi có `pom.xml`. Có thể mở bằng **File → Open Project** trong NetBeans. Chọn JDK 21.

| Muốn làm gì | Cách chạy |
|---|---|
| Kiểm tra nhanh nghiệp vụ | Mở `Test_F04_Core.cmd`. Chỉ cần Java 21 có bộ biên dịch trên PATH. Kết quả mong đợi là `PASS: 49 F04 checks`. |
| Mở web | Cài JDK 21, Maven 3.9 và PostgreSQL 17. Đặt `JAVA_HOME` trỏ tới JDK, thêm `java` và `mvn` vào PATH. Mở `Demo_F04.cmd` rồi vào [TimeBank](http://127.0.0.1:8080). |
| Chạy bộ test tích hợp của nhóm | Dừng demo rồi mở `Test_F01_F09.cmd`. Script cũng chạy `SchedulingHttpTest` trên database tạm, gồm hai lượt xác nhận đồng thời. |
| Kiểm tra logic giao diện | Từ thư mục project, chạy `node frontend/scheduling-check.cjs` với Node.js 20 trở lên. Bộ test dùng DOM và API mô phỏng. |

Lần dựng đầu cần mạng để Maven lấy thư viện. Bản demo tạo database tạm, tự cấp quyền và nạp lần lượt các migration. Không chạy lên database dùng chung. Dừng demo bằng Ctrl+C, dữ liệu tạm sẽ bị xóa. Để đổi cổng hoặc đường dẫn PostgreSQL, sau khi build, chạy lệnh này từ thư mục gốc trong PowerShell.

```powershell
powershell.exe -NoProfile -File .\tools\identity.ps1 -Demo -Port 8081 -PgBin "C:\Program Files\PostgreSQL\17\bin"
```

Để kiểm tra trên trình duyệt thật, dùng Node.js, Chrome hoặc Edge cùng các công cụ của nhóm. Lệnh đầu dựng lại tài nguyên giao diện. Lệnh sau kiểm tra cả hai phiên đăng nhập và chiều rộng màn hình 320, 390 px.

```powershell
powershell.exe -NoProfile -File .\tools\frontend.ps1
powershell.exe -NoProfile -File .\tools\identity.ps1 -WithBrowser
```

## Kịch bản trình bày với hai tài khoản

1. Mở hai cửa sổ trình duyệt riêng, có thể dùng một cửa sổ ẩn danh. Tạo tài khoản A và B bằng email thử. Tại **Hồ sơ** của B, thêm kỹ năng **Lập trình Java**.
2. Cả hai mở **Đặt lịch**. Giờ hiện theo 24 giờ, đổi **Bắt đầu** hoặc **số phút** thì **Kết thúc** tự tính theo. Chọn cùng một ngày mai. A thêm giờ rảnh 08:00–11:00. B thêm giờ rảnh 09:00–12:00, sau đó thêm giờ bận 09:30–10:00.
3. B bấm **Sao chép mã của tôi**. A dán mã đó vào **Tìm giờ chung**. Cũng có thể dùng liên kết hồ sơ F09 hoặc bấm **Đặt lịch với thành viên này** trên hồ sơ B.
4. A chọn Java, đặt tên buổi hẹn, chọn 60 phút và tìm trong ngày mai. Hệ thống gợi ý 10:00–11:00. Đoạn 09:00–09:30 chỉ dài 30 phút nên bị bỏ qua.
5. A bấm **Gửi lời mời**. B bấm **Làm mới** trên lịch tuần có ngày mai rồi **Xác nhận**. A làm mới để xem kết quả. Từ giờ, cả A và B đều bận trong khung đã chốt.
6. Thử đổi lịch bằng cách thêm giờ rảnh 14:00–16:00 cho cả hai. A chọn **Đổi giờ**, tìm giờ buổi chiều, bấm **Đề nghị giờ này**. B làm mới lịch tuần gốc và chọn **Nhận giờ mới** hoặc **Giữ giờ cũ**. Khi B chưa trả lời, A được **Rút đề nghị đổi giờ**. Nếu giờ mới đã bị chiếm, lịch ban đầu vẫn được giữ.
7. Hai bên có thể hủy trước khi bắt đầu. Để thử hoàn thành, chờ buổi hẹn kết thúc rồi mỗi người bấm **Xác nhận hoàn thành**. Người thứ hai cần làm mới để có phiên bản mới nhất.

Nhấn một ngày để lọc trong tuần, nhấn lại để xem cả tuần. Lịch được nhập và hiển thị theo giờ thiết bị. Tệp **Tải lịch .ics** chứa giờ hẹn đã chốt và yêu cầu nhắc trước 15 phút. Nhập tệp vào ứng dụng lịch hỗ trợ thông báo. Nếu đổi hoặc hủy, tự cập nhật lịch trên thiết bị. F04 chưa đồng bộ nền với Google Calendar hoặc F15.

## Đưa phần F04 vào repo

Bản ZIP đã có code. Bản vá Git dành cho người có repo sạch chưa có F04. Chỉ dùng một cách. Bản vá được tạo cho mã nền `develop` có V14, không dùng trực tiếp cho `main` khi nhánh đó còn ở V9.

Ví dụ, lưu bản vá cùng cấp với thư mục repo rồi mở Git Bash trong repo. Kiểm tra `git status` trước, giữ nguyên mọi thay đổi đang làm của nhóm và dùng nhánh riêng.

```bash
git status --short
git fetch origin
git switch --no-track -c feature/f04-smart-scheduling-anh origin/develop
git apply --check ../TimeBank_F04_SmartScheduling.patch
git apply --index ../TimeBank_F04_SmartScheduling.patch
git diff --cached --check
git diff --cached --stat
```

Nếu bước kiểm tra báo xung đột, dừng trước khi áp dụng. Kiểm tra riêng xem `V15` đã được dùng bởi một tính năng khác chưa, vì hai tệp khác tên vẫn có thể trùng số. Nếu có, thống nhất số tiếp theo khi ghép. Không chạy đè V15 lên một bản F04 khác đã cài. Sau khi chạy kiểm thử trên máy nhóm, có thể commit và tạo Pull Request về `develop`.

```bash
git commit -m "feat(scheduling): add F04 shared availability and booking lifecycle"
git push -u origin feature/f04-smart-scheduling-anh
```

### Database lâu dài

Đối với database mới, làm theo [database.md](database.md). PostgreSQL tạm của demo đã tự cấu hình. Với database đang ở V14, sao lưu trước rồi dùng chủ schema chạy lệnh sau đúng một lần từ thư mục repo. Spring của nhóm đang tắt Flyway tự động.

```bash
psql -X -h 127.0.0.1 -U postgres -d timebank -v ON_ERROR_STOP=1 -1 -f src/main/resources/db/migration/V15__smart_scheduling.sql -f ops/grants.sql
```

## Quy tắc đề xuất cho nhóm duyệt

- Mỗi người khai báo nhiều khoảng rảnh và bận. Một lần khai báo tối đa 24 giờ. Khoảng tra cứu tối đa 31 ngày. Lịch hẹn ở tương lai trong vòng 365 ngày, dài 15–480 phút, đầu và cuối ở mốc 15 phút.
- PostgreSQL gộp giờ rảnh từng người, trừ giờ bận, lịch đã chốt và ca hợp đồng có ký quỹ chưa đóng, rồi lấy phần giao. Dùng khoảng nửa mở nên 09:00–10:00 không trùng 10:00–11:00.
- **Giờ bận tự động (V49).** Hai bên chốt đề xuất ở **Tin nhắn** thì giờ đó thành giờ bận của cả hai, hiện là “Bận (tự động)”. `tb.work_slots` tính giờ này từ đề xuất đã chốt và hợp đồng đang ký quỹ, không chép sang `tb.availability`, nên đổi giờ, rút đơn hay hủy kèo thì lịch tự trống lại.
- Java làm tròn lên mốc 15 phút, loại buổi không đủ thời lượng. Nếu có giờ mong muốn, xếp theo độ lệch tuyệt đối so với giờ đó. Cùng độ lệch thì chọn giờ sớm hơn. Không nhập giờ ưu tiên thì đưa giờ sớm nhất lên đầu.
- Người yêu cầu không thể hẹn chính mình. Kỹ năng phải có trên hồ sơ F09 bên cung cấp, tự khai hoặc đã xác minh. Điều này không thay thế điều kiện nhận việc chuyên môn của F11. Giới hạn 10 lời mời tạo thành công trong 60 giây cho mỗi người gửi.
- Lời mời chờ không giữ chỗ. Chặn lời mời trùng cùng cặp và khoảng giờ. Chỉ người nhận được duyệt hoặc từ chối. Kiểm tra lại giờ trống lúc duyệt. Lời mời quá giờ bắt đầu được hiển thị là hết hạn.
- Khi chờ đổi, giờ cũ vẫn được giữ. Chỉ người còn lại được duyệt hoặc từ chối. Khi một trong hai mốc bắt đầu đã qua, đề nghị hết hiệu lực và giờ cũ được giữ. Chỉ hoàn thành khi cả hai xác nhận sau giờ kết thúc.
- Thời điểm API dùng ISO 8601 có múi giờ. Java dùng Instant, PostgreSQL dùng timestamptz. Mọi lệnh sửa lịch phải kèm version hiện tại. Lịch của bên thứ ba trả 404.

## API và điểm nối

Mọi đường dẫn dưới đây có tiền tố `/api/v1/scheduling`. Gửi Bearer JWT do F01 cấp. Máy chủ lấy danh tính từ Principal. Không gửi mã người thao tác trong JSON.

| Phương thức | Đường dẫn | Ý nghĩa |
|---|---|---|
| GET | `/availability?from=…&to=…` | Khoảng rảnh và bận của mình |
| POST | `/availability` | Thêm khoảng với startsAt, endsAt, busy |
| DELETE | `/availability/{id}` | Xóa khoảng của mình |
| GET | `/work` | Giờ bận tự động của mình: title, startsAt, endsAt, held (đã ký quỹ chưa) |
| GET | `/suggestions` | peerId, from, to, durationMinutes, tùy chọn limit (1–30), preferredAt, replaceId |
| POST | `/bookings` | Tạo lời mời, trả 201 và version 0 |
| GET | `/bookings?from=…&to=…` | Lịch của mình giao khoảng tìm kiếm |
| GET | `/bookings/{id}` | Chi tiết cho người tham gia |
| POST | `/bookings/{id}/reschedule` | Đề nghị giờ mới với startsAt, endsAt và version |
| PATCH | `/bookings/{id}` | Gửi decision và version |

Ví dụ lời mời dưới đây cần thay UUID và thời gian bằng dữ liệu từ gợi ý. Gửi đủ các trường, kể cả `note` rỗng theo quy ước JSON của repo.

```json
{
  "peerId": "20000000-0000-4000-8000-000000000002",
  "title": "Ôn tập Java OOP",
  "skillCode": "java",
  "mode": "ONLINE",
  "note": "",
  "startsAt": "2027-01-15T03:00:00Z",
  "endsAt": "2027-01-15T04:00:00Z"
}
```

Ví dụ chấp nhận lời mời mới tạo là `{"decision":"ACCEPT","version":0}`. Các thao tác còn lại gồm `REJECT`, `CANCEL`, `ACCEPT_CHANGE`, `REJECT_CHANGE` và `COMPLETE`. `REJECT_CHANGE` do đối tác gửi là từ chối, do người đề nghị gửi là rút đề nghị, cả hai đều giữ giờ cũ. Dùng phiên bản trả về mới nhất. Lỗi 409 yêu cầu làm mới hoặc tìm giờ khác, 403 là sai quyền, 400 là dữ liệu không hợp lệ, 429 là vượt tần suất.

## Vị trí mã và giới hạn tích hợp

- Trong `src/main/java/vn/edu/timebank/scheduling`, đọc `domain/TimeRange.java` để thấy cách xếp hạng và `domain/Booking.java` để thấy chuyển trạng thái. `SchedulingService` điều phối. `SchedulingController` nhận HTTP. `TransactionalScheduling` bọc các lệnh ghi trong businessTx với READ COMMITTED.
- `JdbcScheduleStore` dùng businessJdbc. Hai khóa advisory theo thành viên được lấy theo thứ tự thống nhất. Sau khi khóa, service đọc lại phiên bản, kiểm tra toàn bộ thời lượng rồi cập nhật lịch và ghi `tb.booking_event` trong cùng giao dịch. Cơ chế chống đặt trùng áp dụng cho các luồng cùng tuân thủ khóa F04.
- Dùng lại `tb.availability` của V6. Giữ chữ ký `tb.free_time` cho F02/F10. Đồng bộ thao tác thêm, xóa giờ rảnh từ `tb.chat_calendar`. Từ V34, [ký quỹ F13](escrow.md) dùng cùng khóa này, kiểm tra lịch bận rồi ghi ca hợp đồng vào `tb.job_schedule`.
- F04 không tự tạo hợp đồng, không chuyển tiền hoặc quyết toán, không gửi tin nhắn. F08 có thể tham chiếu bookingId. Nhật ký là dữ liệu nội bộ, chưa phát thông báo F15.
- Chạy test tích hợp của nhóm trước khi merge để xác minh quyền SQL, Maven, ArchUnit, HTTP, tình huống hai yêu cầu duyệt đến đồng thời và giao diện thực tế.
