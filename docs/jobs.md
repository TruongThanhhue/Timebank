# F12 · Việc làm và ứng tuyển

## Chạy bằng Git Bash trên Windows

Dùng JDK 21, Maven 3.9 và PostgreSQL 17 có unaccent, pg_trgm. Đứng ở thư mục chứa pom.xml. Dùng JAVA_HOME dạng đường dẫn Windows nếu JDK nằm ngoài thư mục mặc định. Lần đầu cần mạng để tải thư viện.

```bash
powershell.exe -NoProfile -File ./build.ps1 &&
powershell.exe -NoProfile -File ./tools/identity.ps1 -Demo
```

Mở [TimeBank](http://127.0.0.1:8080). Giữ cửa sổ server mở. Thông báo Demo F01/F09 là tên cũ. Kiểm tra có V16__job_applications.sql và V17__exclude_expired_job_suggestions.sql trong log. Nếu bận cổng, thêm `-Port 8081` vào lệnh thứ hai và đổi cổng trên trình duyệt. Thêm `-PgBin 'D:\PostgreSQL\17\bin'` nếu PostgreSQL nằm ở đó. Khi đổi code phải build lại JAR. Nhấn Ctrl+C sẽ dừng và dọn database demo. Xem [nâng cấp database lưu lâu dài](database.md) khi có nhu cầu.

## Thử bằng ba tài khoản

1. Mở ba phiên trình duyệt độc lập. Mỗi phiên đăng ký bằng email thử khác nhau. Đăng nhập trước khi chọn **Việc làm**. A xác minh email trước để có 50 TimeCoin.
2. A chọn **Đăng nhu cầu**. Nhập tiêu đề, mô tả, kỹ năng Java, trực tuyến, 30 TimeCoin, phổ thông, 1 suất và hạn ngày mai. Nhập quá số dư thì biểu mẫu báo ngay và không cho đăng. Chọn **Đăng tin**. Tin hiện ở **Tin của tôi**.
3. B mở **Tìm việc**, bấm **Làm mới**, chọn tin của A, bấm **Ứng tuyển**, viết lời và **Gửi đơn**. B có 4/5 lượt còn lại.
4. C chọn bộ lọc **Đã đóng**, thấy tin của A kèm lý do **Đã đủ đơn chờ xét** và không còn nút **Ứng tuyển**. Nếu C gửi từ cửa sổ mở trước B, API trả HTTP 409.
5. B mở **Đơn đã gửi** và **Rút đơn**. C chuyển về **Đang nhận đơn**, làm mới rồi nộp được. B vẫn còn 4/5 lượt và không thể nộp lại cho tin đó.
6. A mở **Tin của tôi → Làm mới → Ứng viên (2)**. B đã rút, C chờ xét. Nhấn tên để xem hồ sơ. Chọn **Chấp nhận** và xác nhận. C vào **Đơn đã gửi → Làm mới** sẽ thấy **Được chọn**. Dùng nút làm mới của F12, vì tải lại cả trang sẽ mất token trong bộ nhớ.

## Quy tắc chống spam

- Một tài khoản đăng tối đa **10 tin trong 60 phút gần nhất**, tính cả tin đã đóng. Giới hạn ở JobService, khóa theo chủ tin tại JdbcJobStore. Chỉ được sửa trước khi có đơn đầu tiên. Revision chặn các bản chỉnh sửa lỗi thời.
- **Thù lao không vượt khả năng chi trả** (V49): số dư cộng hạn mức nợ của F13, ví đang âm thì chưa đăng được. Đăng tin chưa trừ tiền, tiền chỉ bị giữ lúc ký quỹ. Trước đây chỉ kiểm tra lúc ký quỹ nên người 0 coin vẫn đăng được. `JobService` hỏi qua cổng `JobBudget`.
- Việc trực tiếp chọn được **nơi làm việc** bằng GPS hoặc bản đồ. Database làm tròn 3 số lẻ, khoảng 110 m, để không lộ số nhà. Bỏ trống thì tin không hiện ở **Việc ở gần**.
- Mỗi thành viên gửi tối đa **5 đơn thành công mỗi ngày**, đặt lại lúc 00:00 theo Asia/Ho_Chi_Minh. Cấu hình ở tb.job_daily_limit(). Lượt đã gửi được tính cả khi bị từ chối hoặc rút. Đơn thất bại không mất lượt. Mỗi người chỉ nộp một lần cho mỗi tin.
- Mỗi tin có **1 tới 50 suất chờ xét**. Đầy suất chuyển FULL. Từ chối hoặc rút sẽ trả suất. Tin hết hạn chuyển EXPIRED khi đọc và không nhận đơn. Chủ tin vẫn có thể xét các đơn đã nộp đúng hạn. Đóng tin từ chối các đơn chờ.
- **Bốn lựa chọn lọc trạng thái** (V50): Mọi trạng thái, Đang nhận đơn, Đã đóng, Hết hạn. Người tìm việc chỉ cần biết còn nộp được không, nên ba trạng thái CLOSED, FILLED và FULL của database cùng hiện là **Đã đóng**, lý do ghi ngay dưới tin:

| Trạng thái | Nghĩa | Còn nộp đơn được không |
|---|---|---|
| Đang nhận đơn | OPEN | Được |
| Đã đóng | Chủ tin tự ngừng nhận (CLOSED) hoặc đã chọn người (FILLED) | Không |
| Đã đóng, đủ đơn chờ xét | FULL | Chưa, nhưng tin tự nhận lại khi có người rút hoặc bị từ chối |
| Hết hạn | EXPIRED, quá hạn ứng tuyển. Chủ tin vẫn xét các đơn đã nộp | Không |

- **Thương lượng** ở mỗi tin mở thẳng phòng chat. Chưa nộp đơn thì tin nhắn đầu tiên cũng là đơn ứng tuyển, xem [F03](negotiation.md).
- Chủ tin chọn **một người** theo khóa UNIQUE(job_id) của hợp đồng V2. Đơn được chọn thành ACCEPTED, các đơn còn chờ thành REJECTED, tin thành FILLED. Không tự chuyển tiền, lập hợp đồng hay tạo lịch hẹn. **Chưa ký quỹ thì hai bên còn đổi ý được** (V42): người làm rút đơn (`withdraw`) hoặc chủ tin bỏ chọn (`reject`), bên kia nhận thông báo và tin nhận đơn trở lại. Người đã bị từ chối không nộp lại được. Ký quỹ rồi thì chỉ còn các nút ở **Kí quỹ & Ví**. F13 chỉ được giữ tiền cho ứng viên đã chọn qua luồng riêng.
- Bảng tin luôn hiện tên người đăng để người ứng tuyển biết mình sắp làm cho ai. Lựa chọn ẩn tên ở hồ sơ chỉ áp dụng cho phần gợi ý F02.
- Số lượt, số suất và giới hạn đăng là chính sách đề xuất cho phiên bản này. Nếu thay đổi sau triển khai, cập nhật chính sách bằng migration mới và sửa kiểm thử tương ứng.

## Các phần mã cần đọc

| Thành phần | Trách nhiệm |
|---|---|
| job/domain/Job, Submission | Dữ liệu, quyền và chuyển trạng thái |
| job/application/port/in/JobUseCase và application/service/JobService | Ca sử dụng, phân trang, khóa và quyết định |
| job/adapter/in/web/JobController | Lấy UUID từ principal F01, bỏ qua mọi giả định về danh tính phía giao diện |
| job/adapter/out/identity | Đọc thành viên và danh mục F09 qua các cổng công khai |
| job/adapter/out/jdbc và infrastructure | Spring JDBC, giao dịch PostgreSQL, gọi VerifiedJobs của F11 |
| V16__job_applications.sql và ops/grants.sql | Mở rộng bảng dùng chung, bảo vệ thao tác SQL, cấp quyền theo vai trò |
| static/jobs.js và jobs.css | Giao diện sau đăng nhập. Dùng API và phiên của identity.js |

Hàm tb.reserve_job_application khóa theo thành viên rồi khóa hàng tin bằng FOR UPDATE. Trong READ COMMITTED, hàm kiểm tra lại revision, hạn, đơn trùng, số suất và hạn mức trước khi thêm tb.job_submission. Khóa ngoại trì hoãn bắt buộc phải có dòng tb.application tương ứng khi commit. Tin phổ thông dùng businessTx với tb.apply_for_job. Tin cấp 1–3 dùng proofTx và VerifiedJobs.apply trong cùng giao dịch để kiểm tra chứng thực. Tự khai kỹ năng không thay thế được F11. Khi đổi điều kiện nộp đơn, sửa cả view `tb.match_pair` của [F02](matching.md), nếu không `tests/matching.sql` sẽ báo lệch.

Trạng thái tuyển dụng lấy từ tb.job_board. Trường open của V1 còn được V2 dùng để giữ tiền. Tin đã chọn người bị ẩn khỏi tìm kiếm qua search_doc.published, giữ open cho đến lúc ký quỹ. Chỉ tin có deadline mới đi qua F12. Trạng thái hết hạn được tính tại thời điểm truy vấn. Từ V17, tìm kiếm và gợi ý của chatbot F10 dùng `tb.discoverable_job` trước khi xếp hạng, chọn chủ tin và phân trang. Ngay khi `deadline <= statement_timestamp()`, tin bị loại khỏi kết quả mới kể cả khi chỉ mục vẫn đánh dấu đã đăng. Tin cũ chưa có hạn tiếp tục theo quy tắc V1. Bảng tb.job_application_event ghi lịch sử phục vụ tích hợp F15 về sau. Chưa có thông báo thời gian thực.

## API

Các đường dẫn dưới dùng tiền tố `/api/v1` và Bearer JWT. JSON không nhận trường lạ. Bắt đầu từ page=0, mặc định size=12, tối đa 50. Kết quả phân trang có items, page và hasNext.

| HTTP | Đường dẫn | Tác dụng |
|---|---|---|
| POST | /jobs | Tạo tin, trả 201 |
| GET | /jobs | Lọc bằng keyword, skillCode, mode, mine, state, sort, page, size |
| GET | /jobs/nearby?latitude=21.03&longitude=105.78&radius=5 | Việc trực tiếp đang mở của người khác trong 1–50 km, gần nhất trước, tối đa 50 |
| GET | /jobs/{jobId} | Chi tiết và trạng thái đơn của mình |
| PATCH | /jobs/{jobId}?revision=0 | Gửi đầy đủ các trường tin với phiên bản đang xem |
| POST | /jobs/{jobId}/close?revision=0 | Đóng tin |
| POST | /jobs/{jobId}/applications | Gửi đơn, trả id của đơn và 201 |
| GET | /jobs/{jobId}/applications | Chủ tin đọc danh sách ứng viên |
| GET | /me/job-applications | Đơn đã gửi |
| GET | /me/job-quota | Số đã dùng, hạn mức và thời điểm đặt lại |
| POST | /job-applications/{id}/accept | Chủ tin chấp nhận |
| POST | /job-applications/{id}/reject | Chủ tin từ chối, hoặc bỏ chọn khi chưa ký quỹ |
| POST | /job-applications/{id}/withdraw | Ứng viên rút đơn đang chờ, hoặc đã được chọn mà chưa ký quỹ |

Mặc định state=OPEN và sort=recent. Có thể chọn state=ALL, CLOSED hoặc EXPIRED. CLOSED gồm cả tin FULL và FILLED. Dùng sort=deadline để ưu tiên hạn gần nhất. Dùng mine=true&state=ALL cho tin của tôi.

Ví dụ JSON đăng tin, thay deadline bằng thời gian tương lai.

```json
{"title":"Ôn Java OOP","description":"Cần hướng dẫn kế thừa","skillCode":"java",
 "workMode":"ONLINE","price":30,"maxApplicants":1,"requiredLevel":0,
 "deadline":"2030-01-15T18:00:00+07:00"}
```

Việc trực tiếp (`OFFLINE`) gửi thêm được `latitude` và `longitude`, có đủ cả hai hoặc bỏ cả hai.

Ví dụ gửi đơn với revision do GET /jobs/{jobId} trả về.

```json
{"revision":0,"message":"Mình có thể ôn phần kế thừa và đa hình."}
```

Lỗi trả về code và message. HTTP 400 khi đầu vào sai hoặc tự nộp, 401 thiếu phiên, 403 sai quyền hoặc thiếu chứng thực, 404 không tìm thấy, 409 hết suất, trùng, không đủ TimeCoin (`NOT_ENOUGH_COINS`), tin đã thay đổi hoặc tài khoản người nộp đã bị vô hiệu hóa (`WORKER_INACTIVE`), 429 vượt hạn mức.

## Kiểm thử trước khi mở pull request

Dừng bản demo trước. Script chạy trên cụm tạm, không nạp tests/*.sql lên dữ liệu thật.

```bash
powershell.exe -NoProfile -File ./tools/identity.ps1
```

Kiểm tra JobPolicyTest, JobHttpTest, CredentialHttpTest, HexagonalArchitectureTest và tests/jobs.sql. Các bài kiểm tra đồng thời bao gồm suất cuối, lượt cuối trong ngày, tin thứ mười, cùng một đơn và hai quyết định chọn người. Để thử cả trình duyệt, cài Node 20+, Chrome hoặc Edge rồi chạy hai lệnh sau. Sau khi build frontend hãy kiểm tra git status để tránh đưa tài nguyên phát sinh ngoài phạm vi vào PR.

```bash
powershell.exe -NoProfile -File ./tools/frontend.ps1
powershell.exe -NoProfile -File ./tools/identity.ps1 -WithBrowser
```
