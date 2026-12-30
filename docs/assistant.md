# F10 · Trợ lý TimeBank

Đăng nhập vào web chính và bấm **Trợ lý** ở góc dưới bên phải. Khách dùng **Trợ lý mẫu**. F10 chạy được khi máy không có khóa AI.

Cách một câu hỏi được trả lời, đi lần lượt và dừng ở bước đầu tiên khớp:

1. `Speller` sửa chữ gõ sai, dính liền, viết tắt thành các từ chuẩn không dấu.
2. `Tool.guess` nhận ra câu hỏi ví, hợp đồng, quà của chính người hỏi và đọc số liệu trực tiếp.
3. `Search.parse` nhận ra câu tìm việc hoặc tìm người, tách điều kiện (kỹ năng, hình thức, giá, ngày giờ, cấp) để database lọc.
4. Còn lại là hỏi luật: PostgreSQL xếp hạng các hướng dẫn. Nếu gần như không khớp từ nào và máy có khóa AI thì AI chọn một hướng dẫn trong danh sách.

AI không bao giờ viết câu trả lời. Chữ hiện ra luôn lấy từ dữ liệu TimeBank.

## Chạy thử trên Windows

Mở [Demo_F10.cmd](../Demo_F10.cmd) từ thư mục dự án. Sau khi Spring Boot khởi động, vào [TimeBank trên máy](http://127.0.0.1:8090). Dùng JDK 21, Maven 3.9 và PostgreSQL 17 theo [hướng dẫn dự án](../README.md). Lệnh chạy ngoại tuyến dùng bộ nhớ đệm Maven của dự án. Nếu máy chưa tải thư viện, chạy `.\build.ps1` trước.

Bản demo tạo cụm PostgreSQL tạm trên máy, nạp 30 tin và lịch của ngày mai theo giờ Việt Nam. Tất cả tài khoản trong bảng đều dùng mật khẩu thử `TrangThai123`. Dừng bằng Ctrl+C. Dữ liệu này chỉ được nạp khi có cờ `-DemoF10`.

| Tài khoản thử | Thao tác | Kết quả cần thấy |
|---|---|---|
| nam@demo.test | Hỏi “Tìm việc theo lịch rảnh từ 2 coin trở lên” | Ca tối, có tin Ôn Java OOP cuối kỳ |
| nam@demo.test | Hỏi tiếp “Chỉ từ 19h đến 20h”, “Ký quỹ là gì?”, “Chỉ online” | Vẫn lọc đúng giờ sau khi hỏi về quy định. Không có ca 20h–21h |
| nam@demo.test | Hỏi “Tìm người dạy Java theo lịch của cả hai” | Hà nhận dạy với giá 25 coin cho 60 phút, có giờ rảnh chung |
| an@demo.test | Hỏi lại câu đầu, xem **Lịch sử** | Chỉ có ca sáng. Hội thoại của Nam không xuất hiện |
| ha@demo.test | Chọn **Dịch vụ của tôi**, ngừng công bố dịch vụ dạy Java | Nam tìm lại sẽ không thấy dịch vụ này |
| ha@demo.test | Vào **Việc làm → Tin của tôi → Ca dự kiến** | Đặt hoặc bỏ giờ dự kiến. Hai bên chốt thời gian ở Tin nhắn trước khi ký quỹ |

## Tra cứu và quyền riêng tư

- Hỏi “Ví của tôi”, “Tôi còn bao nhiêu xu?”, “Hợp đồng của tôi” hoặc “Quà nào đổi được?” để tra số liệu trực tiếp. Gọi là TimeCoin, coin hay xu đều được. Thẻ kết quả dẫn tới trang tương ứng. Trợ lý không chuyển coin, ứng tuyển, đặt lịch hay duyệt hợp đồng qua câu lệnh chat.
- F10 lọc tin đang tuyển theo F02 và F12. Tin đã nộp, không đủ cấp xác minh hoặc không còn mở bị loại. Khi hết lượt ứng tuyển, người dùng vẫn xem được tin và nhận cảnh báo. Tìm bên thuê bằng “Ai đang thuê theo lịch của tôi?” chỉ hiện chủ tin bật hiển thị tên trong Hồ sơ.
- “Dưới 30” nhận giá nhỏ hơn 30, “từ 30 đến 60” gồm cả hai đầu. “Rẻ hơn” so với kết quả đầu của lần tìm trước. “Rẻ nhất”, “giá thấp nhất”, “giá cao nhất”, “trả nhiều xu nhất” xếp lại theo giá. Gỡ điều kiện bằng dấu × trên thẻ lọc. Mỗi trang tối đa 5 kết quả tìm kiếm.
- Tìm theo lịch cần ca cụ thể và đủ thời gian rảnh liên tục theo F04. Hạn nộp không dùng làm giờ làm. Khi chỉ nêu khoảng giờ, hệ thống tìm trong 30 ngày tính từ hôm nay. “Tối nay”, “ngày mai”, “tối thứ 7”, “30/12”, “24/7/2027”, “sau 18h” đều hiểu được. Riêng “hỗ trợ 24/7” là suốt ngày đêm, không phải ngày 24 tháng 7. “Cuối tuần”, “tuần sau” chưa lọc được nên trợ lý báo lại và nhờ ghi rõ ngày. Tin có ca dự kiến đã qua vẫn hiện khi không lọc theo giờ. Lịch người dạy chỉ hiển thị một khoảng rảnh chung 60 phút. Junior, Middle và Senior tương ứng các cấp xác minh 1, 2 và 3 của F11. Với việc làm, cấp là cấp mà tin yêu cầu. “Toán cấp 3” là lớp học, không phải cấp xác minh.
- Mỗi tài khoản giữ tối đa 20 hội thoại, mỗi hội thoại giữ 40 lượt và hết hạn sau 7 ngày không hoạt động. Lịch sử là kết quả tại thời điểm hỏi. Chọn **Thử lại** để tra lại. Các lượt tra ví, hợp đồng, quà và câu có email, số điện thoại, mật khẩu hoặc mã đăng nhập được thay bằng thông báo riêng tư khi lưu. Tránh nhập thông tin nhạy cảm trong câu hỏi thông thường.
- Mỗi câu tối đa 500 ký tự. Mỗi tiến trình giới hạn 10 câu/phút và 20 câu/giờ cho mỗi thành viên.

## API và triển khai

Các đường dẫn dưới đây có tiền tố `/api/v1/assistant` và cần JWT của F01. Backend lấy tài khoản từ phiên xác thực.

| Phương thức | Đường dẫn | Dữ liệu |
|---|---|---|
| POST | Đường dẫn gốc | Lượt đầu gửi `{"question":"Tìm việc Java"}`. Lượt tiếp gửi thêm `threadId` và `revision` vừa nhận. Nếu nhận 409, mở lại hội thoại |
| GET | `/threads`, `/threads/{id}` | Danh sách và nội dung của chủ tài khoản |
| DELETE | `/threads/{id}` | Xóa hội thoại của mình |
| GET, PUT | `/offers` | Dịch vụ theo kỹ năng tự khai, gồm `skill`, `title`, `mode`, `price`, `teaching`, `published` |
| GET, PUT, DELETE | `/jobs/{job}/slot` | Chủ tin xem lại, đặt ca với hai mốc ISO 8601 `start`, `end` hoặc bỏ ca. Người khác xem thì nhận hai mốc trống |

Chạy [migration V47](../src/main/resources/db/migration/V47__assistant.sql) sau V46 rồi áp dụng [quyền backend](../ops/grants.sql) theo [quy trình nâng cấp](database.md). Không nạp các tệp dữ liệu demo lên hệ thống dùng chung.

Mặc định truy vấn tiếng Việt dùng từ điển và xếp hạng văn bản PostgreSQL. Khi có vector, F10 gộp thứ hạng hai nguồn bằng Reciprocal Rank Fusion.

- AI qua OpenRouter là tùy chọn, có khóa là tự bật. Trên máy cá nhân, tạo tệp `config/openrouter.properties` (git đã bỏ qua) với một dòng `TIMEBANK_AI_KEY=sk-or-...`. Dùng bản Swing thì mở `Cai_Tro_Ly.cmd` để đặt khóa đúng chỗ, xem [Trợ lý AI trong NetBeans](netbeans.md#trợ-lý-ai). Trên máy chủ, đặt biến môi trường cùng tên. Nhật ký lúc khởi động cho biết AI đang bật hay tắt. Muốn tắt thì đặt `TIMEBANK_AI_ENABLED=false`. Khóa của hãng khác không được gửi đi.
- AI chỉ được hỏi khi xếp hạng gần như không khớp từ nào (dưới 1,5 điểm). Câu có mật khẩu hoặc mã đăng nhập như “Bearer …”, “mk: …”, “mật khẩu của mình là …” thì không bao giờ gửi. Câu có số từ 4 chữ số, đường dẫn, mã lẫn chữ và số, tên riêng viết hoa hoặc từ không đọc được cũng không gửi, vì cắt bớt từ làm AI hiểu sai câu. Câu còn lại được bỏ email, số điện thoại rồi gửi cùng danh sách hướng dẫn công khai. AI trả về số của một hướng dẫn, `jobs` hoặc `none`. Lịch sử, số dư, JWT, lịch và mã thành viên không được gửi. Tên riêng viết thường không nhận ra được nên khung chat có lời nhắc.
- Mặc định dùng `nvidia/nemotron-3.5-lightning:free`, bận thì chuyển sang `openrouter/free`. Đổi bằng `TIMEBANK_AI_MODEL`, cách nhau bằng dấu phẩy. Mỗi câu chờ tối đa 8 giây, quá thì dùng kết quả của máy. Tài khoản OpenRouter chưa nạp tiền có 50 lượt miễn phí mỗi ngày, 20 lượt mỗi phút.
- Để bật tìm theo nghĩa, đặt `TIMEBANK_EMBED_URL` trỏ tới API embeddings trên localhost và đặt `TIMEBANK_EMBED_MODEL`. Dịch vụ này xử lý tài liệu đã công bố và từ khóa tra cứu. Để trống URL để tắt. Các kiểm thử dùng máy chủ giả trên loopback.
- Kiểm tra bằng `.\tests\migration.ps1`, `.\tools\identity.ps1 -Offline -WithBrowser`, `node --test "tests/*.cjs"` và `node frontend/scheduling-check.cjs`. Bộ câu hỏi tiếng Việt trong [tài nguyên kiểm thử](../src/test/resources/assistant) chạy trên một database riêng. Ngưỡng khi tắt AI là 95% câu ngắn và 83% câu tự nhiên.

## Câu hỏi vấn đáp thường gặp

**AI làm gì trong tính năng này?** Chỉ chọn một số trong danh sách hướng dẫn, và chỉ khi máy không khớp được từ nào. AI bịa số ngoài danh sách thì bỏ qua. AI hỏng, hết lượt hoặc chậm quá 8 giây thì dùng kết quả của máy, nên trợ lý không bao giờ dừng vì AI.

**Lỡ gõ mật khẩu vào ô chat thì sao?** `AssistantService.PASSWORD` kiểm tra trước khi gọi AI. Câu đó chỉ được xử lý trên máy chủ và không lưu vào lịch sử. `Speller.sendable` là lớp chặn thứ hai: câu có từ không đọc được thành từ đã biết hoặc âm tiết tiếng Việt thì không gửi.

**Vì sao không để AI trả lời luôn?** Câu trả lời liên quan tới tiền và luật phạt. AI có thể nói sai mức phạt, còn hướng dẫn thì nhóm đã duyệt. AI cũng không có quyền đọc ví hay hợp đồng.

**Sửa lỗi gõ bằng cách nào?** `Speller` thử mọi cách cắt cụm chữ thành từ, mỗi cách có giá: từ đã biết thì rẻ, từ phải đoán thì đắt. Chọn cách rẻ nhất bằng quy hoạch động. Từ vựng lấy từ hướng dẫn, kỹ năng và tiêu đề tin đang mở.

**Vì sao bỏ dấu mà “vì mình” không thành “ví mình”?** `Speller.fold` xử lý trước vài từ khi còn dấu, như “vì”, “mãi”, “tôi”, “xu”, rồi mới bỏ dấu.

**Hai người mở cùng một hội thoại thì sao?** Mỗi lượt gửi kèm `revision`. Database chỉ lưu khi `revision` còn đúng, sai thì trả 409. Khung chat tự đọc lại hội thoại rồi mời gửi lại.

**Ngày mai tính theo giờ nào?** Theo giờ Việt Nam, kể cả khi máy chủ chạy giờ UTC. Mọi cách nói ngày giờ nằm trong một lớp `When`.

**Kẻ xấu nhờ trợ lý chuyển coin thì sao?** Trợ lý không có hàm ghi nào vào ví. `JdbcData` chạy trong giao dịch chỉ đọc nên PostgreSQL từ chối mọi lệnh ghi.
