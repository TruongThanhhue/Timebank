# PR09 · Che thông tin và thẩm định chứng chỉ F11

**Kết quả cuối cùng là một quyết định xét duyệt riêng tư.** V12 không ghi vào `tb.credential`, không thay đổi `tb.verified_skill`, hồ sơ công khai hay quyền nhận việc. Phần cấp và thu hồi chứng thực bằng Ed25519, SHA-256 và Hash Chain thuộc PR10.

## Cài đặt và chạy thử bằng Git Bash

- Cần PR08 và [V12 cùng quyền mới](database.md). V11 đã có dữ liệu vẫn dùng được. Giữ nguyên khóa mã hóa bản gốc. V12 bổ sung dữ liệu riêng, không sửa V1–V11.
- Dùng JDK 21, Maven 3.9, PostgreSQL 17, Node và Chrome/Edge trên Windows. Lần đầu tải ZXing Core 3.5.3 qua Maven. Script frontend cài Playwright và dựng lại tài sản giao diện nếu máy chưa có thư viện. Chỉ dùng tài liệu mô phỏng trong demo.
- Chạy từ thư mục chứa `pom.xml`. OCR chạy trên Windows bằng `tools/credential-ocr.ps1` với ngôn ngữ nhận dạng đã có trên máy. Nếu triển khai riêng JAR, cung cấp script bên cạnh theo cấu trúc đó hoặc đặt `TIMEBANK_CREDENTIALS_OCR_SCRIPT` tới script tin cậy do người vận hành quản lý. Không cho người dùng tải lên thay script.

```bash
powershell.exe -NoProfile -File ./tools/frontend.ps1
powershell.exe -NoProfile -File ./tools/identity.ps1 -WithBrowser
```

Khi các thư viện đã có trong cache có thể thêm `-Offline`. Demo thường không cấp sẵn ADMIN. Bài kiểm thử tự tạo tài khoản trong PostgreSQL tạm và chạy hai vai trò. Với database lâu dài, làm theo [hướng dẫn quyền quản trị](identity.md) và [lưu trữ tệp](credential-upload.md).

## Quy trình

1. Chủ hồ sơ mở **Hồ sơ → Chứng chỉ của tôi → Che thông tin**. Chọn **Gợi ý vùng che** trên từng trang. Kéo chuột hoặc ngón tay để thêm vùng, bấm **Hoàn tác** để bỏ vùng vừa thêm. Có thể che thủ công khi OCR không khả dụng.
2. Kiểm tra từng trang, gồm số hiệu, mã tra cứu, giấy tờ, liên hệ, QR, chữ ký, khuôn mặt và họ tên. OCR chỉ chọn một số dòng theo từ khóa và chữ số. ZXing chỉ đánh dấu mã nhận diện được. Chúng có thể đánh dấu thừa hoặc bỏ sót. Ảnh cá nhân và chữ ký viết tay cần rà soát thủ công.
3. Chọn **Tạo bản xem trước**. Máy chủ kết xuất từng trang từ bản gốc, tô đen điểm ảnh rồi ghi PNG mới đã mã hóa. Mở từng trang của đúng phiên bản, chọn ô xác nhận rồi **Gửi xét duyệt**. Tạo lại sẽ thay phiên bản đang thao tác. Nếu đóng cửa sổ, vùng vẽ chưa lưu sẽ mất. Bản nháp đã tạo vẫn có thể xem lại.
4. ADMIN khác chủ mở **Trang quản trị → Xem chứng chỉ → Thẩm định**. Kiểm tra từng trang ảnh đã che và bản gốc. Đối chiếu thông tin với đơn vị cấp. Đánh giá minh chứng và ảnh riêng biệt. Khi công nhận minh chứng, chọn **cấp công nhận 1–3** theo nội dung chứng chỉ, nhập đơn vị cấp và ngày hết hạn sau ngày hiện tại theo giờ Việt Nam, không quá 100 năm. Phiên bản này giả định chứng thực có hạn.
5. Hai mục cùng đạt thì duyệt. Nếu một mục chưa đạt, ghi lý do trước khi trả lại. Chủ hồ sơ có thể tạo và gửi phiên bản mới từ bản gốc. Cần thay tệp gốc thì tạo hồ sơ khác. Sau khi duyệt, giao diện hiển thị **Đã duyệt**. Mở **Xem chứng thực** để [kiểm tra trạng thái cấp](credential-signing.md). Việc duyệt không đổi lựa chọn Riêng tư hay Công khai của chủ.

## Hợp đồng API

Dùng JWT và tiền tố `/api/v1/credentials/{id}/review`. Chủ sở hữu, người xem và người duyệt được xác định từ phiên đăng nhập và cơ sở dữ liệu.

| Phương thức | Tác dụng |
|---|---|
| GET tại tiền tố | Trả về trạng thái, số phiên bản, quyền và phản hồi |
| GET `/hints?page=1` | Chỉ chủ sở hữu, trả về `ocrAvailable` và tọa độ gợi ý |
| POST `/draft` | Chủ gửi `revision` hiện tại và `pages` theo đúng thứ tự trang. Mỗi trang chứa tối đa 128 vùng, có thể rỗng |
| GET `/{revision}/pages/{page}` | PNG đã che, không lưu cache. Thêm `?original=true` để xem trang gốc khi đối chiếu. Bản nháp chỉ chủ xem được |
| POST `/submit` | Chủ xác nhận phiên bản và `allPagesChecked=true` |
| POST `/decision` | ADMIN khác chủ gửi `revision`, `evidenceOk`, `imageOk`, `level`, `issuer`, `validUntil`, `feedback`. Duyệt thì `level` bắt buộc từ 1 đến 3. Khi trả lại có thể gửi ngày null nếu không công nhận minh chứng |

Ví dụ bản nháp đầu tiên của PDF hai trang. Tọa độ tính bằng pixel trên PNG xem trước do máy chủ tạo. Cạnh phải và cạnh dưới không thuộc vùng.

```json
{"revision":0,"pages":[[{"x":10,"y":20,"right":150,"bottom":52}],[]]}
```

`NEW → DRAFT → PENDING → APPROVED` hoặc `PENDING → RETURNED → DRAFT`. Mỗi lần tạo bản nháp tăng số phiên bản. Máy chủ ghi nhận các trang đã phục vụ theo phiên bản, tài khoản và loại ảnh. Khi gửi, chủ phải mở đủ ảnh đã che. Khi duyệt, ADMIN phải mở đủ hai loại. Việc mở trang không chứng minh người xem đã đọc kỹ. Quyết định vẫn do con người chịu trách nhiệm.

## Ranh giới và vận hành

- `ReviewController → ReviewUseCase → TransactionalReview → ReviewService`. Cổng ra `ReviewRepository`, `DocumentAccess`, `Redactor`, `FileProtection` và các adapter tương ứng. Tái sử dụng AccessPolicy của F01.
- Phiên bản và quyết định được ghi thêm trong giao dịch. Khóa theo tài liệu và so sánh phiên bản ngăn gửi trùng, duyệt lặp hoặc duyệt nhầm bản cũ. HTTP 409 yêu cầu mở lại hồ sơ. Khi bị trả lại, cần kiểm tra lại toàn bộ phiên bản mới.
- Nội dung OCR không được gửi đến AI. Tiến trình cục bộ nhận PNG qua stdin và chỉ trả tọa độ. Chế độ dự phòng vẫn cho tìm mã và tô tay. Giới hạn ảnh xem trước cạnh dài 1440 px như PR08. Đọc PDF và OCR đều chạy ở tiến trình riêng. Mỗi chứng chỉ lưu tối đa 20 bản che, quá thì trả 409 `TOO_MANY_VERSIONS`. Chưa thử tải lớn, chưa có quy trình dọn lịch sử phiên bản và chưa kiểm thử ClamAV thật. Cần xử lý trước khi nhận tài liệu nhạy cảm trong môi trường thật.
