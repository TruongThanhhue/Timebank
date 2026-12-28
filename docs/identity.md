# F01 · Xác thực và F09 · Hồ sơ

## Dùng database lâu dài

Làm theo [hướng dẫn PostgreSQL](database.md) rồi đặt các biến môi trường trong IDE hoặc tiến trình chạy ứng dụng. Xem [.env.example](../.env.example) để biết tên biến. Spring Boot không tự nạp tệp `.env`. Giữ bí mật thật ngoài Git. Chạy JAR từ thư mục chứa `pom.xml`.

| Biến | Cách dùng |
|---|---|
| `BUSINESS_DB_URL` | Ví dụ `jdbc:postgresql://127.0.0.1:5432/timebank` |
| `BUSINESS_DB_USER`, `BUSINESS_DB_PASSWORD` | Tài khoản riêng thuộc nhóm `tb_backend` |
| `JWT_SECRET` | Khóa ngẫu nhiên tối thiểu 32 byte. Giữ ổn định giữa các lần chạy nếu cần duy trì phiên |
| `APP_BASE_URL` | Địa chỉ giao diện, không có dấu / cuối. Mặc định dùng loopback và cổng web của ứng dụng. Ở môi trường triển khai, dùng địa chỉ HTTPS của mình |
| `MAIL_MODE` | Mặc định `smtp`. Giá trị `console` chỉ để chạy cục bộ với dữ liệu giả |
| `GMAIL_USER`, `GMAIL_APP_PASSWORD` | Gmail dùng để gửi thư và mật khẩu ứng dụng của nó. Trên máy cá nhân, `Cai_Gmail.cmd` ghi hai giá trị này vào `config/mail.properties` |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `TIMEBANK_MAIL_FROM` | Chỉ cần khi dùng máy chủ SMTP khác Gmail |

```powershell
powershell.exe -NoProfile -File .\build.ps1
java "-Djava.io.tmpdir=$PWD\.runtime\tmp" "-Duser.home=$PWD\.runtime\home" -XX:-UsePerfData -jar target\timebank.jar
```

Đặt các thông tin bí mật qua môi trường chạy. Chỉ bật console cho demo. Liên kết đổi mật khẩu sử dụng phần fragment của `/index.html#reset=…`. Trang đọc rồi xóa fragment và gửi token qua JSON đến API. Khi gửi thư thất bại, hệ thống ghi cảnh báo chung. Có thể yêu cầu lại sau 60 giây.

## Gửi thư thật qua Gmail

Ứng dụng gửi thư xác minh và đặt lại mật khẩu qua `smtp.gmail.com:587`. Gmail không nhận mật khẩu đăng nhập, chỉ nhận **mật khẩu ứng dụng** 16 chữ.

1. Đăng nhập Gmail dùng để gửi thư, bật **Xác minh 2 bước**.
2. Tạo mật khẩu ứng dụng tại <https://myaccount.google.com/apppasswords>.
3. Chạy `Cai_Gmail.cmd`, nhập địa chỉ Gmail và mật khẩu ứng dụng. Script gửi một thư thử về chính hộp thư đó, gửi được mới lưu vào `config/mail.properties` (git bỏ qua tệp này).
4. Chạy `build.ps1` nếu vừa kéo code mới, rồi mở lại bản demo. Cửa sổ demo ghi `Mail: Gmail`.

Lưu ý:

- Liên kết trong thư trỏ tới `APP_BASE_URL`. Bản demo là `http://127.0.0.1:<cổng>`, nên phải mở thư trên chính máy đang chạy TimeBank.
- Đăng ký phải dùng hộp thư thật, liên kết không còn in ra dòng `[DEV MAIL]`. Muốn quay lại thì xóa `config/mail.properties`.
- Đổi mật khẩu Google thì mật khẩu ứng dụng bị thu hồi, phải tạo lại.
- Không thấy thư thì xem mục Spam.

## Hợp đồng HTTP

Dùng JSON UTF-8. Đường dẫn bắt đầu bằng `/api/v1`. Sau đăng nhập, gửi `Authorization: Bearer <accessToken>` cho F09. Giao diện nhóm dùng API xác thực và hồ sơ thật. Xem [báo cáo đối chiếu giao diện](frontend.md) về các trang dùng dữ liệu mẫu. Trang demo lưu token trong bộ nhớ của tab. Đăng xuất hoặc tải lại trang sẽ xóa token tại trình duyệt. Đặt lại mật khẩu hoặc thay đổi trạng thái hoạt động của tài khoản làm mất hiệu lực JWT đã cấp.

| Phương thức và đường dẫn | Nội dung JSON | Thành công |
|---|---|---|
| POST `/auth/register` | `{"email":"an@example.test","password":"Demo12345"}` | 201, memberId |
| POST `/auth/login` | Email và mật khẩu giống đăng ký | 200, memberId, accessToken, tokenType, expiresAt |
| POST `/auth/password/forgot` | `{"email":"an@example.test"}` | 202, thông báo chung |
| POST `/auth/password/reset` | `{"token":"…","password":"MatKhauMoi123"}` | 204 |
| POST `/auth/email/verify` | `{"token":"…"}` lấy từ liên kết `#verify=…` | 204, tặng 50 coin nếu hộp thư chưa nhận |
| GET `/account` | | 200, `{"email":"an@example.test","emailVerified":true,"newEmail":null}` |
| POST `/account/email` | `{"password":"…","newEmail":"moi@example.test"}` | 204, gửi liên kết tới hộp thư mới. Bấm liên kết mới đổi, trước đó vẫn đăng nhập bằng email cũ |
| POST `/account/password` | `{"oldPassword":"…","newPassword":"…"}` | 204, mọi phiên cũ hết hiệu lực |
| POST `/account/presence` | `{"online":true}` | 204, trang đang mở tự gọi mỗi 45 giây |
| POST `/account/verification` | | 204, gửi email xác minh, cách nhau 60 giây |
| POST `/account/close` | | 204. Còn nợ: 409 `DEBT_OPEN`. Còn ký quỹ: 409 `ESCROW_OPEN` |
| GET `/profile/me` | | 200, hồ sơ riêng, trạng thái tài khoản và `role` (`USER` hoặc `ADMIN`) |
| PUT `/profile/me` | `{"displayName":"Minh An","bio":"Dạy Java","preferredMode":"ONLINE"}` | 200, hồ sơ vừa cập nhật |
| PUT `/profile/me/preferences` | `{"preferredSkill":"java","showEmployer":false}` | 200, hồ sơ vừa cập nhật |
| GET `/skills` | | 200, danh mục có code, name, category. Không cần đăng nhập, vì biểu mẫu đăng ký dùng |
| POST `/profile/me/skills` | `{"skillCode":"java","level":3}` | 200, thêm hoặc cập nhật |
| DELETE `/profile/me/skills/java` | | 200, gỡ mức tự khai |
| GET `/admin/accounts?page=0&size=20` | | 200 danh sách tài khoản **mới nhất trước** (email, vai trò, `accountStatus` = `ACTIVE`, `LOCKED` hoặc `CLOSED`, `online`, `seenAt`). Chỉ `ADMIN`; khách 401, `USER` 403 |
| POST `/admin/accounts/{id}/unlock` | | 204, mở tài khoản bị phạt khóa |
| GET `/profiles/{memberId}` | | 200, tên, giới thiệu, hình thức làm việc và kỹ năng của thành viên đang hoạt động |

Các thao tác ghi lấy thành viên từ JWT. JSON có thuộc tính lạ bị từ chối. Hồ sơ công khai chỉ dành cho thành viên đã đăng nhập. Các trường email, trạng thái tài khoản, kỹ năng ưu tiên và lựa chọn hiển thị người thuê được giữ riêng. Mặc định tên là “Thành viên”.

- Mật khẩu từ 8 ký tự, gồm chữ và số, tối đa 72 byte UTF-8. JWT có thời hạn 60 phút. Mã khôi phục dùng một lần trong 30 phút. Database chỉ lưu giá trị băm mã khôi phục.
- **Đăng nhập sai chặn người thử, không khóa tài khoản.** Trong 15 phút, một địa chỉ IP được sai 5 lần với một email và 100 lần với mọi email, sau đó nhận 429 `TOO_MANY_LOGINS`. Email không tồn tại cũng bị đếm và trả lời y như vậy. Nếu khóa tài khoản thì ai biết email cũng khóa được chủ của nó. Bộ đếm `AttemptLimiter` nằm trong bộ nhớ của một ứng dụng, khởi động lại thì đếm lại. Đặt lại mật khẩu xóa bộ đếm của email đó.
- Chạy sau reverse proxy thì proxy phải nằm cùng máy và gửi `X-Forwarded-For`. Ứng dụng chỉ tin header này từ địa chỉ loopback. Thiếu header, mọi người dùng chung một IP và cùng bị chặn.
- Tên hiển thị từ 2 đến 80 ký tự. Giới thiệu tối đa 500 ký tự. Các lựa chọn gồm ONLINE, OFFLINE, EITHER. EITHER tương ứng NULL ở cột `preferred_mode`. Đặt `preferredSkill` thành null để bỏ ưu tiên.
- Dùng mã kỹ năng `tb.skill.code` thay cho UUID ở bản ZIP. Tối đa 30 kỹ năng tự khai. `selfDeclaredLevel` từ 1 đến 5 và `verifiedLevel` từ 1 đến 3 là hai trường độc lập. Mức chứng thực lấy từ `tb.verified_skill` của F11. Chỉ F11 quyết định điều kiện nhận việc chuyên môn.
- F10 có thể đọc `preferred_skill`, `preferred_mode` và `show_employer` qua hàm ghép cặp trên cùng database. Cổng `MemberQuery` cung cấp `summary` và `isActive` cho các module khác.

Các lỗi nghiệp vụ trả về `code` và `message`. HTTP 400 cho dữ liệu không hợp lệ, 401 cho thông tin đăng nhập hoặc JWT không hợp lệ, 404 cho hồ sơ hoặc kỹ năng không tìm thấy, 409 cho email trùng hoặc vượt giới hạn, 429 khi thử quá nhiều lần. Khi cài V9, phiên đã cấp theo V8 cần đăng nhập lại. 403 là đã xác thực nhưng không đủ quyền.

## Xác minh email và hủy tài khoản (V30)

- Dùng lại bảng `tb.password_reset_token`: ai có mã trong thư là người đọc được hộp thư. Vì vậy đặt lại mật khẩu thành công cũng tính là đã xác minh. Từ V41, cột `kind` tách mã `VERIFY` và `RESET`: gửi thư này không hủy mã và không tính vào 60 giây chờ của thư kia. Mã nào chỉ dùng được cho việc nấy.
- Thư được gửi sau khi giao dịch đã xong. **Quên mật khẩu** trả 202 ngay, thư đi ở luồng riêng, nên không nhìn thời gian phản hồi mà đoán được email có thật.
- Hủy chỉ ghi `closed_at` và tắt `active`, không xóa. Mọi thứ chưa ký quỹ của người đó đều dừng (V42): tin đóng và đơn ở tin đó thành `REJECTED`, đơn mình gửi thành `WITHDRAWN`, lịch hẹn sắp tới bị hủy và báo cho đối tác, chia sẻ chứng chỉ tắt. Mở lại tài khoản thì phải tự bật lại. Đăng ký lại bằng email đó báo `EMAIL_TAKEN`.
- Muốn quay lại thì dùng **Quên mật khẩu**: tài khoản cũ được mở, ví và lịch sử giữ nguyên, không tặng coin lần nữa. Tài khoản bị quản trị vô hiệu hóa (không có `closed_at`) thì không mở lại được bằng cách này.

## Đổi email, trạng thái trực tuyến và khóa tài khoản (V49)

- Quà 50 coin: một lần cho mỗi hộp thư **và** một lần cho mỗi tài khoản, nên đổi sang hộp thư khác không nhận thêm.
- Đang trực tuyến là chuyện khác với tài khoản có hoạt động hay không. Trang đang mở báo mỗi 45 giây vào `tb.presence`, đóng tab hoặc đăng xuất thì báo rời đi. Quá 2 phút không báo thì tính là ngoại tuyến.
- Tài khoản bị phạt khóa: tin và đơn đang chờ dừng lại như khi hủy tài khoản, phiên cũ hết hiệu lực. Đăng nhập đúng mật khẩu nhận 401 `ACCOUNT_LOCKED`, sai mật khẩu thì vẫn chỉ báo sai thông tin để người lạ không dò được. Không khóa được ADMIN.

## Phân quyền USER và ADMIN (PR07)

- Hai vai trò `USER` và `ADMIN`. Người thuê và người nhận việc đều là `USER`; vai trò trong công việc do hợp đồng xác định. Đăng ký luôn tạo `USER`. Không có API chọn hay đổi vai trò; JSON có trường `role` bị từ chối (400) như mọi thuộc tính lạ.
- JWT giữ `sub`, `iss`, hạn 60 phút và `stamp`, thêm claim `role` chỉ để giao diện hiển thị. Ở **mỗi** yêu cầu, bộ giải mã đối chiếu `stamp` với tài khoản đang hoạt động và lấy lại vai trò từ database bằng cùng một truy vấn, rồi ánh xạ thành `ROLE_USER` hoặc `ROLE_ADMIN`. Token tự ký với `role=ADMIN` nhưng tài khoản là `USER` vẫn chỉ nhận quyền `USER`.
- Đổi vai trò (bằng `ops/promote-admin.sql`) hoặc đổi mật khẩu làm đổi dấu phiên: token cũ nhận 401, đăng nhập lại nhận quyền mới.
- `/api/v1/admin/**` chỉ dành cho `ADMIN`, bảo vệ bằng luật đường dẫn và `@PreAuthorize`. Hồ sơ công khai `/profiles/{id}` không trả `role`.
- Cho module khác (F11, F08, F13, F15): dùng cổng vào `AccessPolicy` và `AccessQuery` từ adapter đầu ra của module mình. `canViewOriginal` cho chủ sở hữu hoặc `ADMIN`; `canApprove` cho `ADMIN` không phải chủ sở hữu; `canEditProfile` chỉ cho chính chủ. Truyền `ownerId` lấy từ dữ liệu máy chủ, không từ request. Vai trò tra theo `actorId` mỗi lần nên admin vừa bị hạ quyền mất quyền ngay.
- Cấp quyền admin đầu tiên và quyền PostgreSQL: xem [hướng dẫn database](database.md).
