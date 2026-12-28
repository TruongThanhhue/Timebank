# F09 · Ảnh hồ sơ, CV và công việc

## Nhớ trong một câu

**Mỗi người có tối đa ba tệp (ảnh đại diện, ảnh bìa, CV) và một danh sách việc tính thẳng từ tin đăng và ký quỹ, không ai tự khai được.**

| Hàm trong `PortfolioUseCase` | HTTP (tiền tố `/api/v1`) | Ý nghĩa |
|---|---|---|
| `upload` | PUT `/profile/me/media/{avatar\|cover\|cv}`, thân request là chính tệp đó | Thêm hoặc thay, trả 204 |
| `remove` | DELETE `/profile/me/media/{kind}` | Gỡ |
| `file` | GET `/members/{id}/media/{kind}` | Tải tệp. Chưa có thì trả 204 |
| `work` | GET `/members/{id}/work?done=true&page=0` | `done=true`: đã làm xong. `done=false`: đã đăng tuyển |

`PortfolioController` → `PortfolioService` → `PortfolioStore` (interface) → `JdbcPortfolioStore` → bảng `tb.member_media`, view `tb.member_work`

## Quy tắc

1. Ảnh là JPEG hoặc PNG, CV là PDF, tối đa 3 MB. Loại tệp xét theo byte đầu, không tin tên tệp.
2. Mọi tệp đi qua cùng bước quét virus và đọc thử như [chứng chỉ](credential-upload.md). Tệp hỏng hoặc sai loại trả 400 `INVALID_FILE`.
3. Ảnh được **vẽ lại** thành PNG trước khi lưu, nên không còn EXIF, trong đó có tọa độ nơi chụp.
4. Ảnh đại diện và ảnh bìa: thành viên đã đăng nhập xem được. **CV thì chỉ chủ xem được ở đây**, đối tác chỉ tải được khi chủ bấm **Gửi CV và kỹ năng** trong [tin nhắn](negotiation.md).
5. **Đã làm** chỉ gồm việc đã giải ngân cho người làm (`tb.escrow.state='RELEASED'`). Hợp đồng đang làm, hủy hoặc đang tranh chấp không tính.
6. **Đã đăng tuyển** gồm mọi tin của người đó kèm trạng thái theo [F12](jobs.md).
7. Tài khoản ngừng dùng thì không ai đọc được gì.

Trong **Chỉnh sửa hồ sơ**, trình duyệt cắt ảnh theo khung (đại diện 256 × 256, bìa 1200 × 300) và cho xem trước. Bấm **Lưu thay đổi** mới gửi lên máy chủ.

## Câu hỏi vấn đáp thường gặp

**Vì sao lưu ảnh trong PostgreSQL mà không lưu ra ổ đĩa?** Ảnh đã cắt chỉ vài chục KB. Để trong database thì sao lưu một chỗ là đủ, xóa tài khoản không sót tệp, và không có đường dẫn tĩnh nào cho người chưa đăng nhập mở.

**Vì sao `PUT` nhận thẳng byte mà không dùng multipart?** Mỗi lần chỉ có một tệp, loại tệp đã nằm trong đường dẫn. `PUT` lặp lại vẫn cho cùng kết quả nên mất mạng thì bấm lại được.

**Vì sao `PortfolioService` không có `@Transactional`?** Mỗi hàm chỉ chạy một câu SQL. Mở giao dịch sẽ giữ kết nối database trong lúc quét và đọc tệp.

**Người làm có thêm việc giả vào hồ sơ được không?** Không. Danh sách là view đọc từ ký quỹ, ứng dụng không có quyền ghi.

## Kiểm thử

`PortfolioHttpTest` (API, quyền, tệp hỏng), `tests/v50.sql` (giới hạn, view, quyền), `frontend/profile-check.cjs` (trình duyệt, chạy trong `tools/identity.ps1 -WithBrowser`).
