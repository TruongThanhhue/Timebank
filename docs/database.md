# PostgreSQL 17 · TimeBank

Bản tích hợp dùng psql cho mọi migration trong `src/main/resources/db/migration`. Ứng dụng tắt Flyway và khởi tạo SQL tự động. Để thử nhanh, chạy `Test_F01_F09.cmd` trên Windows. Script tạo cụm PostgreSQL tạm dưới `.runtime` và tự dọn khi kết thúc. Các bước bên dưới dành cho database cần lưu lâu dài.

## Database mới

Chuẩn bị PostgreSQL 17 hỗ trợ `unaccent` và `pg_trgm`. Từ thư mục gốc, dùng Git Bash với tài khoản có quyền tạo database, role và extension. Chỉ tạo tám nhóm NOLOGIN một lần cho mỗi cụm. Bỏ lệnh chạy `ops/create_groups.sql` nếu đã có đủ nhóm.

```bash
export PATH="/c/Program Files/PostgreSQL/17/bin:$PATH"
db=timebank
pg=(-X -h 127.0.0.1 -U postgres -d "$db" -v ON_ERROR_STOP=1)
(
  set -e
  # Lấy mọi migration theo thứ tự số. Thiếu hoặc trùng số thì dừng khi chưa chạy gì.
  mapfile -t files < <(printf '%s\n' src/main/resources/db/migration/V*__*.sql | sort -V)
  for i in "${!files[@]}"; do
    [[ ${files[i]} == */V$((i + 1))__* ]] || { echo "Thiếu hoặc trùng số ở V$((i + 1))" >&2; exit 1; }
  done
  createdb -h 127.0.0.1 -U postgres -E UTF8 "$db"
  psql "${pg[@]}" -1 -f ops/create_groups.sql
  for file in "${files[@]}"; do psql "${pg[@]}" -1 -f "$file"; done
  psql "${pg[@]}" -1 -f ops/grants.sql
  echo "Đã cài V1 đến V${#files[@]} và cấp quyền"
)
```

## Database đã dùng V7 hoặc V8

Sao lưu và đối chiếu phiên bản đã cài. Dùng đúng tài khoản chủ sở hữu schema. Các lệnh giả định đã tạo đủ bảy nhóm và dùng biến `pg` như trên.

- Nếu đã chạy V7, nạp V8 bằng `psql "${pg[@]}" -1 -f src/main/resources/db/migration/V8__authentication.sql`.
- Khi đã có V8, cài V9, sau đó tiếp tục từ V10 tới bản mới nhất theo các bước bên dưới. Chỉ chạy `ops/grants.sql` sau migration cuối cùng.

```bash
psql "${pg[@]}" -1 -f src/main/resources/db/migration/V9__identity_profiles.sql
```

V9 thêm dấu phiên, trường giới thiệu, thời điểm sửa hồ sơ, nhóm kỹ năng, danh mục ban đầu và bảng mức tự khai. Hồ sơ đã có được giữ nguyên. Kỹ năng trùng mã giữ nhãn cũ và nhận nhóm tương ứng. Người dùng đăng nhập lại sau nâng cấp. Không nạp V2 hoặc V7 riêng trong bộ ZIP của Tùng vào schema này. Tránh chạy lại migration đã cài.

Thành viên có từ V7 chưa có tài khoản đăng nhập, nhưng ví và lịch sử của họ vẫn còn. Sau khi cài tới bản mới nhất, nối từng người với email của họ bằng `ops/link-member.sql` (cách chạy ghi trong tệp). Người đó bấm **Quên mật khẩu** để tự đặt mật khẩu.

## Database đã dùng V9: cài V10 (phân quyền)

Sao lưu trước. Chạy bằng tài khoản chủ sở hữu schema, không phải tài khoản ứng dụng.

```bash
psql "${pg[@]}" -1 -f src/main/resources/db/migration/V10__account_roles.sql
```

V10 thêm cột `tb.account.role` (mặc định `USER`, chỉ nhận `USER` hoặc `ADMIN`). Tài khoản đã có giữ nguyên dữ liệu và thành `USER`. Trigger `account_new_must_be_user` chặn tạo tài khoản mới với vai trò khác `USER`. Trigger `invalidate_sessions_on_role_change` dùng lại `tb.rotate_session_stamp()` của V9: khi vai trò thật sự đổi, mọi JWT cũ của tài khoản đó mất hiệu lực. Ứng dụng chỉ **đọc** `role`; không có quyền INSERT hoặc UPDATE cột này. JWT cấp trước V10 vẫn dùng được đến khi hết hạn vì vai trò luôn lấy từ database.

## Nâng cấp từ V10 lên V11

Sao lưu trước khi nâng cấp. Dùng biến `pg` ở trên với tài khoản chủ schema. Chạy tiếp tới migration mới nhất trước khi dùng bộ cấp quyền mới.

```bash
psql "${pg[@]}" -1 -f src/main/resources/db/migration/V11__credential_upload.sql
```

V11 thêm hồ sơ chứng chỉ, tệp mã hóa và nhật ký.

## Nâng cấp từ V11 lên V12

Sao lưu database, giữ nguyên khóa mã hóa của V11 và dùng biến `pg` ở trên. Chạy bằng chủ schema.

```bash
psql "${pg[@]}" -1 -f src/main/resources/db/migration/V12__credential_review.sql
```

V12 bổ sung các phiên bản, ảnh đã che, lần gửi và quyết định duyệt. Tài liệu V11 cũ bắt đầu ở trạng thái xét duyệt NEW. Mỗi lần tải tạo hồ sơ mới. Bản gốc ở phiên bản 1. Xem [khóa lưu trữ và dịch vụ quét tệp](credential-upload.md) trước khi nhận tài liệu.

## Nâng cấp từ V12 lên V13

Sao lưu trước. Dừng đồng bộ EVM. Nếu cụm cũ chỉ có bảy nhóm, DBA tạo thêm nhóm `CREATE ROLE tb_signer NOLOGIN;` đúng một lần. Từ Git Bash, dùng chủ schema chạy V13 tới migration mới nhất rồi chạy bộ quyền trước khi khởi động ứng dụng.

```bash
psql "${pg[@]}" -1 -f src/main/resources/db/migration/V13__credential_signing.sql
```

V13 giữ chứng thực EVM và liên kết hợp đồng để tra cứu. Các chứng thực cũ hết quyền cho việc mới, kể cả hồ sơ đã ứng tuyển và chưa ký hợp đồng. Cần duyệt và ký theo quy trình mới để đủ điều kiện. Hồ sơ V12 đã duyệt có thể ký ngay khi còn hạn. Tạo tài khoản ký riêng bằng psql nếu chưa có.

```sql
CREATE ROLE proof_app LOGIN INHERIT IN ROLE tb_signer;
\password proof_app
```

Xem [cấu hình ký và lưu mốc đối chiếu](credential-signing.md). Mỗi lần nâng cấp chỉ chạy các phiên bản còn thiếu.

## Nâng cấp từ V13 lên V14

Sao lưu database, giữ nguyên khóa mã hóa, khóa ký và mốc đối chiếu. Với tài khoản chủ schema, dùng biến `pg` ở trên và chạy một lần từ Git Bash.

```bash
psql "${pg[@]}" -1 -f src/main/resources/db/migration/V14__credential_profile.sql
```

Mọi hồ sơ cũ mặc định không chia sẻ ảnh. Bảng `tb.profile_consent` lưu lịch sử lựa chọn của chủ. View `tb.shared_credential` lọc các ứng viên còn hiệu lực trước khi Java kiểm tra chữ ký và mốc đối chiếu. Từ V50 thay bằng cờ công khai, xem [quy tắc hiện tại](credential-profile.md). V14 không cần thêm tài khoản database.

## Nâng cấp từ V14 lên V15

Trước khi nâng cấp, sao lưu database và kiểm tra số V15 còn trống. Dùng tài khoản chủ schema. Chạy một lần rồi tiếp tục với V16 và V17.

```bash
psql "${pg[@]}" -1 -f src/main/resources/db/migration/V15__smart_scheduling.sql
```

F04 thêm lịch hẹn và nhật ký, mở rộng cách tính giờ rảnh của V6 và đồng bộ thao tác cập nhật lịch rảnh với F10. Xem [hướng dẫn F04](scheduling.md). Không chạy lại migration cũ trên database đã có dữ liệu.

## Nâng cấp từ V15 lên V16

Sao lưu trước và xác nhận V16 chưa được sử dụng. Dùng chủ schema với biến `pg` ở phần database mới.

```bash
psql "${pg[@]}" -1 -f src/main/resources/db/migration/V16__job_applications.sql
```

V16 mở rộng tin V1 và thêm dữ liệu xét đơn cho F12. Tin cũ giữ hạn trống và tiếp tục dùng luồng trước đó. Cả hai vai trò `tb_backend` và `tb_signer` cần quyền gọi hàm giữ suất. Xem [API và chính sách F12](jobs.md). Khi dùng demo, script tự thực hiện các bước này trong database tạm.

## Nâng cấp từ V16 lên V17

Sao lưu và chạy một lần bằng chủ schema với biến `pg` ở trên. Nếu đã có V16, giữ nguyên dữ liệu và các migration trước đó.

```bash
psql "${pg[@]}" -1 -f src/main/resources/db/migration/V17__exclude_expired_job_suggestions.sql
```

V17 lọc hạn ứng tuyển ngay khi truy vấn. Tin đã hết hạn biến mất khỏi kết quả gợi ý mới mà không cần lập lại chỉ mục. Các đơn đã gửi vẫn được giữ để chủ tin xét duyệt.

## Nâng cấp từ V17 trở lên

Sao lưu trước, dùng chủ schema với biến `pg` ở phần database mới. V18–V26 là gói F06, V27 là [F03](negotiation.md), V28 là [F13](escrow.md), V29 bỏ chat, trả giá và nạp xu của gói F06 rồi cho tiền phạt trừ vào ví âm. V29 chuyển `tb.message` và `tb.offer` vào `tb.negotiation_message` rồi xóa hai bảng đó. Nếu báo `OLD_AGREEMENT_OPEN`, hãy ký quỹ các đơn đã chốt giá cũ rồi chạy lại. V30 thêm hạn mức nợ phải kiếm được, coin chào mừng và hủy tài khoản. V31 sửa theo góp ý: ký quỹ đúng giá đã thấy, chỉ nộp khi có bằng chứng. Hợp đồng cũ đã nộp mà không có bằng chứng sẽ chờ người thuê duyệt, không tự giải ngân. V32 chụp điều khoản đã chốt kèm mã băm và siết OTP; hợp đồng có trước V32 không có mã băm. V33 trả lại nhãn tranh chấp cho đơn tạo ở V31 và thống nhất thứ tự khóa ví. V34 giữ lịch cùng lúc ký quỹ, thỏa thuận chưa có giờ bắt đầu thì phải chốt lại. V35 sửa hai lỗi khi chạy đồng thời: gửi lại cùng khóa sát giờ bắt đầu, và đổi quà gặp lệnh đảo. V36 chỉ cho bắt đầu làm từ giờ đã chốt. V37 chốt luật ký quỹ: chỉ bắt đầu trong khung giờ, người thuê không tự hủy sau khi bắt đầu, mất lịch thì không tự giải ngân, báo cho hai bên. V38 là [F02](matching.md): gợi ý ghép cặp, lời mời, và đánh lại chỉ mục tìm kiếm để có tên kỹ năng. V39 và V40 là [F14](contract.md): mã nhập đầu buổi và cuối buổi cho việc tại chỗ. V41 sửa lỗi QA: giới hạn hạn chứng chỉ dưới năm 2200, từ chối đơn còn chờ khi chủ tin hủy tài khoản, tách mã xác minh khỏi mã đổi mật khẩu và thêm bảng `tb.schema_version`. V42 sửa tiếp lỗi QA: chưa xác minh email thì tiền phạt chỉ thu trong ví, một hợp đồng hỏng không chặn việc tự giải ngân của hợp đồng khác, đổi ý được trước khi ký quỹ, hủy tài khoản thì rút đơn, hủy lịch và tắt chia sẻ. V43 là [F05](rewards.md): hạn đổi, số lần đổi, ẩn quà và phiếu quà. Các lượt đổi quà cũ được tạo phiếu tương ứng. Phải chạy lại `ops/grants.sql` sau V42 và V43.

V44 và V45 thuộc [F08](disputes.md). V44 thêm hồ sơ, lịch sử và ảnh minh chứng. V45 giữ nguyên các bản ghi, tách quy tắc trùng đơn tố cáo khỏi tranh chấp và bổ sung `tb.can_claim` để nhận thay. V45 cập nhật các hàm xử lý ngay trên schema hiện có.

- Từ V43, chạy V44 rồi V45. Từ V44, chỉ chạy V45, kể cả khi đã dùng bản thử nghiệm có `tb.can_claim`. Không chạy lại V44.
- Chạy `ops/grants.sql` **sau** các migration rồi mới khởi động ứng dụng mới. Dùng đoạn Git Bash bên dưới để tự xác định phiên bản. Kiểm tra `SELECT max(version) FROM tb.schema_version` trả về ít nhất 45 và `SELECT to_regprocedure('tb.can_claim(tb.report)')` có kết quả.
- Giữ khóa mã hóa cũ để đọc ảnh đã lưu. Dùng `tests/migration.ps1` để kiểm tra nâng cấp trên cụm tạm có dữ liệu mẫu.

V46 là [F07](ratings.md), cần có V45 trước. Đánh giá cũ được giữ, lấy giờ gửi là lúc hợp đồng kết thúc. Đánh giá cũ mới có một bên mà hợp đồng chưa quá 14 ngày thì tạm ẩn theo luật mới. Bắt buộc chạy lại `ops/grants.sql` sau V46, vì hàm `tb.rate` được tạo lại với thêm hai tham số.

V47 là [F10](assistant.md): hội thoại, dịch vụ của thành viên, ca dự kiến, hướng dẫn và từ điển của trợ lý. Bắt buộc chạy lại `ops/grants.sql` sau V47.

V48 là [F15](notifications.md): nhóm và trạng thái đọc của thông báo, nhắc giờ, cảnh báo gian lận. Thông báo có từ trước V48 được tính là đã đọc. Bắt buộc chạy lại `ops/grants.sql` sau V48.

V49 thêm vị trí nơi làm việc, đổi email, giờ bận tự động, [xử phạt](disputes.md), trạng thái trực tuyến và số giờ đã trao đổi. Tin đăng từ trước V49 chưa có vị trí nên không hiện ở **Việc ở gần**. Tài khoản đã nhận 50 coin thì đổi email không nhận thêm. Bắt buộc chạy lại `ops/grants.sql` sau V49, vì hàm `tb.change_report` được tạo lại với thêm ba tham số.

V50 thêm [ảnh hồ sơ, CV, việc đã làm](profile.md), chuyển chứng chỉ giữa Riêng tư và Công khai, cấp do quản trị viên chọn khi duyệt, và 56 kỹ năng. Chứng chỉ đang chia sẻ trên hồ sơ trước V50 thành Công khai, mọi chứng chỉ khác là Riêng tư. Hồ sơ đã duyệt giữ nguyên cấp cũ. View `tb.shared_credential` bị xóa, bảng `tb.profile_consent` chỉ còn để tra cứu. Bắt buộc chạy lại `ops/grants.sql` sau V50.

Từ V41, database tự ghi số migration đã cài. Mỗi migration mới từ V42 phải bắt đầu bằng `INSERT INTO tb.schema_version VALUES (<số>);`. Nhờ vậy chạy lại một migration sẽ báo trùng khóa và không đổi gì. `tests/migration.ps1` báo lỗi nếu quên dòng này. Các migration trước V41 không có lớp bảo vệ đó, chạy lại V23, V25, V35, V36 hoặc V39 sẽ đưa hàm về bản cũ mà không báo lỗi.

Nếu database chưa có V41, đặt `from` là số migration lớn nhất đã cài, ví dụ 17 với bản sau PR #13, 36 với bản V36 hoặc 37 với bản sau PR #16. Nếu đã có V41, đoạn lệnh tự đọc số này từ database. Đoạn lệnh chạy lần lượt các migration còn lại, lỗi ở đâu dừng ở đó và chỉ cấp quyền khi tất cả đã xong.

```bash
from=17   # số migration lớn nhất đã cài, chỉ dùng khi database chưa có V41
(
  set -e
  if [[ $(psql "${pg[@]}" -Atc "SELECT to_regclass('tb.schema_version') IS NOT NULL") == t ]]; then
    from=$(psql "${pg[@]}" -Atc "SELECT max(version) FROM tb.schema_version")
  fi
  # Lấy mọi migration theo thứ tự số. Thiếu hoặc trùng số thì dừng khi chưa chạy gì.
  mapfile -t files < <(printf '%s\n' src/main/resources/db/migration/V*__*.sql | sort -V)
  for i in "${!files[@]}"; do
    [[ ${files[i]} == */V$((i + 1))__* ]] || { echo "Thiếu hoặc trùng số ở V$((i + 1))" >&2; exit 1; }
  done
  for file in "${files[@]:from}"; do psql "${pg[@]}" -1 -f "$file"; done
  psql "${pg[@]}" -1 -f ops/grants.sql
  echo "Đã nâng cấp từ V$from lên V${#files[@]} và cấp quyền"
)
```

V39 là [F14](contract.md): view giờ nộp kết quả, và bảng ghi từng lượt nhập OTP để gửi lại cùng một mã sai chỉ tính một lượt. Phải chạy lại `ops/grants.sql` để ứng dụng đọc được view. Database từng cài gói F14 thử (đã có `tb.contract_submission_time` hoặc `tb.otp_attempt`) vẫn đặt `from=38`. V39 dùng lại phần đang có và giữ nguyên dữ liệu.

V40 là hai mốc Check-in và Check-out của [F14](contract.md): mỗi mã OTP thuộc một mốc, việc tại chỗ phải Check-in mới bắt đầu được. Triển khai cùng lúc với giao diện mới và chạy lại `ops/grants.sql`. Việc đang làm từ trước vẫn Check-out được bằng mã cũ còn hạn. Việc đã ký quỹ nhưng chưa bắt đầu thì phải Check-in.

Kiểm tra bằng tài khoản ứng dụng: `GET /api/v1/escrows` phải trả 200.

### Tạo thêm quản trị viên từ V51

Hàm `tb.create_admin_account` kiểm tra và khóa dòng của người tạo, thêm thành viên cùng tài khoản mới rồi gán ADMIN cho đúng dòng vừa tạo. Bảng `tb.admin_creation` lưu người tạo, người được thêm và thời điểm tạo. Hồ sơ được lưu cùng giao dịch. Quyền ghi trực tiếp vào cột `role` vẫn bị giới hạn. Đăng ký công khai và tài khoản đã có giữ nguyên.

Với database Windows dùng `timebank_owner` đang ở V50, chạy một lần từ thư mục backend bằng tài khoản quản trị PostgreSQL trước khi khởi động JAR mới. Bản cài mới đã gồm cả V51 và V52.

    psql -X -w -h 127.0.0.1 -p 5432 -U postgres -d timebank -v ON_ERROR_STOP=1 -1 -c "SET LOCAL ROLE timebank_owner" -f src/main/resources/db/migration/V51__create_admin_account.sql -c "GRANT EXECUTE ON FUNCTION tb.create_admin_account(uuid,uuid,text,text) TO tb_backend"

### Trang quản trị và tin nhắn từ V52

Kiểm tra phiên bản bằng 'SELECT max(version) FROM tb.schema_version'. Nếu đã có V52 thì bỏ qua bước này. Nếu còn ở V50, áp dụng V51 ở trên trước.

Với bản Windows đang ở V51, sao lưu database rồi chạy đúng một lần từ thư mục backend. Tệp V52 bổ sung bảng tin nhắn và các cột theo dõi xóa mềm, không tạo tài khoản mẫu.

    psql -X -w -h 127.0.0.1 -p 5432 -U postgres -d timebank -v ON_ERROR_STOP=1 -1 -c "SET LOCAL ROLE timebank_owner" -f src/main/resources/db/migration/V52__admin_team.sql -c "GRANT EXECUTE ON FUNCTION tb.remove_admin(uuid,uuid) TO tb_backend; GRANT SELECT, INSERT(sender_id,recipient_id,body) ON tb.admin_message TO tb_backend"

Hàm tb.remove_admin kiểm tra người gọi và đối tượng trong cùng giao dịch, chặn tự xóa và lưu người thực hiện cùng thời điểm. Mỗi cuộc chat trong tb.admin_message được truy vấn theo cặp người gửi và người nhận, độc lập với phòng thương lượng.

### Tạo admin đầu tiên và đổi vai trò

Tài khoản phải đã đăng ký và đang hoạt động. Chạy bằng tài khoản quản trị CSDL. Không ghi email vào mã nguồn.

```bash
psql "${pg[@]}" -X -v ON_ERROR_STOP=1 -v email=admin@congty.vn -v role=ADMIN -f ops/promote-admin.sql
psql "${pg[@]}" -X -v ON_ERROR_STOP=1 -v email=admin@congty.vn -v role=USER  -f ops/promote-admin.sql
```

Kết quả phải có đúng một dòng. Người được đổi vai trò đăng nhập lại để nhận quyền mới. Hiện chưa có API đổi vai trò trực tuyến.

## Tài khoản ứng dụng

Mở psql với quyền quản trị. Tạo tài khoản ứng dụng một lần nếu chưa có, rồi dùng lệnh tương tác để nhập mật khẩu.

```sql
CREATE ROLE app LOGIN INHERIT IN ROLE tb_backend;
\password app
```

Với tài khoản ứng dụng đã tồn tại, kiểm tra quyền hiện có rồi cấp `GRANT tb_backend TO app;` nếu cần. Tài khoản này chỉ dùng cho nghiệp vụ, không cần quyền chủ schema hoặc superuser. F01 chèn UUID vào `tb.member` để trigger mở ví, ghi `tb.account` và `tb.member_profile` trong cùng giao dịch. Xem [ops/grants.sql](../ops/grants.sql) về quyền theo cột. V13 tách tài khoản ký khỏi nghiệp vụ, chatbot, phân xử, giải ngân và lập chỉ mục. Hai nhóm cũ `tb_chain`, `tb_reviewer` mất quyền ghi chứng thực. Mỗi dịch vụ dùng tài khoản riêng.

Xem [cấu hình chạy Spring Boot](identity.md). Các tệp `tests/before-v9.sql`, `tests/roles.sql`, `tests/identity*.sql` và `src/test/resources/example-postgres.sql` chỉ dùng với database thử do script tạo.
