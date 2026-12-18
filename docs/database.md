# TimeBank · PostgreSQL 17

PR02 dùng psql để nạp V1–V7 theo thứ tự. Chạy từ thư mục chứa pom.xml trong Git Bash, trên cụm PostgreSQL thử nghiệm riêng có sẵn unaccent và pg_trgm. Các lệnh sau tạo role cho toàn cụm và một database trống. Tài khoản postgres chỉ dùng để thiết lập môi trường thử và chạy kịch bản đổi role.

## Khởi tạo

```bash
export PATH="/c/Program Files/PostgreSQL/17/bin:$PATH"
db="timebank_pr02_$(date +%Y%m%d%H%M%S)"
pg=(-X -h 127.0.0.1 -U postgres -d "$db" -v ON_ERROR_STOP=1)
createdb -h 127.0.0.1 -U postgres -E UTF8 "$db"
echo "$db"
```

Chỉ chạy lệnh dưới đây một lần trên cụm thử mới. Nếu đã có đủ bảy role đúng cấu hình, bỏ qua bước này.

```bash
psql "${pg[@]}" -f ops/create_groups.sql
```

## Nạp schema và kiểm thử

Giữ nguyên cửa sổ Git Bash để dùng lại biến pg. Nếu có lỗi, dừng và kiểm tra tệp báo lỗi. Tránh chạy lại migration trên database đã nạp. Không bật Flyway đồng thời và không nạp fixture example-postgres.sql của PR01 vào đây.

```bash
(
  set -e
  for file in src/main/resources/db/migration/V[1-7]__*.sql; do
    psql "${pg[@]}" -f "$file"
  done
  psql "${pg[@]}" -f ops/grants.sql -f tests/scenarios.sql
)
```

V1 tạo thành viên, kỹ năng, tin việc và chứng thực. V2 thêm hợp đồng, ký quỹ và sổ cái. V3–V4 thêm tìm kiếm và công cụ trợ lý. V5 kiểm tra biên nhận EVM. V6–V7 thêm hồ sơ, ghép cặp và phiên chat.

Kịch bản kiểm thử dùng dữ liệu mô phỏng, in các thông báo PASS rồi ROLLBACK dữ liệu thử. Schema vẫn còn. Để chạy lại riêng kiểm thử, dùng `psql "${pg[@]}" -f tests/scenarios.sql`.

## Phân quyền

Các role NOLOGIN gồm tb_chatbot (chat), tb_backend (nghiệp vụ), tb_reviewer (duyệt chứng thực), tb_chain (đồng bộ sự kiện), tb_judge (phân xử), tb_timer (giải ngân tự động) và tb_indexer (lập chỉ mục). Xem ops/grants.sql để biết quyền chi tiết. Mỗi dịch vụ dùng tài khoản đăng nhập riêng và chỉ nhận role cần thiết.

F01 và F09 sẽ bổ sung quyền sau khi tạo bảng tương ứng. Dự kiến V8 cho xác thực và V9 cho hồ sơ nếu các số này còn trống khi merge.
