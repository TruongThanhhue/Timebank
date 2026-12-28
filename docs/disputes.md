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
7. Thử tranh chấp ký quỹ. Dữ liệu mẫu có sẵn hợp đồng 50 TimeCoin đã nộp bài giữa binh@example.test (người thuê) và lan@example.test (người làm), cùng mật khẩu thử. Đăng nhập Bình, mở **Kí quỹ & Ví → Mở tranh chấp**, nhập lý do rồi **Xác nhận**. Đăng nhập Lan, mở **Kí quỹ & Ví → Xem lý do tranh chấp → Xem hồ sơ**. Đăng nhập admin1, mở **Trang quản trị → Xem tố cáo**, chọn loại **Tranh chấp ký quỹ**, mở hồ sơ rồi bấm **Xem chat và tệp kết quả**.

## Quy tắc

- Tố cáo thông thường dùng loại REPORT. Người gửi có thể rút trước khi tiếp nhận. Một người gửi tối đa 5 đơn trong 24 giờ trượt, tính cả đơn đã rút. Mỗi người chỉ có một đơn đang mở cho mỗi thành viên, lịch hẹn, tin đăng hoặc hợp đồng. Đơn đã rút hoặc đã kết luận thì gửi đơn mới được. Tranh chấp thì mỗi hợp đồng chỉ có một đơn.
- Mục Vấn đề thanh toán chỉ phân loại phản ánh. Để đóng băng tiền, mở tranh chấp từ **Kí quỹ & Ví → Hợp đồng Kí quỹ** khi F13 cho phép. Lệnh này dùng loại DISPUTE, không bị chặn bởi hạn mức tố cáo.
- ADMIN độc lập tiếp nhận đơn. Chỉ người tiếp nhận được yêu cầu bổ sung hoặc kết luận. Yêu cầu bổ sung có thể lặp lại. Người gửi không trả lời thì người tiếp nhận vẫn kết luận được. ADMIN khác bấm **Tiếp nhận thay** được khi người giữ đơn không còn là ADMIN, hoặc khi đơn không có thay đổi trong 48 giờ. Nhờ hai luật này, tiền ký quỹ không bị đóng băng mãi. Người gửi không thấy mã và tên ADMIN xử lý. Mỗi lần thay đổi gửi số revision đang xem. Mọi lý do và nội dung bổ sung dài 10–1.000 ký tự sau khi bỏ khoảng trắng hai đầu. Lý do xử lý hiển thị cho người nộp.
- Gửi tố cáo không làm thay đổi ví, tài khoản hay tin đăng của ai. Khi chọn **Xác nhận vi phạm**, ADMIN chọn thêm được hình phạt cho người bị tố cáo (V49):
  - trừ 0–100 TimeCoin trả cho người tố cáo, không vượt số dư đang có nên không ai bị phạt thành nợ;
  - trừ 0,5, 1 hoặc 2 sao uy tín, điểm thấp nhất là 1;
  - khóa tài khoản, mở lại ở **Trang quản trị → Quản lý người dùng**.
- Phạt và kết luận nằm trong một giao dịch: phạt lỗi thì đơn còn nguyên. Mỗi lần phạt là một dòng không sửa được trong `tb.penalty`. Người bị phạt nhận thông báo về mức phạt, không biết ai tố cáo và lý do chi tiết. Tranh chấp ký quỹ chỉ chia tiền, không phạt thêm.
- Với DISPUTE, không rút hay từ chối để tránh làm kẹt tiền. ADMIN nhập số TimeCoin nguyên trả cho người làm, từ 0 đến giá trị hợp đồng. Phân xử không thu phí. Hàm tb.admin_resolve của F13 trả đúng số đó và hoàn phần còn lại cho người thuê. Phán quyết tạo qua API cũ cũng cập nhật lịch sử. Trường hợp UNCLEAR trước V32 cần đối soát riêng qua API quản trị cũ.
- Trạng thái đi từ SUBMITTED sang UNDER_REVIEW rồi RESOLVED hoặc REJECTED. Khi yêu cầu thêm thông tin, đơn chuyển từ UNDER_REVIEW sang NEED_MORE_INFO, rồi trở lại UNDER_REVIEW sau khi bổ sung hoặc được kết luận luôn. WITHDRAWN chỉ đi từ SUBMITTED. Không tự mở lại đơn đã kết thúc.
- Hệ thống lưu thông báo cho người gửi vào tb.notification khi quản trị viên cập nhật. Kết quả phân xử được báo cho cả hai bên. Mở lại hồ sơ hoặc tải lại để lấy trạng thái mới. Hệ thống không tự xử phạt, chỉ ADMIN quyết định.

## Ai xem được gì

| Nội dung | Người gửi | Bên kia | ADMIN không liên quan | ADMIN là một bên của vụ việc |
|---|---|---|---|---|
| Tố cáo (REPORT): nội dung, lịch sử, ảnh | Có | Không, máy chủ trả 404 | Có | Như thành viên thường |
| Tranh chấp (DISPUTE): lý do, bổ sung, kết luận, số tiền | Có | Có, chỉ đọc | Có | Như thành viên thường |
| Tranh chấp: ảnh minh chứng | Có | Không, chỉ biết là có ảnh | Có | Như thành viên thường |
| Tranh chấp: điều khoản, toàn bộ chat, tệp kết quả trong hồ sơ | Không | Không | Có, kể cả sau khi phân xử | Không |

- Hai bên vẫn đọc chat trong **Tin nhắn** và tải tệp kết quả trong **Kí quỹ & Ví** như trước. Không bên nào thấy ADMIN nào đang xử lý.
- Bên kia muốn trả lời thì nhắn trong chat của hợp đồng. Chat không bị khóa khi có tranh chấp, và ADMIN thấy tin nào được gửi sau lúc mở tranh chấp.
- Biểu mẫu mở tranh chấp báo trước là bên kia đọc được lý do. Trang chat báo trước là ADMIN đọc được chat khi có tranh chấp.
- Chat nằm trong `tb.negotiation_message`, tệp nằm trong `tb.evidence_file`. `ops/grants.sql` chỉ cho ứng dụng thêm và đọc, không cho sửa nội dung hay xóa. Vì vậy bằng chứng luôn còn nguyên mà không cần chép bản sao. `DisputeHttpTest` kiểm tra điều này.
- Tố cáo thường không mở được chat, để không ai lấy cớ tố cáo mà đọc tin nhắn riêng của người khác.
- `EvidencePort` là cổng đọc bằng chứng theo UML 06. `JdbcEvidence` dùng lại đúng điều kiện ADMIN của `JdbcDisputes`, nên luật xem chỉ viết một nơi.

## API

Các đường dẫn dưới đây dùng tiền tố /api/v1 và Bearer JWT của F01. Không truyền mã người gửi hay vai trò. Các danh sách trả tối đa 21 hàng, hiển thị 20 và dùng hàng dư để xác định còn trang sau. Trang bắt đầu ở 0.

| Phương thức | Đường dẫn | Dữ liệu |
|---|---|---|
| GET | /disputes/subjects | type là bookingId, contractId hoặc jobId. q và page tùy chọn |
| POST | /disputes | category, reason và duy nhất một trong targetId, jobId, bookingId, contractId. Trả 201 và id |
| GET | /me/disputes | status, page. Gồm đơn mình gửi và tranh chấp đối tác mở với mình |
| GET | /disputes/{id} | report và events theo thứ tự revision. Trong report, mine là đơn do mình giữ, claimable là đơn được phép tiếp nhận |
| GET | /disputes/{id}/images/{revision} | Ảnh PNG riêng tư, không lưu cache |
| POST | /disputes/{id}/withdraw | revision |
| POST | /disputes/{id}/supplement | revision, note, ảnh tùy chọn |
| GET | /admin/disputes | kind, status, page |
| GET | /admin/disputes/{id}/evidence | page. Chỉ hồ sơ DISPUTE. contract gồm điều khoản, giờ ký quỹ, giờ nộp, dung lượng và SHA-256 của tệp. messages là chat theo thứ tự gửi, mỗi trang 100 tin và một hàng dư |
| GET | /admin/disputes/{id}/file | Tệp kết quả, luôn tải về, không lưu cache. 404 khi chưa nộp hoặc việc tại chỗ |
| POST | /admin/disputes/{id}/{action} | CLAIM, REQUEST_INFO, REJECT hoặc RESOLVE. Gửi revision, note trừ CLAIM, award chỉ khi phân xử DISPUTE, `fine` tùy chọn khi RESOLVE một REPORT: `{"coins":20,"stars":0.5,"lock":false}` |

Ví dụ tạo tố cáo thành viên trong demo khi đăng nhập bằng tài khoản mới

~~~json
{"targetId":"aaaaaaaa-0000-4000-8000-000000000002","category":"MISREPRESENTATION","reason":"Nội dung giới thiệu kỹ năng không đúng với trao đổi."}
~~~

Các loại khác gồm NO_SHOW, HARASSMENT, FRAUD, PAYMENT_DISPUTE và OTHER. Khi đính kèm ảnh, gửi multipart/form-data có phần entry kiểu application/json và phần image kiểu image/png hoặc image/jpeg. Mỗi lần một ảnh, tối đa 3 ảnh mỗi đơn. Tệp tối đa 5 MB và 8 triệu điểm ảnh. Giao diện tự xoay ảnh theo EXIF và thu nhỏ ảnh lớn trước khi gửi. Máy chủ thu nhỏ tiếp nếu bản PNG lưu lại nặng hơn 5 MB và chỉ đọc hai ảnh cùng lúc. Không giữ EXIF và tên tệp gốc. Ảnh phục vụ đối chiếu trực quan, không phải bản sao nguyên vẹn theo byte.

Lỗi thường gặp gồm 400 dữ liệu sai, 401 thiếu phiên, 403 không đủ quyền, 404 không có quyền xem hoặc không tồn tại, 409 trùng đơn hay trạng thái cũ, 413 ảnh quá lớn, 415 sai định dạng, 429 vượt hạn mức và 503 thiếu khóa ảnh.

## Vận hành và kiểm thử

Chạy các migration còn thiếu đến V45 rồi cập nhật `ops/grants.sql` theo [quy trình database](database.md).
V44 mở rộng `tb.report`, giữ đơn cũ và thêm lịch sử cùng ảnh minh chứng. V45 bổ sung quyền tiếp nhận thay, cho phép kết luận khi chờ bổ sung và cho gửi tố cáo mới sau khi đơn cũ kết thúc. Mốc 48 giờ chỉ dùng để xét quyền nhận thay.

Khi bấm xem ảnh trong lúc tiếp nhận đơn, giao diện dùng lại yêu cầu tải ảnh theo phiên bản minh chứng của chính hồ sơ đó. Mở hồ sơ khác, tải lại thủ công hoặc đổi phiên sẽ bỏ yêu cầu cũ. Bài kiểm thử Chrome trong `frontend/disputes-check.cjs` chủ động trả ảnh sau lúc giao diện cập nhật và kiểm tra chỉ có một yêu cầu tải ảnh.

Ảnh dùng khóa CREDENTIAL_KEY_BASE64 32 byte của hệ thống với AES-GCM, nonce riêng và dữ liệu xác thực gắn với mã đơn và lần cập nhật. Bảo quản khóa ngoài Git. Lý do và ghi chú lưu dạng văn bản trong database, cần giới hạn người có quyền sao lưu và đọc trực tiếp. Các bản ghi tài khoản chỉ đọc theo quyền hiện có.

Dừng demo bằng Ctrl+C trước khi chạy

~~~bash
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File ./tools/identity.ps1
~~~

Bộ thử tích hợp chạy tests/dispute.sql, tests/v49.sql (xử phạt), ReportPolicyTest và DisputeHttpTest. Để chạy thêm trình duyệt, cài phụ thuộc theo [hướng dẫn giao diện](frontend.md) rồi thêm -WithBrowser. Bài thử frontend/disputes-check.cjs dùng ba phiên độc lập và lưu ảnh vào .runtime.
