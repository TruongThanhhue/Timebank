# F11 · Chứng chỉ Riêng tư và Công khai

**Mặc định, chứng chỉ là Riêng tư.** Chủ hồ sơ chuyển qua lại giữa **Riêng tư** và **Công khai** bằng nút ngay trên từng dòng trong **Hồ sơ → Chứng chỉ của tôi**, lúc nào cũng được, kể cả khi chưa duyệt. **Bản gốc không bao giờ công khai**, chỉ chủ và ADMIN mở được.

## Người khác thấy gì?

| Tình huống | Trên hồ sơ công khai |
|---|---|
| Riêng tư | Không thấy gì |
| Công khai, chưa được duyệt hoặc chưa ký | Tên chứng chỉ, kỹ năng và nhãn **Chưa xác minh**. Không có ảnh, vì ảnh chưa ai kiểm tra đã che đủ chưa |
| Công khai, chứng thực còn hiệu lực | Thêm cấp 1–3, đơn vị cấp, thời hạn và các trang ảnh **đã che** |
| Công khai, chứng thực hết hạn, bị đình chỉ hoặc thu hồi | Trở lại như chưa duyệt. Khôi phục thì tự hiện lại |
| Chủ gửi bản che mới đang chờ duyệt | Như chưa duyệt, cho tới khi bản mới được duyệt và ký |
| Chủ ngừng dùng tài khoản | Không thấy gì. Mở lại tài khoản thì mọi chứng chỉ về Riêng tư |
| Chuỗi chữ ký không khớp mốc đối chiếu | Dừng trả dữ liệu chứng chỉ, mã 503 `PROOF_INTEGRITY` |

Để Riêng tư không xóa mức đã xác minh ở F09, không đình chỉ chứng thực và không ảnh hưởng điều kiện ứng tuyển. Ảnh người khác đã tải về máy họ thì không thu hồi được.

## Thử bằng hai tài khoản

1. A tải tài liệu mẫu, chọn **Công khai**, bấm **Lưu chứng chỉ**. B mở hồ sơ của A, thấy tên chứng chỉ và **Chưa xác minh**.
2. A che thông tin và gửi xét duyệt. ADMIN khác A đối chiếu, chọn cấp, duyệt và ký theo [PR09](credential-review.md) và [PR10](credential-signing.md).
3. B bấm **Làm mới**, thấy cấp, đơn vị cấp và nút **Xem ảnh đã che**.
4. A bấm nút **Công khai** trên dòng chứng chỉ để chuyển sang **Riêng tư**. B làm mới thì chứng chỉ biến mất, địa chỉ ảnh cũ trả 404.

A lấy liên kết hồ sơ ở **Tổng quan → Xem trước hồ sơ → Sao chép liên kết**. Liên kết có dạng `/#member=<UUID>`, người mở phải đăng nhập.

## API

Tiền tố `/api/v1`, yêu cầu JWT.

| Phương thức và đường dẫn | Ý nghĩa |
|---|---|
| PUT `/credentials/{id}/public` `{"visible":true}` | Chỉ chủ, trả 204. Người khác, kể cả ADMIN, nhận 404 |
| GET `/profiles/{owner}/credentials?page=0` | Tối đa 8 thẻ mỗi trang, trả `items` và `hasNext`. Chưa xác minh thì `level`, `issuer`, `validUntil` là null và `pages` là 0 |
| GET `/profiles/{owner}/credentials/{id}/pages/{page}` | Ảnh PNG đã che, trang đầu là 1, không lưu cache. Mỗi lần mở đều kiểm tra lại quyền và hiệu lực |

## Cách làm

- Cột `tb.credential_document.is_public` là toàn bộ lựa chọn của chủ. `SharingService` đọc cột này, rồi hỏi `ProofHistory` xem bản che mới nhất có chứng thực còn hiệu lực không.
- Trước V50, chủ phải đợi duyệt xong rồi đồng ý lại sau mỗi lần chứng thực thay đổi. Lịch sử cũ còn trong `tb.profile_consent` để tra cứu, ứng dụng không có quyền đọc hay ghi bảng này nữa.
- Mỗi lần người khác xem ảnh thành công, hệ thống ghi `PREVIEW` vào nhật ký truy cập.

**Vì sao không cho công khai ảnh khi chưa duyệt?** Ảnh gốc có số hiệu, ngày sinh, chữ ký. Chỉ ảnh đã che và được ADMIN kiểm tra mới an toàn để người lạ xem.

**Vì sao người khác vẫn thấy chứng chỉ chưa xác minh?** Để chủ hồ sơ giới thiệu được ngay, còn nhãn **Chưa xác minh** cho người thuê biết chưa ai đối chiếu. Chứng chỉ chưa ký không mở được việc chuyên môn.
