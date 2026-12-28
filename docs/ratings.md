# F07 · Đánh giá và điểm uy tín

## Nhớ trong một câu

**Hợp đồng xong thì hai bên đánh giá nhau, mỗi bên một lần trong 14 ngày. Đánh giá được giấu tới khi cả hai đã gửi hoặc hết hạn. Điểm uy tín là trung bình số sao, tính riêng khi làm và khi thuê, mỗi người đánh giá chỉ có một phiếu.**

| Hàm trong `RatingUseCase` | HTTP (tiền tố `/api/v1`) | Ý nghĩa |
|---|---|---|
| `rate` | POST `/contracts/{id}/rating` `{"stars":5,"tags":["Đúng giờ"],"comment":"…"}` | Gửi đánh giá, trả 204 |
| `waiting` | GET `/me/ratings/waiting` | Hợp đồng đã xong, còn hạn, tôi chưa đánh giá |
| `sent` | GET `/me/ratings/sent?page=0` | Đánh giá tôi đã gửi, `visible` cho biết đối tác thấy chưa |
| `received` | GET `/me/ratings/received?page=0` | Đánh giá về tôi, chỉ gồm những cái đã hiện |
| `reputation` | GET `/members/{id}/reputation` | Điểm theo từng vai, ví dụ `[{"role":"WORKER","ratings":3,"stars":4.67}]` |
| `about` | GET `/members/{id}/ratings?page=0` | Nhận xét về một người, không có tên người viết và tên việc |
| `given` | GET `/members/{id}/ratings/given?page=0` | Người này đã đánh giá người khác thế nào, không có tên người được đánh giá và tên việc |
| `hide` | PUT `/admin/ratings/{id}/hidden` `{"hidden":true}` | ADMIN ẩn hoặc hiện lại lời nhận xét |

`role` luôn là vai của người **được** đánh giá: `WORKER` là người làm, `EMPLOYER` là người thuê. Danh sách có trang trả tối đa 21 dòng: màn hình vẽ 20, dòng dư cho biết còn trang sau. Khi đọc, `tags` là một chuỗi, các mục cách nhau bằng dấu phẩy.

## Một đánh giá đi qua những đâu

```mermaid
stateDiagram-v2
  state "Chờ đánh giá" as wait
  state "Đã gửi, đang giấu" as hidden
  state "Đã hiện, tính vào điểm" as shown
  [*] --> wait: hợp đồng giải ngân hoặc phân xử xong
  wait --> hidden: tôi gửi trước
  wait --> shown: tôi gửi sau đối tác
  hidden --> shown: đối tác gửi, hoặc hết 14 ngày
  wait --> [*]: hết 14 ngày, không gửi được nữa
```

`RatingController` → `TransactionalRating` (mở giao dịch) → `RatingService` → `RatingRepository` (interface) → `JdbcRatingRepository` → `tb.rate` khi gửi, `tb.rating_board` và `tb.reputation` khi đọc

| File | Chỉ cần nhớ |
|---|---|
| `trust/domain/Rating` | Một đánh giá hợp lệ là gì: 1–5 sao, điểm nổi bật trong danh sách, nhận xét 10–500 ký tự |
| `trust/application/service/RatingService` | Tạo `Rating` rồi lưu, đổi số trang thành vị trí |
| `trust/adapter/out/jdbc/JdbcRatingRepository` | Gọi SQL, đổi mã lỗi thành câu tiếng Việt |
| `V46__rating_reputation.sql` | Mọi luật còn lại: ai được gửi, tới khi nào, khi nào hiện, tính điểm ra sao |
| `static/ratings.js` | Tab **Đánh giá** trong hồ sơ của mình, phần đánh giá trong hồ sơ người khác, danh sách chờ cho trang **Kí quỹ & Ví** |

View `tb.rating_board` là chỗ quan trọng nhất. Nó biến mỗi hợp đồng đã xong thành **hai dòng**, mỗi chiều một dòng, kèm `due` (hạn gửi) và `visible` (đã hiện chưa). Gửi, đọc và tính điểm đều đi qua view này nên không chỗ nào hiểu luật khác chỗ nào.

## Quy tắc

1. Chỉ hai bên của hợp đồng, và chỉ khi khoản ký quỹ đã `RELEASED` hoặc `RESOLVED`. Hợp đồng hủy hay trả lại thì chưa có gì để đánh giá.
2. Mỗi bên một lần cho mỗi hợp đồng, trong 14 ngày từ lúc hợp đồng kết thúc. Không sửa, không xóa.
3. **Giấu tới khi cả hai đã gửi hoặc hết 14 ngày.** Đối tác chỉ được báo là đã có đánh giá, không biết số sao. Nhờ vậy không ai chờ xem điểm rồi mới trả đũa.
4. Điểm khi làm và khi thuê tính riêng. Làm giỏi không có nghĩa là thuê tử tế.
5. **Mỗi người đánh giá có một phiếu cho mỗi vai, là lần mới nhất.** Hai tài khoản thuê nhau 100 lần vẫn chỉ là một phiếu.
6. Nhận xét công khai không có tên người viết và tên việc, chỉ có vai, kỹ năng và thời gian. Mục **Đã đánh giá người khác** (V50) cũng vậy: có tên người được đánh giá là suy ra được ai đã viết đánh giá nào. Từ V50 hồ sơ có thêm danh sách [việc đã làm](profile.md), nên người để ý ngày và kỹ năng vẫn có thể đoán ra. Cần ẩn hẳn thì bỏ kỹ năng và giờ khỏi hai danh sách này.
7. ADMIN chỉ ẩn được **chữ**, số sao vẫn tính. Đánh giá do mình viết hoặc viết về mình thì không ẩn được.
8. Tài khoản đã hủy thì điểm, nhận xét và các đánh giá đã viết không còn công khai. Phiếu họ đã cho người khác vẫn tính.

9. Bị ADMIN phạt trừ sao (V49, [tố cáo](disputes.md) và [cảnh báo gian lận](notifications.md)) thì điểm ở cả hai vai giảm đúng số đó, thấp nhất là 1. Số phiếu và nhận xét không đổi.

[F02](matching.md) xét chủ tin bằng điểm khi thuê, xét người làm bằng điểm khi làm.

## Mã lỗi

| Mã | HTTP | Khi nào |
|---|---|---|
| `RATING_NOT_ALLOWED` | 409 | Hợp đồng chưa xong, không có, hoặc không phải của mình |
| `RATING_CLOSED` | 409 | Quá 14 ngày |
| `ALREADY_RATED` | 409 | Đã gửi rồi |
| `INVALID_STARS`, `INVALID_TAG`, `INVALID_COMMENT`, `INVALID_PAGE` | 400 | Dữ liệu sai |
| `RATING_NOT_FOUND` | 404 | ADMIN ẩn một đánh giá không có, hoặc liên quan tới chính mình |

## Khớp với UML 06

| Trong UML | Trong code |
|---|---|
| `Review(contractId, authorId, stars)` | `Rating` và bảng `tb.rating`. Tên `Review` và `tb.review` đã thuộc F11 |
| `targetRole` | Cột `role` của `tb.rating_board`, tính từ hợp đồng nên người gửi không khai được |
| `validate()` | Hàm tạo của `Rating` |
| `countForScore()` | `DISTINCT ON` trong view `tb.reputation` |
| `Reputation(memberId, role, score)` | View `tb.reputation` |

## Câu hỏi vấn đáp thường gặp

**Bấm gửi hai lần cùng lúc thì sao?** Khóa chính của `tb.rating` là (hợp đồng, người gửi). Lần thứ hai không chèn được, nhận `ALREADY_RATED`, và cũng không báo cho đối tác lần nữa vì cả hàm nằm trong một giao dịch.

**Bị 1 sao thì không gửi lại để giấu luôn được không?** Chỉ giấu được tới hết 14 ngày. Lúc đó đánh giá tự hiện, còn mình thì hết quyền gửi.

**Ai làm cho đánh giá hiện ra khi hết hạn?** Không ai cả, không có tác vụ nền. `visible` được tính lúc đọc bằng cách so `due` với giờ hiện tại, nên không thể quên hay chạy trễ.

**Vì sao điểm uy tín là view mà không lưu thành cột?** Cột phải cập nhật ở mọi chỗ làm đổi điểm: gửi, hết hạn, có phiếu mới hơn. View tính từ các đánh giá nên luôn đúng. Đo với 20.000 hợp đồng: xem điểm một người mất dưới 1 ms.

**Vì sao luật nằm trong SQL mà không trong Java?** Kiểm tra hợp đồng và lưu đánh giá phải cùng một giao dịch. Ứng dụng cũng không có quyền `INSERT` vào `tb.rating` hay sửa số sao, nên code Java lỗi cũng không tạo được đánh giá sai luật.

**Vai lấy từ đâu?** Từ hợp đồng: chấm `worker_id` là chấm người làm, chấm `employer_id` là chấm người thuê. Trình duyệt không gửi vai và không gửi mã người được đánh giá.

**Muốn đổi luật thì sửa ở đâu?** Viết migration mới thay view `tb.rating_board`: số ngày ở dòng `due`, luật giấu ở dòng `visible`.

## Còn lại

- F12 cho mọi người 5 đơn một ngày. UML 02 muốn hạn mức theo uy tín thì sửa hàm `tb.job_daily_limit` để đọc `tb.reputation`.
- F15 nên xét thêm `tb.rating` khi tìm nhóm tài khoản đáng ngờ.
- Chưa có trang thông báo. Thông báo của F07 nằm ở `GET /me/notifications`, còn màn hình nhắc bằng nút **Đánh giá đối tác** ở **Kí quỹ & Ví**.

## Kiểm thử

`RatingTest` (không cần database), `RatingHttpTest` (API, tranh nhau), `tests/rating.sql` (luật trong V46), `tests/ratings.cjs` (giao diện, chạy bằng `node --test`), `frontend/ratings-check.cjs` (trình duyệt, chạy trong `tools/identity.ps1 -WithBrowser`).

## Demo bằng hai tài khoản

1. Hai tài khoản làm xong một hợp đồng theo [F13](escrow.md) và [F14](contract.md).
2. Người thuê mở **Kí quỹ & Ví**, bấm **Đánh giá đối tác** ở khoản đã giải ngân, chọn 5 sao và viết nhận xét. Đánh giá nằm ở **Đánh giá bạn đã gửi** với dòng **Đối tác chưa thấy**.
3. Người làm mở **Đánh giá → Đánh giá đối tác**: có dòng **Đối tác đã đánh giá bạn** nhưng chưa thấy số sao.
4. Người làm gửi đánh giá của mình: hai đánh giá hiện ra cùng lúc, **Điểm uy tín của bạn** có số.
5. ADMIN mở hồ sơ người làm, bấm **Ẩn nhận xét**: chữ biến mất, điểm giữ nguyên.
