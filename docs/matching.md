# F02 · Tìm kiếm và ghép cặp

## Nhớ trong một câu

**SQL loại những cặp không nhận việc được, Java chấm điểm MỌI cặp còn lại, rồi trả 20 cặp hợp nhất kèm lý do.**

Có 5 thao tác, ứng với 5 hàm trong `MatchUseCase`:

| Hàm | HTTP (tiền tố `/api/v1/matching`) | Ý nghĩa |
|---|---|---|
| `jobs` | GET `/jobs?keyword=…` | Việc hợp với tôi. Tin mời tôi đứng đầu và luôn hiện đủ. Bỏ trống `keyword` thì ngoài tin mời chỉ lấy tin đúng kỹ năng của tôi |
| `workers` | GET `/jobs/{jobId}/workers` | Người hợp với tin của tôi. Chỉ chủ tin gọi được |
| `invite` | POST `/jobs/{jobId}/workers/{workerId}/invite` | Mời một người trong danh sách đó, trả 204 |
| `openToWork` | GET `/open-to-work` | Chủ tin có thấy tôi trong gợi ý không |
| `openToWork` | PUT `/open-to-work` `{"open":true}` | Bật hoặc tắt, trả 204 |

Mỗi dòng trả về có `score` (0–100) và các số liệu đã dùng để chấm: `selfLevel`, `verifiedLevel`, `bothFree`, `ratings`, `stars`, `modeOk`, `preferred`, `invited`.

## Đường đi của một yêu cầu

`MatchController` → `TransactionalMatch` (mở giao dịch) → `MatchService` (nghiệp vụ) → `MatchStore` (interface) → `JdbcMatchStore` (SQL) → view `tb.match_pair`

| File trong `matching/` | Chỉ cần nhớ |
|---|---|
| `domain/Fit` | Công thức chấm điểm, không biết gì về database |
| `application/service/MatchService` | Sắp xếp, lấy 20, kiểm tra chủ tin, giới hạn lời mời |
| `adapter/out/jdbc/JdbcMatchStore` | Hai câu SELECT trên `tb.match_pair`, một câu cho mỗi chiều, không câu nào có `LIMIT` |
| `V38__matching.sql` | View `match_pair`, hàm `free_with` và `find_jobs`, bảng `job_invite`, cột `open_to_work` |

## Bước 1. Lọc: ai nhận được việc nào

`tb.match_pair` có một dòng cho mỗi cặp (tin, người làm) mà người đó **nộp được đơn ngay lúc này**:

1. Tin đang `OPEN`: chưa đóng, chưa hết hạn, chưa hết suất, chưa chọn người.
2. Không phải tin của chính mình, và chưa từng nộp đơn cho tin đó.
3. Việc chuyên môn thì phải có chứng thực F11 đủ cấp.
4. Tài khoản hai bên đang hoạt động.

Điều kiện này trùng với `tb.reserve_job_application` của F12. `tests/matching.sql` thử 360 cặp ngẫu nhiên và so với việc nộp đơn thật. **Sửa luật nộp đơn ở F12 thì phải sửa view này.** Hạn mức 5 đơn một ngày không nằm trong view, vì hôm sau người đó lại nộp được.

## Bước 2. Chấm điểm

```
điểm = 50 × kỹ năng + 20 nếu có giờ rảnh chung + 20 × uy tín + 5 nếu đúng hình thức + 5 nếu đúng kỹ năng ưu tiên
```

| Thành phần | Cách tính | Vì sao |
|---|---|---|
| Kỹ năng | Chứng thực cấp 1, 2, 3 được 0,6 – 0,8 – 1. Tự khai mỗi bậc 0,1 | Khai khống 5/5 (0,5) vẫn đứng dưới người có chứng thực cấp 1 |
| Giờ rảnh chung | Hai lịch F04 cùng trống ít nhất 1 giờ trong 14 ngày tới | Hợp kỹ năng mà không gặp được nhau thì cũng không làm được |
| Uy tín | (3 × 3 + tổng số sao) ÷ (3 + số phiếu) ÷ 5, tính cho **người kia** theo đúng vai: chủ tin lấy điểm khi thuê, người làm lấy điểm khi làm ([F07](ratings.md)) | Người mới đứng giữa, một phiếu 5 sao chưa đủ để vượt lên |

Ví dụ: Linh tự khai guitar 4/5, chưa ai đánh giá chủ tin, hai bên rảnh chung, đúng hình thức. Điểm = 50 × 0,4 + 20 + 20 × 0,6 + 5 = **57**.

## Bước 3. Tìm theo chữ

`tb.find_jobs` dùng lại chỉ mục của V3. Không phân biệt dấu và thứ tự từ:

- Có tin chứa **đủ mọi từ** thì chỉ trả các tin đó.
- Không có thì coi là gõ sai hoặc dính chữ, trả nhóm **gần giống nhất** theo trigram.
- Chỉ so các tin **người tìm nộp được**. Nếu so cả chỉ mục, một tin của chính mình hay tin đã đóng mà trùng khít câu gõ sẽ che mất tin gần giống.

V38 cũng thêm tên kỹ năng vào chỉ mục. Trước đó gõ “lập trình java” hay “toán” không ra tin nào nếu tiêu đề không có đúng các chữ ấy. Trợ lý F10 dùng chung chỉ mục nên cũng tìm tốt hơn.

## Cách nhớ để viết tay

Học `Fit` rồi `MatchService`, khoảng 60 dòng. Các file còn lại chỉ chuyển tiếp.

```
jobs    = cắt khoảng trắng → store.jobs → xếp (được mời trước, điểm cao trước) → lấy 20 (hơn 20 lời mời thì lấy đủ lời mời)
workers = tôi là chủ tin? → store.workers → xếp (điểm cao trước) → lấy 20
invite  = KHÓA tin → tôi là chủ tin? → còn mời được? → đã mời 10 người chưa? → ghi
```

`invite` cùng nhịp với F03: **khóa trước, đếm sau**.

## Riêng tư và chống lạm dụng

- **Tự bật mới được gợi ý.** `open_to_work` mặc định tắt. Tắt là biến mất khỏi mọi danh sách ngay, chủ tin còn mở danh sách cũ cũng không mời được nữa.
- Danh sách chỉ có tên, mức kỹ năng, đánh giá và **có hay không** giờ rảnh chung. Không có email, không có giờ cụ thể.
- Tên chủ tin chỉ hiện trong **gợi ý** khi họ bật lựa chọn này ở hồ sơ F09. Ở bảng tin F12 thì tên người đăng luôn hiện, vì người ứng tuyển cần biết mình sắp làm cho ai.
- Mỗi tin mời tối đa 10 người, mỗi người một lần. Đổi con số ở `MatchService.INVITES_PER_JOB`.
- Nhồi từ khóa vào tiêu đề không làm tăng điểm. Từ khóa chỉ dùng để lọc.

## Câu hỏi vấn đáp thường gặp

**Vì sao không để SQL chấm điểm luôn?** Công thức là luật nghiệp vụ nên nằm ở `domain`. `FitTest` thử được mọi trường hợp mà không cần database, và đổi trọng số không cần migration.

**Vì sao không dùng `tb.match_suggestions` có sẵn từ V6?** Hàm đó viết trước khi có kỹ năng tự khai (V9), nên người chỉ khai Java vẫn được gợi ý việc Python. Chiều tìm người cần bảng `tb.service_offer`, mà chưa màn hình nào ghi vào bảng này. Nó vẫn được giữ cho chatbot.

**Vì sao chỉ một view mà dùng được cho cả hai chiều?** Một cặp hợp lệ thì hợp lệ dù nhìn từ phía nào. Lọc theo `worker_id` ra việc cho tôi, lọc theo `job_id` ra người cho tin. Viết hai bộ điều kiện thì sớm muộn chúng cũng lệch nhau.

**Vì sao SQL không có `LIMIT`?** Điểm chỉ có sau khi Java chấm, nên cắt trong SQL là cắt khi chưa biết ai hợp nhất. Bản đầu từng lấy 200 tin mới nhất, và tin hợp nhất hay cả tin đã mời có thể biến mất khi có tin thứ 201.

**Chấm hết thì có chậm không?** Không, vì lịch của mỗi người chỉ tính một lần (`tb.free_with` nhận cả danh sách) thay vì tính lại theo từng cặp. Đo qua API với 10.000 tin và 5.000 người: 0,12 giây cho người có 3 kỹ năng (906 tin hợp lệ), 0,3 giây khi tìm theo từ khóa, 0,4 giây khi cả 5.000 người đều hợp với một tin. Thêm 20.000 hợp đồng và 6.000 chứng thực thì vẫn dưới 0,5 giây, nhờ hai chỉ mục theo người trên `tb.contract`.

**Bằng điểm thì ai đứng trước?** Tin mới hơn đứng trước. Với người làm thì xét chứng thực, rồi mức tự khai, rồi thứ tự xáo theo từng tin (`md5` của mã tin và mã người). Gọi lại vẫn ra đúng thứ tự đó, nhưng tin khác thì người khác được đứng trước.

**Mười ba người bấm mời cùng lúc có vượt được giới hạn 10 không?** Không. `lock` khóa hàng của tin nên các yêu cầu xếp hàng, mỗi yêu cầu đều thấy lời mời của yêu cầu trước. Bài thử `tenInvitesPerJobEvenInParallel` bắt lỗi này.

**Có cần AI không?** Chưa. Mỗi điểm số ở đây giải thích được bằng một dòng chữ trên màn hình. Mô hình học máy cần lịch sử ghép cặp thành công, mà hệ thống mới chưa có.

**Vì sao không ghép tự động một người cho một tin?** Thuật toán ghép ổn định (Gale–Shapley) cần mỗi bên xếp hạng hết bên kia rồi chấp nhận kết quả. TimeBank để hai bên tự chọn, thương lượng ở F03 rồi mới ký quỹ, nên gợi ý kèm lời mời là đủ.

## Giới hạn hiện tại

- **F04 lộ giờ rảnh.** Ai biết mã thành viên đều gọi được `/scheduling/suggestions` và đọc giờ rảnh chung chính xác với người đó. F02 không làm lộ thêm giờ, nhưng danh sách gợi ý có mã thành viên. Nhóm nên giới hạn API đó cho hai người đã có đơn ứng tuyển hoặc lời mời.
- Gợi ý chưa xét khoảng cách. **Việc ở gần** là tab riêng cạnh **Hợp với tôi**, xem [F12](jobs.md).
- Gõ sai trong câu chỉ có một từ ngắn (“jva”, “pyhton”) có thể không ra kết quả, vì từ ngắn có quá ít trigram.
- Mỗi tin mời tối đa 10 người, nhưng một chủ tin có nhiều tin vẫn mời được cùng một người nhiều lần, mỗi tin một lần.
- Lời mời hiện ở tab **Hợp với tôi** và trong `/me/notifications`. Chuông thông báo thuộc F15.

## Demo bằng hai tài khoản

1. Mở hai trình duyệt riêng. A đăng tin guitar ở **Việc làm**. B thêm kỹ năng Guitar vào hồ sơ.
2. A mở **Tin của tôi → Gợi ý người**: chưa có ai. B mở **Hợp với tôi**, thấy tin của A kèm điểm và lý do, rồi bật **Cho chủ tin thấy tôi trong gợi ý người làm**.
3. A bấm **Làm mới**, thấy B và bấm **Mời**.
4. B bấm **Làm mới**: tin của A lên đầu với nhãn **Được mời**. B bấm **Xem và ứng tuyển**.
5. Thêm giờ rảnh trùng nhau ở **Đặt lịch** cho cả hai rồi xem một tin khác: điểm tăng 20.
