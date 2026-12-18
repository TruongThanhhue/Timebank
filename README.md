# TimeBank · PR01

Bộ khung Java 21, Spring Boot 3.5.16 và Maven cho một ứng dụng gồm nhiều module nghiệp vụ. Module `example` minh họa cách tra cứu kỹ năng theo kiến trúc Hexagonal. Cùng một API có thể đọc từ bộ nhớ hoặc PostgreSQL 17.

## Chạy thử trong hai phút

Cần JDK 21 và Maven 3.9.x. Từ thư mục chứa `pom.xml`, chạy trong PowerShell hoặc terminal.

```powershell
mvn clean verify
java -jar target/timebank.jar --spring.profiles.active=example
```

Mở [tra cứu Java](http://127.0.0.1:8080/api/v1/examples/skills/JAVA) hoặc dùng một terminal khác.

```powershell
curl.exe -i http://127.0.0.1:8080/api/v1/examples/skills/JAVA
```

| Mã nhập vào | HTTP | Kết quả với profile `example` |
|---|---|---|
| `JAVA` | 200 | `{"code":"java","label":"Java"}` |
| `python` | 200 | `{"code":"python","label":"Python"}` |
| `unknown` | 404 | Mã đúng định dạng nhưng chưa có trong danh mục |
| `123` | 400 | Mã sai định dạng. Service dừng trước khi gọi kho dữ liệu. |

Ứng dụng chỉ lắng nghe trên `127.0.0.1`. Khi chạy không bật profile mẫu, đường dẫn trên trả 404. PR01 chưa có giao diện, đăng nhập hay API của F01–F15.

## Đọc mã theo thứ tự nào?

1. [SkillController](src/main/java/vn/edu/timebank/example/adapter/in/web/SkillController.java) nhận yêu cầu HTTP và gọi [GetSkillQuery](src/main/java/vn/edu/timebank/example/application/port/in/GetSkillQuery.java).
2. [GetSkillService](src/main/java/vn/edu/timebank/example/application/service/GetSkillService.java) chuẩn hóa mã qua [SkillCode](src/main/java/vn/edu/timebank/shared/domain/SkillCode.java), rồi hỏi [SkillCatalog](src/main/java/vn/edu/timebank/example/application/port/out/SkillCatalog.java).
3. [Cấu hình bộ nhớ](src/main/java/vn/edu/timebank/bootstrap/config/ExampleConfiguration.java) và [cấu hình PostgreSQL](src/main/java/vn/edu/timebank/bootstrap/config/ExamplePostgresConfiguration.java) chọn hai cách hiện thực cổng ra. Việc thay cách lưu trữ không làm thay đổi service hay controller.

## Tài liệu cho nhóm

- [Kiến trúc, sơ đồ luồng và bản đồ F01–F15](docs/architecture.md)
- [Quy trình thêm chức năng, kiểm thử PostgreSQL và gửi PR](docs/contributing.md)
- [Đề xuất dữ liệu chung và xử lý trùng migration](docs/shared-data.md)
- [Quy tắc ArchUnit chạy trong Maven](src/test/java/vn/edu/timebank/architecture/HexagonalArchitectureTest.java)

`mvn clean verify` kiểm tra kiến trúc, domain, service và API dùng bộ nhớ. Bài kiểm thử JDBC chỉ chạy khi bật `-Dtimebank.test.postgres=true` và cung cấp database thử nghiệm. Ứng dụng không tự tạo bảng hay chạy migration.
