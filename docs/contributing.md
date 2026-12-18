# Hướng dẫn đóng góp

## Tạo một chức năng

Khi nhóm đã có nhánh `develop`, cập nhật nhánh này và tạo nhánh riêng. Ví dụ bên dưới dành cho F01 trên một bản làm việc sạch.

```powershell
git fetch origin
git switch -c feature/authentication origin/develop --no-track
```

1. Tra [bản đồ module](architecture.md). Viết một ví dụ đầu vào, đầu ra và trường hợp từ chối của use case.
2. Bắt đầu từ `domain`. Viết test Java thuần. Đặt interface gọi từ bên ngoài trong `application/port/in` và các nhu cầu lưu trữ trong `application/port/out`.
3. Hiện thực use case ở `application/service`. Truyền cổng ra qua constructor. Dùng fake để kiểm tra nghiệp vụ độc lập.
4. Thêm adapter vào và ra. Giữ DTO HTTP, SQL và mã SDK trong adapter tương ứng. Nối các đối tượng ở `bootstrap/config`. Nếu cần giao dịch, bọc cổng vào như `TransactionalSkillQuery`.
5. Soát [quy ước dữ liệu](shared-data.md) trước khi thêm migration. Thống nhất quyền, chủ bảng, mã lỗi và cách các module khác đọc dữ liệu.
6. Chạy `mvn clean verify` rồi xem `git diff --cached --stat` trước khi commit. Chỉ đưa các tệp thuộc phạm vi PR vào Git.

### Khi đưa các nhánh hiện có vào

- **Tùng, F01/F09/F07.** Giữ lõi Java thuần. Với phương thức trả trực tiếp `List<Skill>` từ domain riêng, đổi sang DTO danh mục trong cổng vào. Nếu controller nhận `WorkMode` hoặc `PartyRole` từ shared domain, để cổng vào hoặc lớp ánh xạ của application chuyển dữ liệu HTTP sang kiểu nghiệp vụ. Các lớp cấu hình chung nằm ở `bootstrap`.
- **F10/F11/F13.** Đưa client AI vào `assistant/adapter/out/ai` và adapter blockchain vào `verification/adapter/out/blockchain`. Chuyển SQL ký quỹ qua cổng ra của `escrow`. Giữ tính nguyên tử, ràng buộc và test SQL hiện có khi tách module.
- Nếu thay mẫu tra cứu bằng module thực, cập nhật các test cho module mới trước khi xóa `example`. Giữ các luật ArchUnit để bảo vệ toàn dự án.

## Kiểm tra PostgreSQL 17

Bài test dùng nhãn `Java (PostgreSQL)` khác với nhãn `Java` trong bộ nhớ. Điều này giúp phát hiện cấu hình chọn nhầm adapter. Bài test chỉ đọc dữ liệu. Tệp SQL tạo dữ liệu dành riêng cho **database thử nghiệm mới và trống**. Tránh chạy nó trên database nhóm.

Tạo một database tạm với tài khoản cục bộ có quyền tạo database. Thay tên người dùng, cổng hoặc tên database bên dưới nếu cần.

```powershell
createdb -h 127.0.0.1 -p 5432 -U postgres timebank_pr01_test
psql -X -h 127.0.0.1 -p 5432 -U postgres -d timebank_pr01_test -v ON_ERROR_STOP=1 -f src/test/resources/example-postgres.sql
```

Dùng tài khoản thử nghiệm có quyền USAGE trên schema `tb` và SELECT trên `tb.skill`. Cung cấp thông tin cho phiên PowerShell hiện tại. Dùng mật khẩu của tài khoản thử nghiệm cục bộ, không lưu trong source.

```powershell
$env:TB_EXAMPLE_URL = 'jdbc:postgresql://127.0.0.1:5432/timebank_pr01_test'
$login = Get-Credential -Message 'Tài khoản đọc dữ liệu mẫu'
$env:TB_EXAMPLE_USER = $login.UserName
$env:TB_EXAMPLE_PASSWORD = $login.GetNetworkCredential().Password
try {
    mvn "-Dtimebank.test.postgres=true" clean verify
    if ($LASTEXITCODE -ne 0) { throw 'Kiểm thử thất bại' }
    java -jar target/timebank.jar --spring.profiles.active=example-postgres
} finally {
    Remove-Item Env:TB_EXAMPLE_PASSWORD
}
```

Gọi `GET /api/v1/examples/skills/java`. Kết quả phải chứa nhãn `Java (PostgreSQL)`. Dừng máy chủ bằng Ctrl+C. Tệp `src/test/resources/example-postgres.sql` không tham gia migration và không đóng gói vào JAR production.

## Checklist review

- [ ] Module và phạm vi khớp nhiệm vụ. Không đưa API key, file build, cache hoặc cấu hình đăng nhập vào Git.
- [ ] Có test cho thành công, đầu vào sai, dữ liệu thiếu và các điều kiện phân quyền liên quan.
- [ ] Kiểm tra ArchUnit đạt. Nếu có cập nhật database, đã chạy test tích hợp tương ứng.
- [ ] Mô tả PR nêu thay đổi API, tác động đến nhóm và những trường hợp chưa kiểm thử.
- [ ] Có thành viên phụ trách phần liên quan review trước khi merge vào `develop`.
