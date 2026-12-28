# Đối chiếu giao diện TimeBank với backend

Mẫu gốc của nhóm là `thiet ke giao dien timebank-test 1st.html`. Tệp này được giữ nguyên. Trang hoạt động trong Spring Boot là [index.html](../src/main/resources/static/index.html). Chạy [Demo_F01_F09.cmd](../Demo_F01_F09.cmd) rồi mở [trang chủ](http://127.0.0.1:8080/). Mở trực tiếp file HTML trên ổ đĩa sẽ không có kết nối đến API. Trang mở ra là **Đăng nhập / Đăng ký / Quên mật khẩu**, bấm **Xem với tư cách Khách** để xem bản mẫu.

## Đã kết nối với PostgreSQL

| Luồng | Cách thử | Dữ liệu thực tế |
|---|---|---|
| Trang chủ | Đăng nhập rồi chọn **Trang chủ** | Số giờ đã trao đổi, điểm uy tín và gợi ý lấy từ tài khoản, người mới bắt đầu từ 0. **Thương lượng** mở thẳng phòng ở **Tin nhắn**, tin nhắn đầu tiên cũng là đơn ứng tuyển |
| Việc ở gần | **Việc làm → Việc ở gần**, cho phép trình duyệt đọc vị trí, hoặc bấm lên bản đồ để chọn chỗ. **Đăng nhu cầu** nằm cùng hàng | Việc trực tiếp có vị trí trong 1–50 km, gần nhất trước. Vị trí người xem không lưu lại. Trình duyệt chỉ cho đọc GPS trên HTTPS hoặc 127.0.0.1 |
| Cài đặt | Nút bánh răng cạnh chuông | Menu bên trái có năm mục: **Email**, **Mật khẩu**, **Hiển thị**, **Mở rộng**, **Hủy tài khoản**. Bấm mục nào chỉ hiện mục đó. Kỹ năng ưu tiên và tùy chọn gợi ý nằm trong mục **Mở rộng**. Màu nền, cỡ chữ, trang mở sau đăng nhập và bán kính chỉ lưu trong trình duyệt đang dùng |
| F12 việc làm | Đăng nhập rồi chọn **Việc làm** trên menu chính hoặc di động | Xem [tìm tin, đăng nhu cầu, ứng tuyển và xét đơn](jobs.md). Khách vẫn thấy bản mẫu. |
| F02 ghép cặp | **Việc làm → Hợp với tôi** để xem việc hợp với mình. **Tin của tôi → Gợi ý người** để tìm và mời người làm | Xem [cách lọc, chấm điểm và quyền riêng tư](matching.md). Người làm tự bật thì chủ tin mới thấy |
| F01 đăng ký | Chuyển sang **Đăng ký**. Nhập họ tên, email, mật khẩu, hình thức làm việc, chọn kỹ năng theo nhóm và tùy chọn gợi ý | API tạo thành viên, tài khoản, hồ sơ mặc định và ví. Giao diện đăng nhập, lưu tên, hình thức, các kỹ năng đã chọn, tùy chọn gợi ý và gửi email xác minh |
| F01 đăng nhập | Dùng email và mật khẩu vừa đăng ký | API cấp JWT trong 60 phút. Token chỉ ở bộ nhớ của tab. Tải lại trang hoặc đăng xuất sẽ xóa token trong tab |
| F01 khôi phục | Chọn **Quên mật khẩu**, gửi yêu cầu và mở liên kết ở dòng `[DEV MAIL]` của cửa sổ demo | Liên kết dùng một lần trong 30 phút. Sau khi đổi mật khẩu, các JWT cũ mất hiệu lực. SMTP thật cần cấu hình riêng |
| F09 hồ sơ | Nhấn tên ở góc phải, chọn **Xem hồ sơ** rồi **Chỉnh sửa hồ sơ** để đổi tên, giới thiệu, ảnh đại diện, ảnh bìa và CV. **Đăng xuất** nằm cùng menu này | Bốn tab **Tổng quan**, **Công việc**, **Đánh giá**, **Chứng chỉ của tôi**. Xem [ảnh, CV và việc đã làm](profile.md) |
| F09 kỹ năng | Chọn kỹ năng từ danh mục, đặt mức 1–5, chọn lại để sửa hoặc bấm × để gỡ | Tối đa 30 kỹ năng tự khai. Mức chứng thực 1–3 lấy riêng từ F11, gỡ mức tự khai không xóa chứng thực |
| F11 chứng chỉ | Mở **Chứng chỉ của tôi** để chọn hoặc kéo thả tệp, chọn **Riêng tư** hay **Công khai** rồi lưu. Nút trên từng dòng chuyển qua lại lúc nào cũng được | Bản gốc mã hóa, chỉ chủ và admin mở được. Xem [PR08](credential-upload.md) và [quy tắc công khai](credential-profile.md) |
| Hồ sơ người khác | Bấm tên ở tin việc làm, tin nhắn hoặc mở liên kết hồ sơ | Ảnh, giới thiệu, kỹ năng, việc đã làm, việc đã đăng, đánh giá nhận được và đã viết, chứng chỉ công khai. Phải đăng nhập |
| F08 tố cáo và tranh chấp | **Hồ sơ → Tố cáo**, hoặc nút **Tố cáo** ở tin việc làm và hồ sơ người khác. ADMIN mở **Trang quản trị** để tiếp nhận đơn | [Hồ sơ, ảnh minh chứng và lịch sử xử lý](disputes.md) |
| F07 đánh giá | Bấm **Đánh giá đối tác** ở khoản đã giải ngân trong **Kí quỹ & Ví**, hoặc mở **Hồ sơ → Đánh giá** | Xem [quy tắc đánh giá](ratings.md) |
| F05 ưu đãi | Mở **Ưu đãi** sau khi đăng nhập. ADMIN thêm quà và trao quà trong **Trang quản trị** | Xem [đổi quà, phiếu quà](rewards.md). Khách vẫn thấy bản mẫu |
| F09 cá nhân hóa | Chọn lúc đăng ký. Muốn đổi thì vào **Cài đặt → Mở rộng**, hoặc bấm **Đổi** cạnh **Kỹ năng ưu tiên** trong hồ sơ | Lưu `preferred_skill`, `preferred_mode` và `show_employer`. F02 dùng cả ba khi gợi ý |

Tài khoản `ADMIN` thấy nhãn **Quản trị viên**, nút **Trang quản trị** cạnh avatar (và trong menu di động) cùng trang quản trị cơ bản: danh sách tài khoản kèm ai đang trực tuyến và nút mở khóa, hồ sơ chứng chỉ có [chức năng thẩm định](credential-review.md), [quà tặng](rewards.md), [tố cáo và tranh chấp](disputes.md), [giám sát gian lận](notifications.md). `USER` và khách không thấy các mục này; việc ẩn chỉ để gọn giao diện, máy chủ vẫn kiểm tra quyền ở mọi API. Mã 403 giữ nguyên phiên và hiện thông báo không đủ quyền; mã 401 đăng xuất kèm thông báo phiên hết hạn.

Biểu mẫu đăng ký lấy danh mục kỹ năng từ `GET /skills`, API này không cần đăng nhập. Mức khởi đầu được ghi rõ là 1/5. V50 thêm 56 kỹ năng, chia theo nhóm Công nghệ, Ngoại ngữ, Học thuật, Kỹ năng mềm, Kinh doanh, Sáng tạo, Âm nhạc, Thể thao và Đời sống. Các yêu cầu lưu thông tin bổ sung được thực hiện sau giao dịch tạo tài khoản. Nếu một yêu cầu lỗi, tài khoản vẫn tồn tại và trang sẽ báo người dùng kiểm tra lại hồ sơ.

## Những phần còn thiếu so với mẫu

| Màn hình | Phần còn thiếu | Hướng xử lý |
|---|---|---|
| Đăng nhập | Số điện thoại, Google, đăng nhập qua trường, ghi nhớ dài hạn | Cần quy tắc xác minh số, nhà cung cấp đăng nhập và vòng đời phiên. Hiện dùng email và mật khẩu |
| Đăng ký | Số điện thoại, khu vực, điều khoản có phiên bản | Cần thống nhất thông tin cần thu thập và nội dung điều khoản. 50 Coin chào mừng đã cấp thật qua sổ cái sau khi xác minh email |
| Quên mật khẩu | OTP 6 chữ số trong mẫu | Đã thay bằng liên kết email theo API hiện tại. Không chấp nhận OTP mẫu |
| Hồ sơ | Khu vực, tiêu đề tùy chọn, xác thực CCCD, huy hiệu, tỷ lệ hoàn thành, thời gian phản hồi | Tiêu đề đang tổng hợp từ kỹ năng. Điểm và nhận xét đã có từ [F07](ratings.md). Các chỉ số còn lại cần nguồn dữ liệu và quy tắc từ F03, F14. Có thể mở hồ sơ từ tên ứng viên trong F12 |
| Trang chủ và việc ở gần | Không còn | Đăng nhập thì dùng tin và số liệu thật. Khách vẫn xem bản mẫu. Bản đồ nền cần mạng, mất mạng thì danh sách vẫn dùng được |
| Tin nhắn | Không còn | Chat và thương lượng đã chạy thật khi đăng nhập, xem [F03](negotiation.md). Hợp đồng được tạo khi ký quỹ, rồi nghiệm thu theo [F14](contract.md). Khách vẫn xem bản mẫu |
| Ký quỹ & Ví | Không còn | Ký quỹ, số dư và lịch sử đã chạy thật khi đăng nhập, xem [F13](escrow.md). TimeCoin đến từ làm việc và 50 coin chào mừng sau khi xác minh email, không nạp và không rút |
| Ưu đãi, sự kiện | Đổi quà và xem phiếu quà sau đăng nhập | [F05](rewards.md). Đăng ký sự kiện vẫn là bản xem trước |
| Đánh giá và tố cáo | Thông báo đẩy | F08 hiển thị lịch sử khi mở đơn hoặc bấm **Tải lại**. Khách xem bản mẫu |
| Trợ lý | Khách có bản mẫu | Đăng nhập để dùng [F10](assistant.md), mở tin và hồ sơ thật, quản lý dịch vụ và xem lại hội thoại |

Các trang có nhãn **Bản xem trước** sử dụng dữ liệu trong bộ nhớ của trình duyệt. Thông tin ở đó như số dư, tin nhắn, đối tác và hợp đồng không thuộc tài khoản vừa tạo. Sau khi đăng nhập, trợ lý luôn tra dữ liệu theo tài khoản, kể cả khi mở từ trang xem trước.

## Điểm cần nhóm thống nhất

1. Có bắt buộc OTP sáu số hay tiếp tục dùng liên kết email? Quyết định này ảnh hưởng đến API khôi phục và gửi thư.
2. Có cần trường số điện thoại, khu vực, tiêu đề hồ sơ riêng và phương thức xác minh danh tính nào không? Trang hồ sơ thành viên hiện dùng tên hiển thị, giới thiệu, kỹ năng tự khai, việc đã làm và các chứng chỉ công khai.
3. Đã chốt: tặng 50 Coin một lần cho mỗi email đã xác minh. Coin chỉ dùng nội bộ, không quy đổi tiền.

## Mã nguồn giao diện

- [identity.js](../src/main/resources/static/identity.js) gọi API F01 và F09, xử lý lỗi và phiên.
- [navigation.js](../src/main/resources/static/navigation.js) chuyển màn hình, menu di động và kiểm tra phiên trước khi mở hồ sơ.
- [home.js](../src/main/resources/static/home.js) vẽ trang chủ của thành viên và thẻ việc. [place.js](../src/main/resources/static/place.js) lấy GPS, vẽ **Việc ở gần** và ô chọn nơi làm việc.
- [portfolio.js](../src/main/resources/static/portfolio.js) vẽ ảnh đại diện, ảnh bìa, tab **Công việc** và phần chọn tệp trong **Chỉnh sửa hồ sơ**.
- [clock.js](../src/main/resources/static/clock.js) thay mọi ô ngày giờ bằng ngày, giờ 00–23 và phút. Trình duyệt tiếng Anh hiện giờ kiểu AM/PM, trong đó 12:44 AM là 0 giờ 44 đêm nên dễ chọn nhầm.
- [display.js](../src/main/resources/static/display.js) áp dụng màu nền và cỡ chữ. [member.css](../src/main/resources/static/member.css) là kiểu dáng của các phần trên.
- [preview.js](../src/main/resources/static/preview.js) giữ logic minh họa của nhóm cho các phần chưa kết nối.
- [identity.css](../src/main/resources/static/identity.css) điều chỉnh bố cục. Tailwind, Lucide, Leaflet, Be Vietnam Pro và hai ảnh của nhóm được đóng gói cục bộ trong `static/assets`.
- [frontend/build.cjs](../frontend/build.cjs) dựng lại CSS và tài nguyên khi thay đổi lớp Tailwind. [frontend/verify.cjs](../frontend/verify.cjs) kiểm tra trong trình duyệt riêng trên cụm PostgreSQL tạm, phần của mục này nằm ở [member-check.cjs](../frontend/member-check.cjs) và [profile-check.cjs](../frontend/profile-check.cjs). JAR đã đóng gói sẵn các tài nguyên, chạy demo không cần npm.

## Ảnh và kết quả kiểm thử

- Máy tính 1440 × 920 gồm [trang chủ](screenshots/home.png), [đăng nhập](screenshots/login.png), [đăng ký](screenshots/register.png) và [hồ sơ](screenshots/profile.png).
- Điện thoại mô phỏng 390 × 844 gồm [trang chủ](screenshots/mobile-home.png), [đăng nhập](screenshots/mobile-login.png) và [hồ sơ](screenshots/mobile-profile.png).

Ảnh dùng dữ liệu thử. Nhãn “Java (V8)” minh họa dữ liệu danh mục có sẵn được giữ qua lần nâng cấp V9. Các màn hình được kiểm tra bằng Chrome với PostgreSQL tạm. Đã kiểm tra các bài Java, kiểm tra SQL và JAR, thao tác đăng ký, lưu và gỡ kỹ năng, cập nhật hồ sơ, lưu tùy chọn, đăng xuất, đăng nhập lại, gửi yêu cầu khôi phục và điều hướng các trang xem trước. Kiểm tra JAR dùng liên kết đổi mật khẩu trong chế độ console. Chưa thử gửi email thật và tải bản đồ nền từ bên ngoài.

### Chạy lại kiểm thử giao diện khi phát triển

Từ thư mục gốc, chạy trong PowerShell trên máy có Node.js, Chrome hoặc Edge, JDK 21, Maven và PostgreSQL 17. Lệnh đầu cài thư viện phát triển và dựng lại tài nguyên giao diện. Lệnh sau kiểm tra JAR bằng trình duyệt riêng. Cả hai dùng thư mục tạm trong dự án.

```powershell
powershell.exe -NoProfile -File .\tools\frontend.ps1
powershell.exe -NoProfile -File .\tools\identity.ps1 -WithBrowser
```
