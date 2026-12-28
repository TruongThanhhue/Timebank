# Kiến trúc TimeBank

Ứng dụng dùng một tiến trình Spring Boot, đóng gói thành một JAR. Mỗi module nghiệp vụ sở hữu quy tắc, ca sử dụng và các cổng giao tiếp của mình. Một package trong Java đại diện cho một module logic. Maven biên dịch cả ứng dụng và ArchUnit kiểm tra ranh giới giữa các package.

## Một yêu cầu đi qua những đâu?

Sơ đồ thể hiện **chiều phụ thuộc mã nguồn**. Mũi tên nét đứt chỉ lớp triển khai một interface. Khi chạy, service gọi đối tượng được truyền qua `SkillCatalog`.

```mermaid
flowchart LR
  Web["SkillController"] --> In["GetSkillQuery"]
  Tx["TransactionalSkillQuery"] -.->|implements| In
  Tx -->|ủy quyền| In
  Service["GetSkillService"] -.->|implements| In
  Service --> Model["SkillCode · CatalogSkill"]
  Service --> Out["SkillCatalog"]
  Memory["InMemorySkillCatalog"] -.->|implements| Out
  Jdbc["JdbcSkillCatalog"] -.->|implements| Out
  Jdbc --> DB[("PostgreSQL · tb.skill")]
```

Khi nhận `GET /api/v1/examples/skills/JAVA`, controller lấy chuỗi `JAVA` từ đường dẫn. Service chuyển thành `java` và kiểm tra định dạng. Mã hợp lệ phải bắt đầu bằng chữ cái, dài 1–40 ký tự và chỉ gồm chữ thường ASCII, chữ số, gạch ngang hoặc gạch dưới. Adapter nhận một `SkillCode` đã hợp lệ. Domain từ chối nhãn rỗng. Service chỉ trả `SkillView(code, label)`. Controller quyết định mã HTTP.

| Chế độ | Đối tượng nhận lệnh theo thứ tự lúc chạy |
|---|---|
| `example` | Controller → GetSkillService → InMemorySkillCatalog |
| `example-postgres` | Controller → proxy giao dịch → TransactionalSkillQuery → GetSkillService → JdbcSkillCatalog → PostgreSQL |
| Không bật mẫu | Không đăng ký controller và các bean mẫu |

`bootstrap/config` là nơi Spring ghép các đối tượng. Profile PostgreSQL dùng giao dịch chỉ đọc với cùng một DataSource cho transaction manager và JdbcTemplate. Nếu bật cả hai profile, cấu hình PostgreSQL được ưu tiên. `DriverManagerDataSource` phù hợp cho minh họa cục bộ. Khi tích hợp với pool của nhóm, cấu hình lại bean và quyền truy cập trong bootstrap.

## Trách nhiệm từng package

Mọi đường dẫn dưới đây bắt đầu từ `src/main/java/vn/edu/timebank/`.

| Package | Đặt gì tại đây | Ví dụ |
|---|---|---|
| `shared/domain` | Kiểu giá trị ổn định được nhiều chức năng dùng cùng nghĩa | `SkillCode` |
| `<module>/domain` | Quy tắc, đối tượng nghiệp vụ và điều kiện hợp lệ | `CatalogSkill` |
| `<module>/application/port/in` | Interface mà bên gọi được phép sử dụng, dữ liệu vào/ra và lỗi công khai | `GetSkillQuery.SkillView` |
| `<module>/application/port/out` | Hợp đồng mô tả dữ liệu hoặc tác vụ mà service cần từ bên ngoài | `SkillCatalog` |
| `<module>/application/service` | Điều phối nghiệp vụ và gọi cổng ra qua constructor | `GetSkillService` |
| `<module>/adapter/in/web` | Chuyển HTTP thành lời gọi qua cổng vào, ánh xạ phản hồi | `SkillController` |
| `<module>/adapter/out` | Hiện thực cổng ra bằng JDBC, bộ nhớ, RPC hoặc API module khác | `JdbcSkillCatalog` |
| `<module>/infrastructure` | Bọc ca sử dụng bằng cơ chế kỹ thuật như giao dịch | `TransactionalSkillQuery` |
| `bootstrap/config` | Chọn triển khai và ghép đối tượng theo môi trường | `ExamplePostgresConfiguration` |

### Giao tiếp giữa hai module

Ví dụ F07 muốn biết hợp đồng đã hoàn thành hay chưa. `trust` định nghĩa `ContractLookupPort` trong cổng ra của chính nó. `trust/adapter/out/contract` gọi cổng vào mà `contract` công bố và chuyển kết quả về mô hình của `trust`. Service F07 chỉ biết `ContractLookupPort`. Thay đổi cách F14 lưu hợp đồng không buộc F07 sửa quy tắc tính điểm.

Nếu phải đọc SQL dùng chung, cô lập truy vấn trong adapter đọc, chốt các cột cần thiết và quyền với chủ bảng. F07 hiện làm theo cách này: kiểm tra hợp đồng và lưu đánh giá phải nằm trong một giao dịch, nên `trust` đọc view `tb.rating_board`. ArchUnit kiểm tra phụ thuộc Java, không kiểm tra nội dung câu SQL hay quyền PostgreSQL.

## Bản đồ chức năng đề xuất

| Mã | Package | Phạm vi |
|---|---|---|
| F01, F09 | `identity` | Tài khoản, xác thực và hồ sơ thành viên |
| F02 | `matching` | [Tìm kiếm, ghép cặp](matching.md) |
| F03 | `negotiation` | Chat thương lượng |
| F04 | `scheduling` | Lịch rảnh và đặt lịch |
| F05 | `reward` | [Ưu đãi, quà tặng](rewards.md) |
| F06 | `ledger` | Bút toán kép, sao kê |
| F07 | `trust` | [Đánh giá và uy tín](ratings.md) |
| F08 | `dispute` | Tố cáo, xử lý tranh chấp |
| F09 | `portfolio` | [Ảnh đại diện, ảnh bìa, CV và công việc trong hồ sơ](profile.md) |
| F10 | `assistant` | Chatbot, gợi ý theo tài khoản |
| F11 | `verification` | [Bản che và xét duyệt](credential-review.md). [Ký Ed25519 và kiểm tra chuỗi sự kiện SHA-256](credential-signing.md). [Riêng tư hoặc công khai theo lựa chọn của chủ](credential-profile.md) |
| F12 | `job` | Tin việc và ứng tuyển |
| F13 | `escrow` | Ký quỹ, hoàn tiền và quyết toán |
| F14 | `contract` | [Hợp đồng và nghiệm thu](contract.md) |
| F15 | `notification` | Thông báo, giám sát gian lận |

Nhóm tạo package khi bắt đầu chức năng. `example` chỉ minh họa kiến trúc, không sở hữu danh mục kỹ năng của F09 hay chứng thực F11. `shared/domain` chỉ chứa phần có ý nghĩa thống nhất giữa các module.

## Giới hạn kích thước request

`bootstrap/config/BodyLimitFilter` đứng trước mọi lớp khác, xem độ dài request khai báo: JSON tối đa 256 KB, tệp kết quả 2 MB, ảnh hồ sơ và CV 3 MB, tệp chứng chỉ 6 MB. Quá hạn hoặc không khai báo độ dài thì trả `413 BODY_TOO_LARGE` khi chưa đọc phần thân, nên không tốn bộ nhớ. `UploadLimitFilter` đứng sau lớp đăng nhập, giữ cho mỗi người chỉ gửi 2 tệp cùng lúc (chứng chỉ, ảnh tố cáo, ảnh hồ sơ, CV).

## Lỗi trả về

Mọi lỗi của controller đi qua `bootstrap/config/ApiExceptionHandler` và có cùng dạng `{"code","message"}`, kể cả lỗi do Spring bắt như thiếu tham số (`BAD_REQUEST`), sai phương thức (`METHOD_NOT_ALLOWED`) hay sai loại nội dung (`UNSUPPORTED_MEDIA_TYPE`).

## Ranh giới được kiểm tra tự động

[HexagonalArchitectureTest](../src/test/java/vn/edu/timebank/architecture/HexagonalArchitectureTest.java) quét các lớp production khi chạy Maven. ArchUnit không nhìn thấy SQL, nên [SqlOwnershipTest](../src/test/java/vn/edu/timebank/architecture/SqlOwnershipTest.java) đọc tên bảng trong mã nguồn: bảng nào nhiều module cùng dùng phải có trong danh sách của test đó.

- Domain và application dùng các gói Java cơ bản đã liệt kê trong test. Spring, JDBC, JPA và client mạng nằm bên ngoài hai lớp này.
- Cổng vào có thể dùng kiểu trong `shared/domain`. Dữ liệu domain riêng cần được chuyển thành DTO công khai. Cổng ra có thể dùng domain của module sở hữu nó.
- Controller gọi cổng vào. Adapter ra không gọi service cụ thể, controller hay lớp giao dịch. Lớp giao dịch không phụ thuộc adapter cụ thể.
- Chỉ adapter ra được gọi cổng vào của module khác. Module không được gọi ngược vào bootstrap. Không tạo vòng phụ thuộc giữa các module.
- Mã nghiệp vụ phải thuộc một trong các package quy định. Tại gốc chỉ có `TimeBankApplication`.

Ví dụ, thêm trường `JdbcTemplate` vào `example/domain/CatalogSkill` sẽ làm kiểm thử kiến trúc thất bại. Đưa truy vấn xuống `adapter/out/jdbc` và truyền dữ liệu đã ánh xạ vào domain để khắc phục.
