# PR10 · Ký và xác minh chứng thực kỹ năng F11

**ADMIN duyệt minh chứng ở PR09, sau đó thực hiện một thao tác riêng để cấp chứng thực.** Chữ ký của TimeBank xác nhận quyết định dựa trên hồ sơ đã duyệt. Để xác nhận chứng chỉ gốc do trường hoặc trung tâm phát hành, ADMIN vẫn phải đối chiếu với đơn vị cấp.

## Dùng thử

1. Chạy [kiểm thử trình duyệt](frontend.md) trên cụm PostgreSQL tạm. Script tự tạo hai vai trò, một cặp khóa và thư mục đối chiếu riêng cho lần chạy. Mở ảnh `.runtime/ui-proof-admin.png`, `ui-proof-owner.png` và `ui-proof-mobile.png`. Demo thông thường không cài sẵn tài khoản ADMIN.
2. Trên hệ thống đã cấu hình, chủ hồ sơ gửi [bản che](credential-review.md). ADMIN khác chủ đối chiếu đủ các trang, xác nhận cả hai tiêu chí, ghi đơn vị cấp và ngày hết hạn.
3. Sau khi duyệt, ADMIN chọn **Ký và cấp chứng thực**. Có thể mở lại hồ sơ đã duyệt ở **Xem chứng thực**. Chủ sở hữu có thể kiểm tra hiệu lực, mã chứng thực, phiên bản khóa, số thứ tự sự kiện, thời gian và mã băm.
4. ADMIN ghi lý do khi đình chỉ, khôi phục hoặc thu hồi. Chủ hồ sơ thấy lý do gần nhất, tránh ghi thông tin cá nhân. Thu hồi là quyết định cuối cùng. Muốn cấp lại phải thẩm định hồ sơ mới.
5. Ảnh đã che mặc định riêng tư. Bản gốc chỉ dành cho chủ và ADMIN. F09 sử dụng mức cao nhất còn hiệu lực từ `tb.verified_skill` khi đọc hồ sơ, tách khỏi mức tự khai 1–5. [PR11](credential-profile.md) cho chủ chọn chia sẻ ảnh đã che.

| Trạng thái | Cho phép nhận việc phù hợp | Thao tác tiếp |
|---|---|---|
| UNISSUED | Không | Cấp nếu còn hạn |
| ACTIVE | Có, đúng kỹ năng và đủ cấp | Đình chỉ hoặc thu hồi |
| SUSPENDED | Không | Khôi phục hoặc thu hồi khi còn hạn |
| REVOKED | Không | Kết thúc |
| EXPIRED | Không | Nộp hồ sơ mới |

Hạn có hiệu lực đến hết ngày trên chứng chỉ theo giờ Việt Nam. Ví dụ, ngày 31/12/2099 hết hiệu lực từ 00:00 ngày 01/01/2100 ở Việt Nam. Hết hạn được tính khi đọc, không cần tác vụ định kỳ.

## Hợp đồng API

- `GET /api/v1/credentials/{id}/proof` yêu cầu JWT của chủ hoặc ADMIN. Máy chủ kiểm tra chuỗi và mốc độc lập. Trả 404 cho người khác, 409 nếu hồ sơ chưa được duyệt.
- `POST /api/v1/credentials/{id}/proof` chỉ dành cho ADMIN khác chủ. Lấy `revision` từ quyết định xét duyệt và `expectedSequence` từ lần GET gần nhất của chính chứng thực đó. Máy chủ tự lấy danh tính, kỹ năng, cấp độ, đơn vị cấp, ngày hết hạn và các mã băm từ hồ sơ. Ví dụ cho lần cấp đầu tiên của bản v2.

```json
{"revision":2,"expectedSequence":0,"action":"ISSUE","reason":""}
```

Các thao tác tiếp theo dùng `SUSPEND`, `RESUME` hoặc `REVOKE` và lý do 1–300 ký tự. Nếu nhận 409, đọc lại trạng thái trước khi quyết định. Mã 503 với `PROOF_INTEGRITY` báo việc đối chiếu thất bại. Dừng sử dụng chứng thực và kiểm tra mốc lưu, khóa cùng dữ liệu.

## Phân lớp và lưu trữ

- Cổng vào `ProofUseCase` và `VerifiedJobs` đi qua lớp giao dịch `TransactionalProofs`. `ProofService` áp dụng chính sách sở hữu và quy tắc của `Proof`. Các cổng ra `ProofLedger`, `ProofSignatures`, `ProofCheckpoints` lần lượt có adapter PostgreSQL, Java 21 và hệ thống tệp.
- Mỗi chứng thực gắn một phiên bản đã duyệt. Mỗi sự kiện có chữ ký Ed25519 theo [dịch vụ chữ ký Java 21](https://docs.oracle.com/en/java/javase/21/security/oracle-providers.html) và [RFC 8032](https://www.rfc-editor.org/rfc/rfc8032.html). Khóa thuộc TimeBank. ID của ADMIN thực hiện thao tác nằm trong nội dung ký.
- Xem `Proof.Entry.payload()` để biết thứ tự trường chính xác. Chuỗi UTF-8 bắt đầu bằng `TimeBank/F11/v1`. Tên đơn vị cấp và lý do dùng Base64. Nội dung gồm thứ tự toàn cục, mã băm trước, mã chứng thực, phiên bản, hồ sơ, chủ, kỹ năng, cấp, SHA-256 bản gốc và tập mã băm trang đã che theo thứ tự, người duyệt, đơn vị, hạn, hành động, người thao tác, thời điểm và phiên bản khóa.
- Mã sự kiện là SHA-256 của nội dung đã ký nối với 64 byte chữ ký. Sự kiện đầu dùng 32 byte 0 làm mã trước. Mỗi sự kiện tiếp theo ký cả mã băm trước. Chuỗi toàn hệ thống nằm ở `tb.proof_event`. Mốc số N lưu mã băm trong tệp `N.head` ngoài PostgreSQL.
- Việc xác minh đối chiếu metadata và mã băm đã lưu. Khi mở tệp, cơ chế của PR08 và PR09 kiểm tra nội dung đã mã hóa. Việc đọc trạng thái không giải mã lại từng trang.

## Điều kiện ứng tuyển và giữ tiền

Việc cấp 0 vẫn chạy qua hàm V1/V2 mà không cần chứng thực. Với việc chuyên môn, adapter của F12/F13 gọi `VerifiedJobs.apply(worker, job)` hoặc `VerifiedJobs.hold(request, employer, job, worker)` bằng danh tính đã xác thực. Đây là cổng nội bộ, chưa có API việc làm mới.

Trong cùng giao dịch, Java giữ [khóa tư vấn PostgreSQL](https://www.postgresql.org/docs/17/explicit-locking.html) chia sẻ, đọc lại lịch sử, kiểm tra chữ ký bằng khóa công khai tin cậy và so sánh các mốc. Hàm `tb.verified_job` đối chiếu đầu chuỗi và cho phép đúng lời gọi trong giao dịch. `tb.require_skill` chọn chứng thực hợp lệ có hạn xa nhất cho đúng kỹ năng và đủ cấp. Ghi sự kiện dùng khóa độc quyền tương ứng. Chỉ tài khoản ký có quyền gọi hai hàm đặc quyền. PostgreSQL tin kết quả do dịch vụ Java kiểm tra. Không cấp tài khoản ký cho frontend, chatbot hoặc dịch vụ khác.

Ví dụ, người dùng tự khai Java 5/5 và có chứng thực Java 2/3 có thể ứng tuyển cấp 2, chưa đủ cấp 3. Nếu bị thu hồi trước khi giữ tiền, hệ thống kiểm tra lại và tìm chứng thực thay thế. Nếu không có, giao dịch dừng. Hợp đồng đã lập vẫn lưu ID của chứng thực tại thời điểm ký. Chỉ dùng view `tb.verified_skill` cho hiển thị và gợi ý. View này không tự chạy Ed25519.

## Triển khai có lưu dữ liệu

Cài [V13 và tài khoản ký riêng](database.md). Lấy giá trị thực từ kho bí mật khi chạy. Không đưa khóa vào Git, tệp cấu hình mẫu, log hoặc mô tả PR.

| Biến | Giá trị |
|---|---|
| PROOF_DB_USER, PROOF_DB_PASSWORD | Tài khoản riêng thuộc nhóm tb_signer, cùng database với nghiệp vụ |
| PROOF_KEY_ID | Tên phiên bản khóa đang ký, ví dụ v1 |
| PROOF_PRIVATE_KEY | Khóa riêng Ed25519 dạng PKCS#8 DER, Base64 một dòng |
| PROOF_PUBLIC_KEYS | Danh sách tin cậy theo mẫu `v1:BASE64_X509_DER,v2:BASE64_X509_DER` |
| PROOF_CHECKPOINT_DIR | Đường dẫn tuyệt đối tới thư mục đã tạo, dùng riêng cho một database và chia sẻ nhất quán giữa các instance |

Khóa ký độc lập với khóa JWT và khóa mã hóa tệp. Khi thay khóa, giữ khóa công khai lịch sử để xác minh sự kiện cũ. Mất khóa công khai có thể chặn việc xác minh toàn chuỗi. Triển khai thật cần quy trình quản lý, sao lưu, luân chuyển và xử lý sự cố khóa.

**Giới hạn của bản thử nghiệm**

- Mỗi lần kiểm tra đọc lại toàn bộ chuỗi và các mốc. Chi phí tăng theo số sự kiện. Cần đo tải trước khi mở rộng.
- Adapter tệp tạo mốc mới trước khi PostgreSQL commit. Hai nơi lưu không có giao dịch chung. Nếu ghi tệp thành công nhưng commit thất bại, mốc dư sẽ chặn xác minh. Dừng ghi, lưu bản sao hai phía, đối chiếu với bản sao lưu tin cậy rồi phục hồi nhất quán. Không tự động tái tạo mốc từ database đang có nghi vấn.
- Thư mục cùng máy chỉ tách dữ liệu khỏi PostgreSQL. Để bảo vệ trước người có quyền sửa cả hai nơi, cần kho mốc độc lập có quyền chỉ thêm và chính sách lưu giữ. PostgreSQL và thư mục thử trong script đều bị dọn sau khi chạy.
- Bài thử dùng tài liệu giả, bỏ qua ClamAV thật. Chưa thử kho khóa phần cứng, lưu trữ mốc độc lập trên hạ tầng thật hay tải lớn.
