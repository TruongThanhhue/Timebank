# Hướng dẫn đóng góp

## Tạo một chức năng

Khi nhóm đã có nhánh `develop`, cập nhật nhánh này và tạo nhánh riêng. Ví dụ dưới đây áp dụng cho bản làm việc sạch. Trước khi ghép, kiểm tra số migration mới còn trống trên nhánh đích và nối tiếp số lớn nhất.

```powershell
git fetch origin
git switch -c feature/my-feature origin/develop --no-track
```

1. Tra [bản đồ module](architecture.md). Viết một ví dụ đầu vào, đầu ra và trường hợp từ chối của use case.
2. Bắt đầu từ `domain`. Viết test Java thuần. Đặt interface gọi từ bên ngoài trong `application/port/in` và các nhu cầu lưu trữ trong `application/port/out`.
3. Hiện thực use case ở `application/service`. Truyền cổng ra qua constructor. Dùng fake để kiểm tra nghiệp vụ độc lập.
4. Thêm adapter vào và ra. Giữ DTO HTTP, SQL và mã SDK trong adapter tương ứng. Nối các đối tượng ở `bootstrap/config`. Nếu cần giao dịch, bọc cổng vào như `TransactionalSkillQuery`.
5. Soát [quy ước dữ liệu](shared-data.md) trước khi thêm migration. Thống nhất quyền, chủ bảng, mã lỗi và cách các module khác đọc dữ liệu.
6. Chạy `Test_F01_F09.cmd` trên Windows hoặc `mvn clean verify` trong môi trường Maven đã cấu hình rồi xem `git diff --cached --stat` trước khi commit. Chỉ đưa các tệp thuộc phạm vi PR vào Git.

### Khi đưa các nhánh hiện có vào

- **Tùng, F01/F09/F07.** Giữ lõi Java thuần. Với phương thức trả trực tiếp `List<Skill>` từ domain riêng, đổi sang DTO danh mục trong cổng vào. Nếu controller nhận `WorkMode` hoặc `PartyRole` từ shared domain, để cổng vào hoặc lớp ánh xạ của application chuyển dữ liệu HTTP sang kiểu nghiệp vụ. Các lớp cấu hình chung nằm ở `bootstrap`.
- **F10/F11/F13.** Đưa client AI vào `assistant/adapter/out/ai` và xử lý ảnh vào `verification/adapter/out/files`. PR10 có [cổng ký và nhật ký](credential-signing.md). Adapter của F12 và F13 gọi `VerifiedJobs` khi ứng tuyển và giữ tiền cho việc chuyên môn. Chuyển SQL ký quỹ qua cổng ra của `escrow`. Giữ tính nguyên tử, ràng buộc và test SQL hiện có khi tách module.
- Nếu thay mẫu tra cứu bằng module thực, cập nhật các test cho module mới trước khi xóa `example`. Giữ các luật ArchUnit để bảo vệ toàn dự án.

## Kiểm tra PostgreSQL 17

Chạy `Test_F01_F09.cmd` từ thư mục gốc. Script gọi `tools/identity.ps1` trong tiến trình PowerShell riêng. Nếu đã có thư viện Maven trong dự án, có thể dùng `powershell.exe -NoProfile -File .\tools\identity.ps1 -Offline`. Xem [cấu hình và cách chạy demo](../README.md).

Script tạo database thử riêng cho `example-postgres`, dùng nhãn `Java (PostgreSQL)` để phân biệt với `Java` trong bộ nhớ. Cụm thử cũng có database nghiệp vụ với đủ mọi migration, hai tài khoản thử riêng cho `tb_backend` và `tb_signer`. Mọi yêu cầu HTTP của `IdentityHttpTest` đi qua lớp bảo mật và JDBC. Script tạo dữ liệu kiểm tra nâng cấp, mô phỏng một lỗi khi tạo hồ sơ và chạy thử JAR.

Không chạy fixture của `tests/` hay `src/test/resources/example-postgres.sql` trên database dùng lâu dài. Cách cài và nâng cấp database nhóm có trong [database.md](database.md).

## Checklist review

- [ ] Module và phạm vi khớp nhiệm vụ. Không đưa API key, file build, cache hoặc cấu hình đăng nhập vào Git.
- [ ] Có test cho thành công, đầu vào sai, dữ liệu thiếu và các điều kiện phân quyền liên quan.
- [ ] Kiểm tra ArchUnit đạt. Nếu có cập nhật database, đã chạy test tích hợp tương ứng.
- [ ] Mô tả PR nêu thay đổi API, tác động đến nhóm và những trường hợp chưa kiểm thử.
- [ ] Có thành viên phụ trách phần liên quan review trước khi merge vào `develop`.
