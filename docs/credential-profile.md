# PR11 · Chia sẻ chứng chỉ trên hồ sơ thành viên

**Mặc định, mọi ảnh chứng chỉ đều riêng tư.** Chủ hồ sơ quyết định chia sẻ từng chứng chỉ. Bật chia sẻ cho phép mọi thành viên đã đăng nhập xem các trang PNG đã che thông tin, kỹ năng, cấp độ, đơn vị cấp và thời hạn. Liên kết dẫn tới hồ sơ của thành viên, không chứa JWT, mã hồ sơ tài liệu hay đường dẫn bản gốc.

## Hướng dẫn cho hai tài khoản

1. A tải tài liệu mẫu, che thông tin, xem đủ trang và gửi xét duyệt. ADMIN khác A đối chiếu, duyệt và ký chứng thực còn hạn theo PR08–10.
2. A vào **Hồ sơ → Chứng chỉ của tôi → Xem chứng thực**. Xem kỹ tất cả các trang. Nếu còn thông tin cần che, giữ riêng tư và tạo hồ sơ mới để duyệt lại.
3. A đánh dấu đồng ý rồi chọn **Chia sẻ trên hồ sơ**. Chỉ chủ hồ sơ được thực hiện thao tác này. Quyền ADMIN không thay thế sự đồng ý của chủ.
4. A đóng cửa sổ, vào **Tổng quan → Kỹ năng đã xác minh → Xem trước hồ sơ → Sao chép liên kết**. Nếu trình duyệt không cho truy cập clipboard, sao chép bằng tay từ ô liên kết.
5. B mở đường dẫn `/#member=<UUID>` trên cùng hệ thống. Nếu cần, B đăng nhập để tiếp tục. B có thể mở **Xem ảnh đã che** và chuyển trang. Đường dẫn demo trên 127.0.0.1 chỉ dùng trên cùng máy. Có thể dùng hai trình duyệt riêng hoặc cửa sổ riêng tư.
6. A mở lại chứng thực và chọn **Ngừng chia sẻ**. B bấm **Làm mới**. Ảnh biến mất và yêu cầu mới tới địa chỉ ảnh cũ sẽ bị chặn. Bản sao hoặc ảnh đã tải trên thiết bị người xem không thể thu hồi từ xa.

Trang xem trước hiển thị tên, giới thiệu và mức tự khai từ F09 cùng các thẻ đang được chia sẻ. Mức tự khai dùng thang 1–5. Mức được xác minh dùng thang 1–3. Ẩn ảnh không xóa mức xác minh F09, không đình chỉ chứng thực và không ảnh hưởng điều kiện ứng tuyển của PR10.

## Khi nào ảnh được hiển thị?

| Tình huống | Kết quả với người xem hồ sơ |
|---|---|
| Chưa ký, chưa đồng ý hoặc đã tắt | Không có ảnh |
| Đã đồng ý, đúng phiên bản và sự kiện ký đang có hiệu lực | Xem được các trang đã che |
| Hết hạn, đình chỉ, thu hồi hoặc chủ hồ sơ ngừng hoạt động | Ngừng hiển thị |
| Khôi phục sau đình chỉ | Chủ phải đồng ý lại cho sự kiện khôi phục mới |
| Bật lại sau khi tắt | Mỗi lần bật có mã chia sẻ mới. Đường dẫn ảnh cũ vẫn bị chặn |
| Chữ ký hoặc mốc đối chiếu không khớp | Dừng trả dữ liệu chứng chỉ. Chủ vẫn có thể tắt chia sẻ |

## API và dữ liệu

Mọi đường dẫn dưới đây có tiền tố `/api/v1` và yêu cầu JWT. Tài khoản thao tác lấy từ phiên đăng nhập. Không gửi mã chủ tài liệu từ biểu mẫu bật hoặc tắt.

| Phương thức và đường dẫn | Ý nghĩa |
|---|---|
| GET `/credentials/{id}/sharing` | Chủ xem lần thay đổi, lựa chọn gần nhất và số thứ tự sự kiện gắn với lựa chọn. Đây là lịch sử đồng ý, không phải kết luận về hiệu lực hiện tại. |
| PUT `/credentials/{id}/sharing` | Chủ bật chia sẻ. Gửi `revision` từ review, `credentialId` và `expectedSequence` từ proof, `expectedChange` từ GET sharing. |
| DELETE `/credentials/{id}/sharing` | Chủ ngừng chia sẻ. Có thể gọi lặp lại. Không phụ thuộc vào dịch vụ ký. |
| GET `/profiles/{owner}/credentials?page=0` | Danh sách tối đa 8 thẻ mỗi trang, trả `items` và `hasNext`. Nếu không có thẻ hợp lệ, trả danh sách trống. |
| GET `/profiles/{owner}/credentials/{shareId}/pages/{page}` | Ảnh PNG đã che, trang đầu là 1, có `Cache-Control: no-store`. Mỗi lần mở trang đều kiểm tra lại quyền và hiệu lực. |

Mã 401 yêu cầu đăng nhập. Mã 404 áp dụng cho hồ sơ chia sẻ không truy cập được, sai chủ hoặc trang ảnh không tồn tại. Mã 409 báo phiên bản hoặc trạng thái đã đổi. Mã 503 kèm `PROOF_INTEGRITY` yêu cầu đối chiếu lại chuỗi và các mốc. Danh sách chia sẻ không gửi tiêu đề tài liệu riêng tư, phản hồi duyệt, lý do đình chỉ, khóa, tệp gốc hay mã băm bản gốc.

## Thiết kế và triển khai

- Cổng vào `CredentialSharing` thuộc module `verification`. Giao diện gọi API hồ sơ F09 và API chia sẻ F11 riêng. Không thêm tham chiếu ngược từ Java identity sang verification.
- `ProfileConsent` ràng buộc chủ, tài liệu, phiên bản đã duyệt, chứng thực và số thứ tự sự kiện. `ProofHistory` dùng chung logic kiểm tra chữ ký, chuỗi SHA-256 và mốc của PR10. Chỉ giải mã đúng trang đã che khi kiểm tra đạt.
- V14 thêm bảng chỉ ghi nối tiếp `tb.profile_consent` và view `tb.shared_credential`. Lựa chọn được tuần tự hóa theo chủ. Khi đọc ảnh hoặc công bố, hệ thống kiểm tra chữ ký xong mới lấy khóa PostgreSQL dùng chung với PR10, để hai nhóm kết nối không chờ nhau. Truy vấn lịch sử ký qua tài khoản ký chỉ đọc dữ liệu cần xác minh. Mỗi lần xem ảnh thành công ghi PREVIEW vào nhật ký truy cập.
- Xem `docs/database.md` để cài V14 và cập nhật `ops/grants.sql` sau V13. Không sửa các migration cũ. Giữ nguyên khóa và thư mục mốc của PR10. Cả hai kết nối dùng cùng database.
- Chạy `powershell.exe -NoProfile -File ./tools/identity.ps1 -Offline -WithBrowser` từ Git Bash nếu máy đã có thư viện PR10. Script dùng PostgreSQL và khóa tạm. Ảnh minh họa nằm trong `.runtime/ui-sharing-*.png`.
- Kiểm tra lịch sử hiện đọc toàn chuỗi khi có dữ liệu cần xác minh. Cần đo tải trước khi triển khai diện rộng. Dùng tệp giả trong demo vì chưa kiểm tra ClamAV thật.
