# F14 · Hợp đồng, tiến độ và nghiệm thu

## Nhớ trong một câu

**Sau khi F13 ký quỹ tạo hợp đồng, F14 quản lý trọn vòng đời thực hiện: xem chi tiết, bắt đầu trong khung giờ đã chốt, nộp bằng chứng thật (tệp hoặc OTP), mở tranh chấp đóng băng tiền và tự giải ngân sau 48 giờ.**

## API (`/api/v1/contracts`)

Mọi đường dẫn yêu cầu Bearer JWT của F01. Danh tính người thao tác lấy từ `Principal`. Các thao tác ghi thay đổi trạng thái yêu cầu header `Idempotency-Key` (UUID).

| Phương thức và đường dẫn | Ai gọi | Thân yêu cầu / Ghi chú | Kết quả |
|---|---|---|---|
| `GET /{id}` | Hai bên | Xem chi tiết hợp đồng, điều khoản, mã băm, lịch làm, mốc nộp `submittedAt` và mốc tự giải ngân `autoReleaseAt` | `200`, `ContractDetail` (người lạ `403`, không tồn tại `404`) |
| `POST /{id}/start` | Người làm | Chỉ việc ONLINE. Bắt đầu trong khung giờ `[starts_at, ends_at)` (`Idempotency-Key`) | `200` (sớm `409 TOO_EARLY`, qua giờ `409 SLOT_OVER`) |
| `POST /{id}/file` | Người làm | Nộp tệp `application/octet-stream`, 1 byte – 1 MB, chỉ việc `ONLINE` (`Idempotency-Key`) | `200` (rỗng `400 EMPTY_FILE`, >1 MB `400 FILE_TOO_LARGE`, >2 MB `413 BODY_TOO_LARGE`) |
| `GET /{id}/file` | Hai bên | Tải tệp bằng chứng, trả kèm `Content-Disposition: attachment`, `X-Content-Type-Options: nosniff`, `Cache-Control: no-store` | `200` nhị phân (không có / người lạ `404 NO_FILE`) |
| `POST /{id}/check-in/otp` | Người thuê | Cấp mã khi OFFLINE đang HELD và đến giờ | 200, mã 6 số |
| `POST /{id}/check-in/otp/verify` | Người làm | Gửi code kèm Idempotency-Key | 200, accepted |
| `POST /{id}/check-out/otp` hoặc `POST /{id}/otp` | Người thuê | Tạo mã 6 số dùng trong 10 phút, chỉ khi việc `OFFLINE` đang `STARTED` | `200`, `{"code":"123456"}` |
| `POST /{id}/check-out/otp/verify` hoặc `POST /{id}/otp/verify` | Người làm | Nhập mã `{"code":"123456"}` (`Idempotency-Key`), chỉ việc `OFFLINE`, tối đa 5 lượt sai độc lập; gửi lại cùng khóa + cùng mã không tính thêm lượt; đổi mã cùng khóa trả `409 IDEMPOTENCY_CONFLICT` | `200`, `{"accepted":true/false}` (việc `ONLINE` luôn là `false`) |
| `POST /{id}/dispute` | Hai bên | `{"reason":"..."}` (10–1000 điểm mã Unicode sau khi chuẩn hóa khoảng trắng, loại ký tự điều khiển/ẩn/`U+FE0F`, phải có ít nhất một chữ cái hoặc chữ số) (`Idempotency-Key`). Đóng băng tiền và ghi đơn cho ADMIN trong cùng giao dịch | `200` (lý do sai `400 INVALID_REASON`, sai mã hợp đồng `404 CONTRACT_NOT_FOUND`, người làm chưa bắt đầu `409 TOO_EARLY`, trừ việc tại chỗ đã tới giờ hẹn) |

## Kiến trúc Hexagonal của module `contract`

`ContractController` → `TransactionalContract` (`@Transactional("businessTx")`) → `ContractService` (Java thuần) → `ContractStore` (port out) → `JdbcContract` (PostgreSQL `tb.*`)

| Thành phần trong `vn.edu.timebank.contract` | Trách nhiệm |
|---|---|
| `domain/Contract`, `DisputeReason`, `EvidenceFile` | Luật nghiệp vụ thuần Java: kiểm tra quyền hai bên, tính `autoReleaseAt` tách khỏi `submittedAt`, chuẩn hóa & kiểm tra lý do 10–1000 điểm mã Unicode có nội dung đọc được, kiểm tra tệp 1 byte – 1 MB |
| `application/port/in/ContractUseCase` | 7 ca sử dụng công khai và DTO `ContractDetail` |
| `application/port/out/ContractStore` | Hợp đồng lưu trữ & gọi hàm SQL, kể cả `releaseNextDue()` |
| `application/service/ContractService` | Điều phối nghiệp vụ độc lập với Spring và JDBC; xác thực đầu vào trước khi gọi tầng lưu trữ |
| `infrastructure/TransactionalContract` | Bọc giao dịch `businessTx` (`readOnly = true` cho `detail` và `downloadFile`) |
| `infrastructure/AutoReleaseJob` | Chạy định kỳ gọi `tb.release_due()` (tối đa 100 hợp đồng/lượt, mỗi hợp đồng chạy độc lập, hợp đồng hỏng thì ghi log ERROR kèm mã rồi làm tiếp hợp đồng sau). Bật/tắt qua `bootstrap/config/SchedulingConfig` (`timebank.scheduling.enabled`) |
| `adapter/in/web/ContractController` | Nhận HTTP, trích UUID từ JWT, gắn header tải tệp an toàn |
| `adapter/out/jdbc/JdbcContract` | Gọi `tb.progress`, `tb.open_dispute`, `tb.submit_file`, `tb.issue_otp`, `tb.use_otp`, `tb.release_due`, đọc `tb.contract_submission_time` để giữ `submittedAt` thật, và ánh xạ lỗi SQL sang `DomainException` |

## Quy tắc nghiệp vụ cốt lõi (khớp V22, V31, V32, V36, V37 và migration F14)

1. **Khung giờ bắt đầu:** Chỉ được `START` khi `starts_at <= now < ends_at`. Sớm hơn báo `TOO_EARLY`, quá giờ báo `SLOT_OVER`, mất lịch báo `SLOT_REQUIRED`.
2. **Bằng chứng bắt buộc:** Việc `ONLINE` bắt buộc có tệp trong `tb.evidence_file`; việc `OFFLINE` bắt buộc có xác nhận OTP trong `tb.otp_use`. Hàm `tb.has_evidence` kiểm tra cả lúc nộp lẫn lúc tự giải ngân. Hai loại không thay cho nhau: gửi khóa của lần nộp tệp tới `/otp/verify` vẫn nhận `accepted=false`, vì lệnh `SUBMIT` không chứng minh đã nhập OTP.
3. **Chống mất lượt OTP khi mạng chập chờn (H11):** Bảng `tb.otp_attempt` ghi nhận kết quả theo `(contract_id, worker_id, issue_id, request_id)` kèm mã băm SHA-256 của đầu vào (không lưu OTP dạng rõ). Gửi lại cùng mã sai với cùng `Idempotency-Key` trả lại kết quả cũ và không tăng `attempts`. Dùng lại khóa với mã khác báo `409 IDEMPOTENCY_CONFLICT`. Năm lượt sai độc lập với 5 khóa khác nhau vẫn khóa mã; mã hết hạn vẫn bị từ chối.
4. **Tách giờ nộp và hạn tự giải ngân:** View `tb.contract_submission_time` chỉ công bố `(contract_id, submitted_at)` cho `tb_backend`. Khi hợp đồng chuyển sang duyệt thủ công (`tb.can_auto_release = false`), API `GET /api/v1/contracts/{id}` vẫn giữ nguyên mốc nộp `submittedAt`, còn `autoReleaseAt` là `null` và hệ thống không tự trả tiền.
5. **Tự giải ngân sau 48 giờ:** `AutoReleaseJob` gọi `tb.release_due()` mỗi 60 giây. Chỉ tự giải ngân khi đủ 48 giờ, có bằng chứng thật và `tb.can_auto_release` đạt (bài nộp không sớm hơn giờ hẹn, không bị mất lịch).
6. **Chống tranh chấp rỗng & thống nhất đếm ký tự (H10, H12):** Cả `DisputeReason` (máy chủ) và `escrow.js` (giao diện) đều chuẩn hóa khoảng trắng (`\p{Z}`, `\t`, `\n`, `\r`, `U+0085`), loại ký tự điều khiển/ẩn/variation selector (`\p{Cc}`, `\p{Cf}`, `U+FE00–U+FE0F`, `U+3164`...), yêu cầu có ít nhất một chữ cái hoặc chữ số (`\p{L}` / `\p{N}`), giữ nguyên dấu tiếng Việt và đếm độ dài theo điểm mã Unicode (`codePointCount` / `Array.from(text).length`, khớp `length()` của PostgreSQL).
7. **Thông báo hai chiều:** Trigger `tb.notify_escrow` (V37, viết lại ở V48) tự ghi thông báo vào `tb.notification` khi ký quỹ, bắt đầu, hủy, hoàn tiền, nộp kết quả, đóng băng tranh chấp và tự giải ngân.
8. **Tương tác với F13:** Ký quỹ (`POST /api/v1/escrows`), duyệt giải ngân, hoàn tiền và hủy kèo nằm ở module `escrow` (xem [escrow.md](escrow.md)).
9. **Số dư trên trang ví:** Người thuê duyệt ở máy khác thì người làm chỉ cần đổi tab trong **Kí quỹ & Ví**. Tab lịch sử tải lại số dư và sao kê, tab hợp đồng tải lại thêm danh sách, nên số dư, tổng đã kiếm và trạng thái luôn khớp nhau.

## Xác nhận đầu buổi và cuối buổi tại chỗ

1. Trong **Kí quỹ & Ví**, người thuê chọn **Tạo mã Check-in** khi đến giờ. Người làm mở đúng hợp đồng, chọn **Check-in**, quét QR hoặc nhập 6 số rồi bấm xác nhận. HELD chuyển thành STARTED. Lệnh /start cho việc tại chỗ bị từ chối với CHECK_IN_REQUIRED.
2. Khi hoàn thành, người thuê chọn **Tạo mã Check-out**. Người làm chọn **Check-out** rồi xác nhận bằng mã mới. Chỉ lúc này máy chủ ghi tb.otp_use, chuyển sang SUBMITTED và ghi submitted_at. Điều kiện duyệt, tranh chấp và tự giải ngân 48 giờ giữ nguyên.
3. Mỗi mã dùng trong 10 phút, tối đa 5 lần sai. Cấp lại vô hiệu mã trước. Đổi mã hoặc đổi mốc phải tạo Idempotency-Key mới. V40 giữ mã nghiệm thu đã cấp trước khi nâng cấp và không tạo biên nhận đầu buổi giả cho hợp đồng đang làm.
4. QR chứa TB1|contractId|check-in hoặc check-out|OTP. Trình duyệt xử lý ảnh tại chỗ bằng jsQR 1.4.0 (Apache-2.0, xem assets/jsQR-LICENSE.txt). Camera cần HTTPS hoặc localhost. Có thể chọn ảnh tối đa 20 MB, ảnh chỉ đọc tại máy. Chỉ gửi OTP sau khi người làm xác nhận. Mã có thể chia sẻ nên không chứng minh vị trí GPS.
5. Đóng hộp thoại hoặc làm mới tab để đọc lại trạng thái bên kia. Bảng tb.otp_attempt lưu phase, worker_id, issue_id, request_id, tried_at và kết quả. Chỉ các lần accepted=true là biên nhận. Không cấp quyền đọc bảng nội bộ cho ứng dụng và chatbot.
6. Người thuê không đưa mã Check-in thì từ giờ hẹn, người làm bấm **Mở tranh chấp**. Tiền đóng băng chờ ADMIN và người thuê không tự hủy để lấy lại được. Trước giờ hẹn thì chưa có nút này và máy chủ trả `409 TOO_EARLY`, vì hai bên vẫn rút ra được mà không ai bị phạt. Việc trực tuyến thì người làm tự bấm **Bắt đầu** được, nên chưa bắt đầu là luôn nhận `409 TOO_EARLY`, không đóng băng được tiền của người thuê.
7. Cứ để màn hình mở từ trước. Tới giờ hẹn và khi hết khung giờ, danh sách tự tải lại theo giờ máy chủ nên nút bấm luôn đúng, nội dung đang nhập vẫn còn.

## Kiểm thử

- Unit test Java thuần (không cần PostgreSQL): `ContractServiceTest` (6 ca, `powershell.exe -NoProfile -File .\build.ps1`).
- Kiểm thử kiến trúc: `HexagonalArchitectureTest`.
- Kiểm thử tích hợp HTTP + PostgreSQL 17 tạm: `ContractHttpTest` (8 ca, có lý do tranh chấp vô hình, giờ nộp khi duyệt tay, gửi lại OTP và khóa của lần nộp tệp) và `EscrowHttpTest` (`powershell.exe -NoProfile -File .\tools\identity.ps1`).
- Kiểm thử SQL: `tests/contract.sql` cùng `accept`, `review`, `slot`, `v37`, đều do `tools/identity.ps1` tự chạy.
- Kiểm thử giao diện: `tests/contract-ui.cjs` (`node --test tests/*.cjs`), và `frontend/contract-check.cjs`, `frontend/visit-check.cjs` trên Chrome khi chạy `tools/identity.ps1 -WithBrowser`.
