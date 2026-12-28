# F13 · Ký quỹ, hoàn tiền, thấu chi và phạt hủy kèo

## Nhớ trong một câu

**Người thuê khóa TimeCoin vào ví ký quỹ và giữ lịch hai bên cùng lúc, xong việc thì trả người làm, hủy giữa chừng thì hoàn tiền và trừ phạt theo tiến độ.**

Có 5 thao tác, ứng với 5 hàm trong `EscrowUseCase`:

| Hàm | HTTP (tiền tố `/api/v1/escrows`) | Ai bấm | Ý nghĩa |
|---|---|---|---|
| `list` | GET `/?before=…&state=…` | Cả hai | Các khoản ký quỹ của tôi, mỗi trang 100. Màn hình luôn đưa khoản chờ duyệt lên đầu. `actions` là những việc làm được ngay lúc đó, `now` là giờ máy chủ |
| `hold` | POST `/` `{"submissionId":"…","termsHash":"408851cb…"}` | Người thuê | Khóa tiền và giữ lịch |
| `release` | POST `/{id}/release` | Người thuê | Duyệt và trả người làm |
| `refund` | POST `/{id}/refund` | Người làm | Trả lại hết, chỉ khi chưa bắt đầu |
| `cancel` | POST `/{id}/cancel` `{"penalty":4}` | Cả hai | Hủy, chịu phạt |

Mọi POST cần header `Idempotency-Key` là một UUID. `{id}` là mã hợp đồng.

## Trạng thái

```mermaid
stateDiagram-v2
  [*] --> READY: F12 chọn người
  READY --> HELD: hold
  HELD --> STARTED: F14 bắt đầu, trong khung giờ đã chốt
  STARTED --> SUBMITTED: F14 nộp kết quả
  SUBMITTED --> RELEASED: release hoặc sau 48 giờ
  HELD --> REFUNDED: refund
  HELD --> CANCELLED: cancel, phạt 0%
  HELD --> FROZEN: việc tại chỗ, tới giờ mà không được đưa mã Check-in
  STARTED --> CANCELLED: người làm cancel, phạt 10%
  STARTED --> FROZEN: người thuê mở tranh chấp
  SUBMITTED --> CANCELLED: người làm cancel, phạt 30%
```

## Đường đi của một yêu cầu

`EscrowController` → `TransactionalEscrow` (mở giao dịch) → `EscrowService` (đúng người chưa) → `EscrowStore` (interface) → `JdbcEscrowStore` → hàm SQL `tb.hold` hoặc `tb.finish`

| File trong `escrow/` | Chỉ cần nhớ |
|---|---|
| `domain/CancellationPolicy` | Công thức phạt: giá × bps / 10.000 |
| `domain/Escrow` | Ai là người thuê, mỗi bên được bấm nút nào |
| `domain/EscrowState` | 10 trạng thái, `CLOSED` là tin đóng trước khi ký quỹ |
| `application/service/EscrowService` | Ghép các bước |
| `adapter/out/jdbc/JdbcEscrowStore` | Gọi hàm SQL, đổi mã lỗi thành câu tiếng Việt |

Nên học theo thứ tự: `CancellationPolicy` → `Escrow` → `EscrowService`.

## Phần F14 mà màn hình ký quỹ dùng

Quy tắc nghiệm thu, mã lỗi và cách làm nằm ở [contract.md](contract.md).

| HTTP (tiền tố `/api/v1/contracts/{id}`) | Ai bấm | Ý nghĩa |
|---|---|---|
| GET | Cả hai | Chi tiết hợp đồng, giờ nộp và giờ tự giải ngân |
| POST `/start` | Người làm | Bắt đầu việc trực tuyến, sớm hơn giờ đã chốt thì báo `TOO_EARLY` |
| POST `/file` | Người làm | Nộp tệp tối đa 1 MB, chỉ cho việc trực tuyến |
| POST `/check-in/otp` và `/check-in/otp/verify` | Người thuê cấp mã, người làm xác nhận | Bắt đầu việc tại chỗ bằng QR hoặc OTP |
| POST `/check-out/otp` và `/check-out/otp/verify` | Người thuê cấp mã mới, người làm xác nhận | Nộp việc tại chỗ bằng QR hoặc OTP |
| GET `/file` | Cả hai | Xem kết quả |
| POST `/dispute` `{"reason":"…"}` | Cả hai | Đóng băng tiền và báo ADMIN cùng lúc |

## Luật chốt ở V37

| Luật | Vì sao |
|---|---|
| Chỉ bắt đầu trong khung giờ đã chốt. Sớm báo `TOO_EARLY`, qua giờ báo `SLOT_OVER` | Qua giờ mà chưa bắt đầu thì người làm trả lại tiền hoặc người thuê hủy, không ai bị phạt |
| Đã bắt đầu thì **người thuê không tự hủy**, phải duyệt hoặc mở tranh chấp. Người làm vẫn hủy được, chịu phạt 10% | Trước đây người thuê có thể giữ mã OTP rồi hủy, người làm xong việc 50 chỉ nhận 5 |
| Có kết quả nộp, tranh chấp và tự giải ngân thì hai bên nhận thông báo (`GET /api/v1/me/notifications`) | Người thuê biết hạn 48 giờ, không bị trả tiền mà không hay. Người làm biết bài đã tới nơi và khi nào có tiền |
| Không tự giải ngân khi bài nộp sớm hơn giờ hẹn, hoặc điều khoản có giờ mà mất lịch (`tb.can_auto_release`) | Dữ liệu cũ hoặc hỏng thì chờ người thuê duyệt |
| F04 không cho thêm giờ bận trùng ca đã ký quỹ (`tb.contract_busy`) | Lịch hai chiều khớp nhau |

## Quy tắc tiền

1. **Giá ký quỹ** lấy từ `tb.agreed_price`, là giá đã chốt trong chat F03. Phải chốt kèm giờ bắt đầu thì mới ký quỹ được, kể cả khi giữ nguyên giá đăng.
2. **Thấu chi khi thuê** (`tb.hiring_limit`): xong 3 việc cho 3 người thuê khác nhau mới được nợ, tối đa bằng số coin đã kiếm và không quá 100. Ví đang âm thì không được thuê tiếp.
3. **Phí** 4% chỉ thu khi giải ngân. Ví dụ 50 TimeCoin: người làm nhận 48, quỹ nhận 2.
4. **Phạt** trả cho bên bị hủy. Người thuê bị trừ từ tiền ký quỹ. Người làm bị trừ thẳng vào ví, **được âm tới -100**, kể cả khi chưa được nợ để thuê. Chưa xác minh email thì chỉ bị thu phần đang có trong ví (V42), nếu không ai cũng in được coin: lập tài khoản phụ, nhận việc của chính mình rồi hủy để tiền phạt chảy về. Phần vượt quá -100 không thu, màn hình ghi rõ "Mức phạt 5 • Đã thu 2 • Phần không thu 3".
5. **Trả nợ**: ví âm vẫn được nhận việc, tiền công tự cộng vào nên nợ tự giảm. Không có nạp xu.
6. Phí và phạt làm tròn xuống. Các tỷ lệ nằm ở bảng `tb.fee_policy`.

## Câu hỏi vấn đáp thường gặp

**Bút toán kép ở đâu?** Mỗi dòng `tb.transfer` có ví bị trừ và ví được cộng cùng một số tiền, nên tổng luôn bằng 0. F06 đọc chính các dòng này để làm sao kê.

**Mất mạng giữa chừng thì sao?** Màn hình giữ nguyên `Idempotency-Key`. Bấm **Xác nhận** lại thì nhận kết quả cũ, không làm hai lần. Cùng khóa mà đổi tệp hoặc lý do thì báo `IDEMPOTENCY_CONFLICT`.

**Bấm hai lần có mất tiền hai lần không?** Không. Cùng `Idempotency-Key` thì database trả lại kết quả cũ. `tb.hold` khóa theo mã này trước tiên, nên yêu cầu thứ hai chờ yêu cầu đầu xong rồi mới hỏi "đã làm chưa". Khác key thì lần hai gặp lỗi `ALREADY_HELD` hoặc `ALREADY_SETTLED`.

**Người làm bấm Bắt đầu đúng lúc người thuê bấm Hủy thì sao?** Ai khóa được dòng `tb.escrow` trước thì thắng, người kia chờ rồi đọc trạng thái mới. Người làm trước thì lệnh hủy nhận `CANCEL_REQUIRES_DISPUTE`. Người thuê trước thì hợp đồng đã hủy, lệnh bắt đầu bị từ chối. `tb.finish` phải **khóa theo mã hợp đồng rồi mới đọc trạng thái**. Nếu viết `WHERE ... state='STARTED' FOR UPDATE`, lúc lệnh bắt đầu chưa commit thì câu này vẫn thấy `HELD`, không khớp nên bỏ qua dòng đó, không chờ gì cả, và lệnh hủy lọt qua. Hai bài thử `employerCancelCannotSlipPastAStartInProgress` và `startCannotSlipPastACancelInProgress` kiểm tra cả hai thứ tự.

**Vì sao `cancel` phải gửi `penalty`?** Đó là mức phạt người dùng nhìn thấy. Nếu người làm vừa bắt đầu và phạt tăng từ 0 lên 4, service ném `PENALTY_CHANGED`, `@Transactional` hoàn tác, chưa ai mất tiền.

**Điều khoản được giữ thế nào?** Khi hai bên chốt trong chat, `tb.sign_terms` chụp việc, mô tả, giờ bắt đầu, giờ kết thúc, giá vào bảng `tb.agreement` kèm mã băm SHA-256. Bảng này không sửa, không xóa được. Đổi một chữ thì mã băm khác hẳn, nên **mã băm chính là số phiên bản**. Hợp đồng lưu mã đó ở `contract.terms_hash`. Chốt lại thì thêm một phiên bản mới, bản mới nhất có hiệu lực.

**Vì sao `hold` phải gửi `termsHash`?** Cùng lý do với phạt: đó là phiên bản người thuê đã thấy. Nếu hai bên vừa chốt điều khoản khác, `tb.hold` báo `TERMS_CHANGED` và hoàn tác. Kiểm tra nằm trong SQL vì việc chuyên môn đi bằng kết nối ký riêng của F11, `@Transactional` của F13 không hoàn tác được kết nối đó.

**Giữ lịch thế nào?** `tb.hold` làm ba việc trong một giao dịch: tạo hợp đồng, trừ tiền, ghi khung giờ vào `tb.job_schedule`. `tb.is_busy` kiểm tra cả hai người với ba nguồn: hợp đồng đang mở, lịch hẹn F04 đã xác nhận, giờ tự đánh dấu bận. Bận thì báo `SLOT_TAKEN`, và cả ba việc cùng được hoàn tác. Hai khung nối tiếp nhau thì không tính là trùng.

**Hai người cùng ký quỹ một người làm, trùng giờ thì sao?** `tb.scheduling_lock` khóa lịch của cả hai bên nên lệnh thứ hai phải chờ, rồi thấy lịch vừa giữ và nhận `SLOT_TAKEN`. F04 dùng chung khóa này. Hủy, hoàn tiền hay làm xong thì `closed_at` có giá trị và lịch tự trống lại.

**Vì sao không cho bắt đầu trước giờ hẹn?** Bắt đầu là lúc hủy kèo bị phạt, và nộp bài là lúc đếm 48 giờ. Cho bắt đầu sớm thì người thuê có thể bị phạt hoặc bị tự giải ngân trước cả giờ hẹn. Muốn làm sớm hơn thì hai bên chốt lại giờ trước khi ký quỹ.

**Nộp khống rồi chờ 48 giờ để lấy tiền được không?** Không. `tb.has_evidence` đòi tệp thật (việc trực tuyến) hoặc OTP đã dùng (việc tại chỗ). Cả lúc nộp và lúc tự giải ngân đều hỏi hàm này. OTP chỉ cấp khi việc tại chỗ đang làm, dùng 10 phút, sai 5 lần là hỏng. Nội dung tệp tốt hay xấu thì người thuê tự xem và mở tranh chấp trong 48 giờ.

**Người làm ví 0 mà hủy kèo thì sao?** Việc 50, phạt 5: ví thành -5, người thuê được cộng 5. Người làm không thuê ai được cho tới khi làm việc trả hết nợ. Một dòng SQL trong `tb.settle` quyết định việc này: thu `least(due, balance + credit_limit)`, với `credit_limit` tính là 0 khi chưa xác minh email.

**Có người tiêu hết rồi bỏ tài khoản, lập tài khoản mới thì sao?** Không ngăn được việc bỏ đi, nhưng giới hạn được thiệt hại bằng 3 luật ở V30:

1. Phải làm việc mới được nợ, và chỉ nợ trong mức đã kiếm.
2. 50 coin chào mừng chỉ tặng sau khi xác minh email, mỗi hộp thư một lần (`tb.welcome` có khóa chính là hộp thư).
3. Còn nợ hoặc còn ký quỹ thì không hủy được. Hủy rồi quay lại thì mở đúng tài khoản cũ.

Tài khoản mới bỏ đi chỉ làm hệ thống thiệt tối đa 50 coin, trước đây là 150. Người có nhiều email thật vẫn nhận được 50 coin cho mỗi email, chưa chặn được.

**Vì sao tính tiền trong SQL mà không trong Java?** Hàm SQL khóa ví bằng `FOR UPDATE` rồi mới kiểm tra số dư. Tài khoản ứng dụng cũng không có quyền sửa bảng ví, nên code Java lỗi cũng không làm sai số dư.

**Java còn làm gì?** Kiểm tra đúng người, tính mức phạt để hiển thị, quyết định nút nào hiện ra và đổi lỗi thành thông báo.

**Việc chuyên môn khác gì?** `hold` đi qua `VerifiedJobs` của F11 để kiểm tra lại chứng thực ngay trước khi giữ tiền.

## Demo bằng hai tài khoản

1. A bấm **Gửi email xác minh** trong **Cài đặt** và mở liên kết để nhận 50 coin (bản demo in liên kết ra cửa sổ chạy ứng dụng). A đăng tin 30 TimeCoin ở **Việc làm**. B ứng tuyển.
2. Ở **Tin nhắn**, B chọn giờ bắt đầu (demo thì chọn cách hiện tại khoảng 5 phút) và đề xuất 45, A chấp nhận.
3. Ở **Việc làm**, A chọn B. Vào **Kí quỹ & Ví**, bấm **Ký quỹ**. Ví A còn 5.
4. Chờ tới giờ hẹn thì nút **Bắt đầu làm** tự hiện (đừng tải lại trang, vì phải đăng nhập lại). B bấm nút đó, rồi bấm **Hủy kèo** để xem mức phạt 4 và bấm **Thôi**. A không tự hủy được nữa, chỉ còn **Mở tranh chấp**.
5. B **Nộp kết quả**. A mở lại **Kí quỹ & Ví**, bấm **Xem kết quả**, bấm **Duyệt & giải ngân**. B nhận 44, phí là 1.
