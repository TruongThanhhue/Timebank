# F03 · Đàm phán và thương lượng qua chat

## Nhớ trong một câu

**Một đơn ứng tuyển là một phòng chat. Trong phòng, hai bên nhắn tin, gửi đề xuất (giờ bắt đầu + số giờ + TimeCoin), và bên kia chấp nhận.**

Có 5 thao tác chính và 2 thao tác gửi hồ sơ, ứng với 7 hàm trong `ChatUseCase`:

| Hàm | HTTP (tiền tố `/api/v1/negotiations`) | Ý nghĩa |
|---|---|---|
| `rooms` | GET `/?before=…` | Các phòng của tôi, mỗi trang 100, `before` là mã phòng cuối của trang trước, kèm giá và số giờ đã chốt, `canOffer` cho biết còn đề xuất được không |
| `history` | GET `/{roomId}/messages` | 200 tin gần nhất và đề xuất đang chờ |
| `send` | POST `/{roomId}/messages` `{"text":"Chào bạn"}` | Nhắn tin |
| `offer` | POST `/{roomId}/offers` `{"hours":2,"price":30,"startsAt":"2026-12-27T02:30:00Z"}` | Đề xuất hoặc phản đề xuất |
| `accept` | POST `/{roomId}/offers/{offerId}/accept` | Chốt |
| `sendProfile` | POST `/{roomId}/profile` | Gửi kỹ năng, điểm uy tín, số việc đã làm và CV của tôi thành một tin nhắn |
| `cv` | GET `/{roomId}/cv/{senderId}` | Tải CV của người **đã gửi hồ sơ vào phòng này** |

Thao tác ghi thành công trả 204. `roomId` chính là `tb.job_submission.id` của F12.

## Đường đi của một yêu cầu

`ChatController` → `TransactionalChat` (mở giao dịch) → `ChatService` (nghiệp vụ) → `ChatStore` (interface) → `JdbcChatStore` (SQL) → bảng `tb.negotiation_message`

| File trong `negotiation/` | Chỉ cần nhớ |
|---|---|
| `domain/Offer` | Hai luật: `check` khi gửi đề xuất, `checkAccept` khi chấp nhận |
| `application/port/in/ChatUseCase` | 7 hàm cho bên ngoài gọi |
| `application/port/out/ChatStore` | Những gì service cần từ database, kèm `Room` (hai bên, còn mở, còn đổi giá) |
| `application/service/ChatService` | Ghép các bước nghiệp vụ |
| `infrastructure/TransactionalChat` | Bọc service trong `@Transactional` |
| `adapter/in/web/ChatController` | HTTP, lấy người gửi từ JWT |
| `adapter/out/jdbc/JdbcChatStore` | Câu lệnh SQL |

## Cách nhớ để viết tay

Học `Offer` rồi `ChatService`, khoảng 70 dòng. Các file còn lại chỉ chuyển tiếp.

**Đọc phòng (`history`):** `enter` rồi lấy tin. **Ghi:** `write` rồi làm việc của mình.

```
enter = có phòng? → tôi là một trong hai bên?
write = KHÓA → enter → phòng còn mở? → (nếu đụng tới giá) giá còn đổi được?

limit = 60 giây qua tôi đã gửi 20 tin ở phòng này? → 429

send   = write → limit → kiểm tra chữ  → add
offer  = Offer.check → write → limit   → close("PENDING")  → add
accept = write → offer.checkAccept → hai bên rảnh? → close("ACCEPTED") → accept
```

Viết tay `send` thì dùng `body.isBlank()` là đủ ý. Bản thật thay bằng mẫu `INVISIBLE` để chặn thêm ký tự ẩn.

`offer` và `accept` cùng một nhịp: **đóng cái cũ, rồi ghi cái mới**.

## Quy tắc nghiệp vụ

1. Mọi thao tác ghi đi qua `write`: **khóa phòng → đúng người → phòng còn mở**. Đơn bị từ chối hoặc rút thì chỉ còn đọc được.
2. Phản đề xuất là một đề xuất **mới**. Đề xuất cũ chuyển từ PENDING sang COUNTERED, không bị sửa giá.
3. Chỉ chấp nhận được khi đề xuất **của người kia**, còn **PENDING**, **chưa quá 24 giờ**, giờ bắt đầu chưa qua và cả hai đang rảnh giờ đó.
4. Đã chốt (ACCEPTED) mà chưa ký quỹ thì vẫn chốt lại được, ví dụ khi một bên bận giờ đó. Thỏa thuận cũ giữ hiệu lực tới khi bên kia chấp nhận bản mới. Ký quỹ rồi thì khóa hẳn.
5. Mỗi người gửi tối đa 20 tin một phút trong một phòng, tính cả đề xuất. Quá thì trả 429 `CHAT_LIMIT`. Đổi con số ở `ChatService.PER_MINUTE`.
6. **CV chỉ gửi khi người viết chủ động bấm.** Phòng chưa nhận tin **Gửi CV và kỹ năng** thì đối tác gọi API cũng nhận 404 `CV_NOT_FOUND`. View `tb.sent_cv` giữ luật này. Gỡ CV thì các phòng cũ cũng không tải được nữa, thay CV thì phòng cũ tải được bản mới.
7. Tin chỉ có khoảng trắng hoặc ký tự ẩn (như U+200B, U+3164) bị từ chối với 400 `INVALID_TEXT`.

**So với UML 03:** UML ghi không chốt lại cùng bài. Quy tắc đang dùng: mỗi bài chỉ có **một hợp đồng**. Trước khi ký quỹ, hai bên được điều chỉnh, lần nào cũng phải được bên kia chấp nhận và được lưu thành một phiên bản trong `tb.agreement`.

```mermaid
stateDiagram-v2
  [*] --> PENDING: offer
  PENDING --> COUNTERED: có đề xuất mới
  PENDING --> ACCEPTED: bên kia accept
  ACCEPTED --> COUNTERED: chốt lại trước ký quỹ
```

## Câu gợi ý khi mở phòng

Trên ô soạn có các nút điền sẵn câu, người dùng sửa rồi mới gửi. Bấm hai lần không lặp câu.

| Người làm | Người thuê |
|---|---|
| Hỏi chi tiết công việc | Hỏi kinh nghiệm |
| Thương lượng giá, có sẵn giá đăng của tin | Hỏi thời gian |
| **Gửi CV và kỹ năng**: gửi kèm một tin tóm tắt hồ sơ, có nút **Xem hồ sơ** và **Tải CV** | Thương lượng giá |

`sendProfile` đi đúng nhịp của `send`: `write → limit → đọc tóm tắt từ tb.member_resume → addProfile`. Nội dung do máy chủ ghép nên không ai tự nhận kỹ năng đã xác minh được. Hồ sơ chưa có kỹ năng lẫn CV thì trả 409 `EMPTY_PROFILE`.

## Câu hỏi vấn đáp thường gặp

**Vì sao chỉ có một bảng?** Phòng chat đã có sẵn là đơn ứng tuyển. Đề xuất là một tin nhắn có thêm `hours`, `price`, `status`. `CHECK (num_nulls(...) IN (0,3))` bảo đảm ba cột này cùng có hoặc cùng trống. Cột `starts_at` là giờ bắt đầu, trống ở tin nhắn thường.

**Hai người bấm cùng lúc, một người chốt và một người đổi giá thì sao?** `lock` dùng `SELECT ... FOR UPDATE`. Người đến sau phải chờ, rồi đọc trạng thái mới và nhận lỗi 409. Database còn có hai unique index: mỗi phòng tối đa một PENDING và một ACCEPTED.

**Vì sao khóa và đọc là hai câu SQL, không gộp làm một?** Khi phải chờ khóa, câu SQL đang chờ vẫn thấy `job.open` của lúc nó bắt đầu, tức là trước khi ký quỹ xong. Gộp lại thì vẫn đổi được giá của tin đã ký quỹ. Bài thử `offerDuringAnOpenHoldIsRefused` bắt lỗi này.

**Vì sao `TransactionalChat` viết lại đủ các hàm, không `extends ChatService` cho ngắn?** `@Transactional` đặt trên lớp con không áp dụng cho hàm thừa kế từ lớp cha. Viết như vậy vẫn chạy nhưng không có giao dịch nào được mở.

**Vì sao cần `@Transactional`?** `offer` ghi hai lần: đóng đề xuất cũ và thêm đề xuất mới. Nếu lần hai lỗi thì lần một được hoàn tác. Khóa `FOR UPDATE` cũng chỉ giữ đến hết giao dịch.

**Gửi 100 yêu cầu cùng lúc có vượt được giới hạn 20 tin không?** Không. `limit` đếm sau khi `write` đã khóa phòng, nên các yêu cầu xếp hàng và mỗi yêu cầu đều thấy tin của yêu cầu trước. Đếm trước khi khóa thì cả 100 cùng thấy số cũ và cùng lọt. Bài thử `spamStopsAtTwentyEvenInParallel` bắt lỗi này.

**Người lạ có đọc được chat không?** Không. `enter` trả 403. Người gửi lấy từ JWT nên không giả mạo được bằng JSON.

**Chống SQL injection và XSS thế nào?** SQL dùng tham số `?`. Giao diện dùng `textContent` nên thẻ HTML chỉ hiện thành chữ.

**Vì sao có interface `ChatStore`?** Service phụ thuộc interface, không phụ thuộc JDBC (chữ D trong SOLID). Đổi database chỉ cần viết lớp mới. `ChatServiceTest` dùng đúng điểm này: thay bằng kho giả trong bộ nhớ, thử được nghiệp vụ mà không cần PostgreSQL.

**Vì sao trả `List<Map<String, Object>>` mà không tạo record?** Hai hàm đọc chỉ chuyển dữ liệu ra JSON, không tính toán gì. Tên sau `AS` trong SQL là tên trường JSON. Đổi lại, trình biên dịch không bắt được lỗi gõ sai tên trường, nên `ChatHttpTest` kiểm tra việc đó.

**`record` là gì?** Lớp dữ liệu bất biến. Java tự sinh constructor, hàm đọc, `equals`, `hashCode` và `toString`.

**Đang đổi phòng mà mất mạng thì tin gửi đi đâu?** Màn hình chỉ chuyển phòng khi đã tải xong phòng mới. Tải lỗi thì ở nguyên phòng cũ, nên tiêu đề luôn trùng nơi nhận. Bản nháp giữ riêng cho từng phòng.

**Tin nhắn mới hiện ra bằng cách nào?** Trang gọi lại API mỗi 3 giây (polling). Cách này ngắn và đủ cho demo. WebSocket nhanh hơn nhưng cần thêm thư viện và cấu hình xác thực, có thể làm cùng F15.

## Giới hạn hiện tại

- Khi hai bên chốt, F03 chỉ lưu thỏa thuận. Người thuê bấm **Ký quỹ** ở F13 để khóa TimeCoin. Ký quỹ xong thì không đổi giá được nữa.
- Từ V28, `tb.hold` ký quỹ theo giá trong đề xuất ACCEPTED. Xem [F13](escrow.md).
- Đề xuất có giờ bắt đầu, giờ kết thúc bằng bắt đầu cộng số giờ. Từ V49, bấm **Chấp nhận** thì `tb.can_agree` khóa lịch hai người rồi kiểm tra: một trong hai đang bận thì trả 409 `SLOT_TAKEN`, còn rảnh thì giờ đó tự thành [giờ bận](scheduling.md) của cả hai. Ký quỹ vẫn kiểm tra lại lần nữa.

## Demo bằng hai tài khoản

1. Mở hai trình duyệt riêng. A đăng tin ở **Việc làm**, B ứng tuyển.
2. Cả hai mở **Tin nhắn** và chọn phòng. A nhắn tin rồi gửi đề xuất ngày mai 9:00, 2 giờ, 30 TimeCoin.
3. B gửi lại 3 giờ, 45 TimeCoin. Đề xuất cũ hiện “Đã có đề xuất mới”.
4. A bấm **Chấp nhận**. Cả hai thấy “Hai bên đã chốt”.
