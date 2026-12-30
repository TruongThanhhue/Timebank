# Chạy TimeBank bằng NetBeans 29

Cả 56 màn hình đều có một cặp `.java` và `.form`. NetBeans 29 sinh `initComponents()` từ bố cục trong **Design**. Ứng dụng dùng chung API với website. Hãy mở thư mục có `pom.xml` và `Run_Swing.cmd` của bản Designer56.

## Chuẩn bị

- Windows 10 hoặc 11, 64 bit.
- JDK 21 trở lên. Kiểm tra trong NetBeans: **Tools → Java Platforms**.
- NetBeans 29.
- Lần chạy đầu Maven cần tải thư viện. Bản đồ Esri cần mạng. Có thể nhập tọa độ khi không tải được bản đồ.

## Chạy

1. Nếu dùng bản ZIP, giải nén bản Swing vào thư mục riêng, ví dụ `C:\TimebankSwing`. Giữ nguyên thư mục dự án máy chủ đã cấu hình PostgreSQL 17.
2. NetBeans: **File → Open Project**, chọn thư mục `Timebank` có biểu tượng Maven.
3. Bấm phải vào project, chọn **Set as Main Project**, rồi bấm **Run** (F6).
4. Đăng nhập bằng tài khoản trên máy chủ đang kết nối hoặc bấm **Đăng ký**. Xem cách [cài Gmail](#thư-xác-thực) để nhận thư xác minh. Nếu chưa thấy thư, kiểm tra mục Spam và chọn gửi lại trong phần cài đặt tài khoản.
5. Muốn thử hai người cùng lúc, bấm **Mở thêm cửa sổ** và đăng nhập tài khoản khác. Đóng cửa sổ cuối cùng sẽ tắt Swing. Máy chủ vẫn chạy nền để dùng chung với web.

## Dùng chung PostgreSQL với web

Nhấn **F6** trong NetBeans hoặc mở `Run_Swing.cmd`. Swing kiểm tra `http://127.0.0.1:8081/api/v1/skills`. Nếu API sẵn sàng, ứng dụng mở màn hình đăng nhập ngay. Nếu chưa có tiến trình nghe ở cổng này, Swing chạy ngầm `tools\postgres.ps1` của dự án máy chủ và chờ tối đa khoảng 2 phút. Không cần mở `Run_TimeBank.cmd` hay trình duyệt.

Dự án máy chủ mặc định ở `E:\Timebank\TimeBank`. Nếu di chuyển thư mục này, đặt biến môi trường `TIMEBANK_WEB_DIR` trước khi mở NetBeans hoặc thêm `-Dtimebank.webDir=D:/DuAn/TimeBank` vào VM options của action Run. Đường dẫn phải trỏ tới thư mục dự án máy chủ có `pom.xml` và `tools\postgres.ps1`. Tùy chọn `-Dtimebank.webPort=8083` đổi cổng API cho cả lúc kết nối và lúc khởi động.

Máy chủ chạy bằng tài khoản Windows hiện tại, dùng PostgreSQL 17 tại `127.0.0.1:5432/timebank` và cấu hình Gmail đã lưu. Nếu kết nối lỗi, Swing báo nguyên nhân và dừng. Chương trình không tự chuyển sang dữ liệu mẫu, cài đặt lại database hoặc thay đổi tài khoản.

## Thư xác thực

Trên máy chạy máy chủ web, mở `Cai_Gmail.cmd` để đặt hoặc thay mật khẩu ứng dụng Gmail. Công cụ kiểm tra đăng nhập SMTP qua TLS, không gửi thư thử. Windows mã hóa thông tin bằng DPAPI trong `%LOCALAPPDATA%\TimeBank\mail\sender.xml`. Nếu thay mật khẩu, cần khởi động lại máy chủ bằng cùng tài khoản Windows. Máy chủ báo `mail: smtp` khi đã bật gửi thư. ZIP không kèm thông tin đăng nhập.

## Mã OTP trên Swing

Bạn có thể đọc thư Gmail trên điện thoại và nhập mã trong TimeBank trên máy tính. Chỉ cần máy chủ đang chạy, không cần mở trình duyệt.

- **Đăng ký** tự mở hộp thoại nhập OTP sau khi gửi thư. Nếu đã đóng, dùng **Xác minh email** ở màn hình đăng nhập hoặc **Cài đặt → Email → Nhập OTP xác minh**. Muốn nhận mã mới, đăng nhập và chọn **Gửi OTP xác minh**.
- **Quên mật khẩu** yêu cầu email đã đăng ký. Chọn **Gửi mã OTP**, nhập 6 số, nhập mật khẩu mới hai lần rồi bấm **Đổi mật khẩu**.
- **Đổi email** nằm ở **Cài đặt → Email**. Nhập địa chỉ mới cùng mật khẩu hiện tại, chọn **Gửi OTP đổi email** và nhập mã gửi tới hộp thư mới. Nếu đã đóng hộp thoại, chọn **Nhập OTP đổi email** để tiếp tục.
- Mã dùng một lần trong 5 phút. Nhập sai 5 lần thì cần mã mới. Chờ 60 giây giữa hai lần gửi cùng mục đích. Sau khi máy chủ khởi động lại, hãy yêu cầu mã mới. Giữ đủ 6 số kể cả số 0 ở đầu.

## Trợ lý AI

Trang **Trợ lý** gửi câu hỏi tới máy chủ đang kết nối và hiện ngay câu trả lời. Chữ nền xanh trong khung chat là câu soạn sẵn, bấm vào để hỏi. Bấm điều kiện có dấu **×** để bỏ điều kiện đó. Nhấp đúp một dòng trong bảng kết quả để mở tin, hồ sơ, ví, quà hoặc hướng dẫn. Cuộc trò chuyện mở lại từ danh sách chỉ hiện “Hãy hỏi lại để xem dữ liệu mới nhất” ở các câu hỏi ví, hợp đồng và quà, vì máy chủ không lưu số liệu riêng tư.

Swing chỉ hiện câu trả lời. Phần đọc câu hỏi và gọi AI chạy ở máy chủ cổng 8081, tức là mã và khóa phải nằm trong dự án máy chủ (mặc định `E:\Timebank\TimeBank`).

1. Mở `Cai_Tro_Ly.cmd`. Dán khóa OpenRouter (`sk-or-...`) hoặc nhấn Enter để giữ nguyên. Không có khóa thì trợ lý vẫn tìm việc, tìm người và tra hướng dẫn, chỉ không nhờ AI đoán câu khó.
2. Công cụ lưu khóa vào `config\openrouter.properties` của dự án máy chủ, tắt máy chủ đang chạy, chép ba thư mục `assistant` (mã, test, câu mẫu) sang đó rồi chạy `build.ps1`. Chờ vài phút tới khi có dòng `Assistant installed`.
3. Nhấn **F6**. Swing bật máy chủ mới. Nhật ký `.runtime\swing-backend-8081.log` ghi “Trợ lý dùng AI” khi đã nhận khóa.

Mỗi lần sửa mã trong `vn.edu.timebank.assistant` thì chạy lại công cụ này. Tệp `config\openrouter.properties` trong dự án Swing chỉ dùng cho bản mẫu độc lập.

Cách hỏi, quyền riêng tư và giới hạn: [F10 · Trợ lý](assistant.md).

## Xem trong NetBeans

Khi cập nhật mã nguồn, đóng và mở lại các tab Design cũ. `JobDetailForm` hiển thị tên trường và mô tả mẫu để kéo thả. Lúc chạy, API cung cấp dữ liệu của tin đã chọn. Các ảnh PNG dành cho Design được vẽ lại bằng nét vector khi chạy để giữ độ rõ trên màn hình DPI cao. Màu, phông chữ và dữ liệu thực có thể khác hình xem trước.

## Trang quản trị và tin nhắn nội bộ

Đăng nhập bằng tài khoản ADMIN đang hoạt động. TimeBank mở **Trang quản trị** trước. Mục **Tài khoản** dùng để xem hồ sơ và mở khóa tài khoản bị phạt. Thanh bên có các chức năng quản trị và **Tin nhắn**. Trên Swing, mở **Xử lý tố cáo** rồi chọn loại tranh chấp để xử lý tranh chấp. Muốn đổi mật khẩu hoặc email, bấm tên ở góc trên rồi chọn **Cài đặt**.

1. Vào **Trang quản trị → Thêm quản trị viên**.
2. Nhập tên hiển thị và địa chỉ email chưa đăng ký. Bấm **Tạo tài khoản**, kiểm tra lại địa chỉ email rồi xác nhận. Chủ hộp thư đó sẽ có toàn quyền quản trị.
3. Người được thêm mở **Quên mật khẩu** ở màn hình đăng nhập, nhập đúng email rồi chọn **Gửi mã OTP**. Thư chỉ được gửi ở bước này.
4. Nhập mã 6 số trong 5 phút và đặt mật khẩu đầu tiên. Đăng nhập bằng email và mật khẩu vừa đặt.

Đăng ký công khai luôn tạo thành viên. Thêm quản trị viên không thay đổi vai trò của tài khoản đã có. Đừng chia sẻ mã OTP hoặc mật khẩu.

Chọn một quản trị viên trong danh sách để **Xem chi tiết** hoặc **Chỉnh sửa** tên hiển thị và giới thiệu. Chỉ chủ tài khoản đổi email đăng nhập từ Cài đặt bằng OTP.

**Xóa** yêu cầu xác nhận và chỉ áp dụng cho quản trị viên khác. Xóa mềm sẽ thu hồi quyền, ngắt phiên, vô hiệu hóa mã khôi phục, đóng hoạt động và ẩn tài khoản khỏi danh sách. Hệ thống giữ lại lịch sử cùng địa chỉ email cũ. Không thể sử dụng lại email đó, mở khóa bằng mục Tài khoản hoặc khôi phục qua Quên mật khẩu. Cần xử lý hết nợ và các hợp đồng còn ký quỹ trước khi xóa.

Ở **Tin nhắn**, chọn một quản trị viên khác rồi gõ nội dung và bấm **Gửi** hoặc Enter. Khi chỉ có một admin, danh sách sẽ trống. Đoạn chat riêng được cập nhật mỗi 3 giây và lưu trên PostgreSQL. Chọn **Tin cũ hơn** khi có nhiều hơn một trang. Trò chuyện công việc của thành viên được giữ riêng.

## Thanh điều hướng và bản đồ

- **Hồ sơ cá nhân → Công việc** mở thẻ **Việc đã làm** trong cửa sổ chính. **Về tổng quan** quay lại hồ sơ cá nhân. Khi xem hồ sơ từ tin đăng hoặc tin nhắn, cùng một `MemberForm` được đặt trong hộp thoại.
- Với cửa sổ thấp, đặt chuột trong sidebar và lăn bánh xe hoặc kéo thanh cuộn dọc. Có thể dùng phím Tab để chuyển đến các mục khuất.

- Bấm tên một nhóm ở sidebar để mở hoặc thu gọn các chức năng con. Nút ba gạch ẩn hoặc hiện sidebar. Thành viên thấy số dư, thông báo và menu tài khoản ở thanh trên. Các mục của ADMIN hiện trực tiếp trên thanh bên.
- **Việc làm → Tìm việc / Hợp với tôi / Việc ở gần / Tin của tôi / Đơn đã gửi**. Nút **Đăng nhu cầu** ở phía trên bên phải. Từ chi tiết tin có thể ứng tuyển, thương lượng hoặc tố cáo. Gửi tin nhắn đầu tiên khi chưa có phòng sẽ dùng một lượt ứng tuyển. Trong **Tin của tôi** chọn tin đang mở rồi chọn **Ca dự kiến**.
- **Việc ở gần → Vị trí của tôi** mở một thẻ trên trình duyệt mặc định. Chọn **Cho phép** để trình duyệt gửi vị trí về Swing. Thẻ này dùng cổng ngẫu nhiên trên 127.0.0.1, hết hạn sau 65 giây. Không gửi mã đăng nhập tới thẻ định vị. Khi bị từ chối, bật quyền vị trí cho Windows và trình duyệt rồi bấm **Thử lại**. Nếu thiết bị chỉ định vị gần đúng, bấm trên bản đồ để chỉnh.
- Có thể dán tọa độ như `21.0285, 105.8342` rồi nhấn Enter. Bản đồ khởi đầu ở Hà Nội để định hướng, chưa có điểm tìm kiếm cho đến khi bạn chọn. Kéo bản đồ để di chuyển, lăn chuột để phóng to hoặc thu nhỏ. Chọn điểm việc làm để đánh dấu dòng tương ứng. Nhấp đúp vào dòng để xem chi tiết.
- **Đăng nhu cầu → Trực tiếp** mở bộ chọn nơi làm việc. Tọa độ công khai làm tròn 3 chữ số thập phân. **Bỏ chọn** gỡ vị trí. Tin trực tuyến không gửi tọa độ. Nền bản đồ dùng dịch vụ ô bản đồ Esri giống website.
- Trong **Cài đặt → Hiển thị**, chọn giao diện sáng hoặc tối, cỡ chữ, trang đầu và bán kính mặc định. Mở lại ứng dụng để áp dụng chủ đề và cỡ chữ.

## Bản mẫu độc lập

Chỉ khi muốn thử riêng bằng dữ liệu mẫu, thêm `-Dtimebank.demo=true` vào VM options của action Run. Xóa tùy chọn đó để trở về dữ liệu chung của web. Bản mẫu lưu dữ liệu trong `.runtime/netbeans` và mở web trên cổng 8080 nếu cổng còn trống. Những tài khoản bên dưới chỉ dành cho chế độ này.

Mọi tài khoản mẫu có mật khẩu `TrangThai123`.

| Tài khoản | Dùng để thử |
| --- | --- |
| `mai@demo.test`, `bao@demo.test` | Chat, ra giá, ký quỹ, nghiệm thu, đánh giá |
| `ha@demo.test`, `nam@demo.test` | Đăng tin, gợi ý việc, việc ở gần |
| `an@demo.test` | Giờ rảnh, đặt lịch |
| `binh@example.test`, `lan@example.test` | Duyệt kết quả, tranh chấp |
| `admin@demo.test`, `admin1@example.test` | Các form quản trị |

Lệnh **Run Maven → Chạy lại từ dữ liệu mẫu** xóa và tạo lại dữ liệu của bản mẫu độc lập. Không dùng lệnh đó để khởi động thường ngày.

Tài khoản mới đăng ký phải xác minh email mới có 50 TimeCoin. Riêng chế độ phát triển dùng console, mã OTP nằm ở dòng `[DEV MAIL]` trong cửa sổ máy chủ.

## Sửa form

Mở **Source Packages → vn.edu.timebank.desktop**, chọn lớp cần sửa và mở tab **Design**. Dùng **Navigator** để chọn thành phần, kéo thả trong Design, chỉnh **Properties** và lưu bằng **Ctrl+S**. Dùng **Preview Design** để xem từng form và **F6** để mở ứng dụng. NetBeans quản lý phần `initComponents()` và các biến thành phần. Giữ cả hai tệp cùng tên khi chia sẻ.

- **MainForm** chứa `pnlRail` và `pnlMenu` bên trái, `pnlTop` phía trên, `scrPage` hiển thị trang được chọn. Từng menu con là một panel, gồm `pnlJobs`, `pnlSchedule`, `pnlWallet`, `pnlProfile`, `pnlSettings`, `pnlAdmin`. Menu tài khoản `account` nằm trong **Other Components**. Trong Design, cuộn danh sách hoặc chọn nhóm trong Navigator. Khi chạy, ứng dụng mở nhóm đang dùng và kiểm tra quyền quản trị.
- **HomeForm** chứa các nút truy cập nhanh, năm ô thống kê và hai bảng. Mở riêng form tương ứng để sửa nội dung mỗi trang. Nút **Đăng nhu cầu** chung cho nhóm việc làm nằm trong `MainForm.pnlJobHeader` còn bộ lọc nằm ở `f12.JobForm`.
- **f02.MatchWorkerForm** là hộp thoại **Gợi ý người làm** mở từ **Việc làm → Tin của tôi**. Chọn `pnlBody` để sửa bảng và hàng nút của hộp thoại.
- **f12.NearbyForm** và **f12.JobEditForm** có `pnlLocation` chứa nút GPS, ô tọa độ, nút bỏ chọn, hai nút thu phóng và `lblMap`. Khi chạy, `lblMap` vẽ bản đồ thật. Ở trang đăng tin, chọn **Trực tiếp** để hiện nhóm này.
- **f01.SettingsForm** chứa năm tab. Trong Design, chọn từng tab để chỉnh các ô và nút bên trong.
- **f14.CodeForm** hiển thị mã cho người tạo. Người xác nhận có thể nhập 6 chữ số, quét QR hoặc chọn ảnh bằng trình duyệt. Ảnh được đọc tại thiết bị. Sau khi Swing nhận mã, kiểm tra thông tin rồi nhấn **Xác nhận**.

Design dùng màu và phông chữ của chế độ sáng. Dữ liệu API, ảnh hồ sơ, quyền người dùng, trạng thái menu và giao diện tối chỉ áp dụng khi chạy. Kiểu viền và khoảng cách có thể khác nhẹ theo giao diện NetBeans, FlatLaf và tỉ lệ màn hình.

| Lớp | Việc |
| --- | --- |
| `DesktopApp` | Hàm `main`, mở form đăng nhập |
| `LocalServer`, `WebBackend` | Kết nối, khởi động máy chủ web và chờ API sẵn sàng. Bản mẫu có tùy chọn chạy riêng |
| `Workspace`, `Style` | Điều hướng, màu và phông chữ, giao diện sáng và tối |
| `Mark` | Biểu tượng vẽ bằng nét vector. Tab Design dùng PNG trong `src/main/resources/desktop/icons`. Khi chạy, `Style.sharp` thay PNG bằng `Mark` cùng tên để giữ nét ở 125% và 150% |
| `PlacePicker`, `BrowserLocation`, `PlaceMap`, `BrowserInput` | Chọn tọa độ, bản đồ và kết nối cục bộ để nhận vị trí hoặc mã QR |
| `Api` | Gọi REST API, giữ token đăng nhập |
| `Ui` | Hàm dùng chung: chạy nền, báo lỗi, đổ bảng, định dạng ngày giờ |

Form chỉ hiển thị và gọi API. Luật nghiệp vụ nằm ở máy chủ như bản web, nên sửa luật một chỗ là cả hai bản cùng đổi.

## Form theo chức năng

| Mã | Form | Việc |
| --- | --- | --- |
| Chung | `StartForm` | Màn hình chờ trong lúc database và máy chủ khởi động |
| Chung | `MainForm` | Cửa sổ chính với thanh trên, sidebar và vùng nội dung scrPage |
| Chung | `HomeForm` | Trang chủ: số liệu của tôi, việc gợi ý và thông báo mới |
| F01 | `AccountAdminForm` | Quản trị viên xem danh sách tài khoản và mở khóa |
| F01 | `ForgotPasswordForm` | Nhập email, OTP và mật khẩu mới hai lần |
| F01 | `LoginForm` | Đăng nhập. Form đầu tiên khi chạy chương trình |
| F01 | `RegisterForm` | Đăng ký tài khoản, lưu luôn hồ sơ ban đầu |
| F01 | `SettingsForm` | Email, mật khẩu, hiển thị, tùy chọn gợi ý và hủy tài khoản |
| F01 | `VerifyEmailForm` | Xác minh email hiện tại hoặc xác nhận đổi địa chỉ bằng OTP |
| F02 | `MatchJobForm` | Tìm kiếm và ghép cặp: việc hợp với tôi, xếp theo điểm |
| F02 | `MatchWorkerForm` | Người làm hợp với một tin của tôi, mời ứng tuyển |
| F03 | `ChatForm` | Đàm phán qua chat: nhắn tin, ra giá, chốt giá. Tự tải lại mỗi 3 giây |
| F03 | `OfferForm` | Ra giá hoặc trả giá |
| F04 | `AvailabilityForm` | Khai giờ rảnh và giờ bận để hệ thống tìm giờ chung |
| F04 | `BookingForm` | Gửi lời mời, hoặc đề nghị đổi giờ cho buổi hẹn đã xác nhận |
| F04 | `ScheduleForm` | Đặt lịch: các buổi hẹn, đồng ý, từ chối, đổi giờ, hủy, xác nhận đã xong |
| F05 | `RewardAdminForm` | Quản trị viên quản lý quà và phiếu quà |
| F05 | `RewardEditForm` | Quản trị viên thêm quà mới |
| F05 | `RewardForm` | Đổi TimeCoin lấy quà và xem phiếu quà |
| F06 | `StatementForm` | Ví và sao kê: số dư, giao dịch theo kỳ, tải CSV |
| F07 | `RateForm` | Chấm sao, chọn nhãn và viết nhận xét |
| F07 | `RatingForm` | Đánh giá hai chiều sau khi hoàn thành hợp đồng |
| F08 | `EvidenceForm` | Điều khoản, tệp kết quả và chat để phân xử tranh chấp |
| F08 | `ReportAdminForm` | Quản trị viên xem hàng đợi tố cáo và tranh chấp |
| F08 | `ReportCreateForm` | Gửi tố cáo về một tin, lịch hẹn, hợp đồng hoặc thành viên |
| F08 | `ReportDecideForm` | Quản trị viên phân xử tranh chấp hoặc kết luận tố cáo |
| F08 | `ReportDetailForm` | Chi tiết một đơn: lịch sử xử lý và các bước tiếp theo |
| F08 | `ReportForm` | Đơn tố cáo tôi gửi và tranh chấp của tôi |
| F09 | `MemberForm` | Hồ sơ công khai: kỹ năng, việc đã làm, đã đăng, đánh giá, chứng chỉ |
| F09 | `ProfileEditForm` | Sửa tên, giới thiệu, hình thức và tùy chọn gợi ý |
| F09 | `ProfileForm` | Hồ sơ của tôi: thông tin, ảnh, CV, kỹ năng |
| F09 | `SkillForm` | Khai thêm một kỹ năng |
| F10 | `AssistantForm` | Trợ lý: hỏi bằng tiếng Việt, tìm việc, tìm người, tra hướng dẫn |
| F10 | `ServiceForm` | Khai dịch vụ để trợ lý giới thiệu tôi cho người khác |
| F10 | `SlotForm` | Khai giờ làm cho tin tôi đăng |
| F11 | `CredentialAdminForm` | Quản trị viên xem hồ sơ chứng chỉ của mọi người |
| F11 | `CredentialForm` | Chứng chỉ của tôi |
| F11 | `CredentialReviewForm` | Quản trị viên đối chiếu bản gốc với ảnh đã che rồi quyết định |
| F11 | `CredentialUploadForm` | Tải chứng chỉ lên, xem trước trang đầu |
| F11 | `ProofForm` | Chứng thực có chữ ký số: xem, cấp, đình chỉ, mở lại, thu hồi |
| F11 | `RedactForm` | Chủ chứng chỉ kéo chuột để che thông tin, xem lại rồi gửi duyệt |
| F12 | `ApplicantForm` | Người đăng tin xem đơn, chọn hoặc từ chối |
| F12 | `ApplyForm` | Gửi đơn ứng tuyển |
| F12 | `JobDetailForm` | Chi tiết một tin, ứng tuyển |
| F12 | `JobEditForm` | Đăng tin mới hoặc sửa tin |
| F12 | `JobForm` | Tìm việc làm và ứng tuyển |
| F12 | `MyApplicationForm` | Đơn ứng tuyển tôi đã gửi |
| F12 | `MyJobForm` | Tin tôi đăng: đăng, sửa, đóng, xem đơn |
| F12 | `NearbyForm` | Việc trực tiếp ở gần một vị trí |
| F13 | `EscrowForm` | Ký quỹ, giải ngân, hoàn tiền, hủy kèo |
| F13 | `HoldForm` | Người thuê đọc điều khoản rồi khóa TimeCoin |
| F14 | `CodeForm` | Người thuê tạo mã, người làm nhập mã hoặc quét QR để xác nhận bắt đầu và kết thúc |
| F14 | `ContractForm` | Vòng đời hợp đồng: bắt đầu, check-in, check-out, nộp kết quả, tranh chấp |
| F15 | `NotificationForm` | Hộp thông báo |
| F15 | `PenaltyForm` | Phạt thành viên liên quan đến một cảnh báo |
| F15 | `RiskForm` | Quản trị viên theo dõi dấu hiệu buôn điểm và nhiều tài khoản |

## Lỗi thường gặp

| Hiện tượng | Cách xử lý |
| --- | --- |
| `release version 21 not supported` | NetBeans đang dùng JDK cũ. Bấm phải project, **Properties → Build → Compile**, chọn **Java Platform** 21 |
| `Could not resolve dependencies` | Mất mạng ở lần chạy đầu. Có mạng rồi bấm Run lại |
| Báo "TimeBank đang chạy rồi" | Chương trình cũ còn mở. Đóng nó, hoặc bấm nút vuông đỏ trong cửa sổ Output |
| PostgreSQL không bật, mã lỗi `0xc0000135` hoặc `-1073741515` | Máy thiếu [Visual C++ Redistributable x64](https://aka.ms/vs/17/release/vc_redist.x64.exe), cài rồi chạy lại |
| Tải tệp PDF đầu tiên phải chờ lâu | Máy chủ đang dò phông chữ của Windows, có thể mất hơn 30 giây. Các tệp sau nhanh hơn |
| Cổng 8080 bận | Chương trình tự chọn cổng khác, form vẫn chạy bình thường |
| Chữ Việt trong cửa sổ Output bị vỡ | Thêm `-J-Dstdout.encoding=UTF-8` vào `netbeans_default_options` trong `etc/netbeans.conf` của NetBeans. Chữ trên form không bị ảnh hưởng |
| Không tìm thấy máy chủ | Kiểm tra thư mục được chọn bởi `timebank.webDir` hoặc `TIMEBANK_WEB_DIR`. |
| Không khởi động được TimeBank | Kiểm tra dịch vụ `postgresql-x64-17` và nhật ký `.runtime\swing-backend-8081.log` trong dự án máy chủ. |
| Cổng 8081 đang được sử dụng | Kiểm tra ứng dụng đang nghe trên cổng đó. Swing sẽ không tự dừng tiến trình khác. |

Nút **Build** của project không chạy test cho nhanh. Muốn chạy test thì bấm **Test** (Alt+F6). GitHub Actions kiểm tra bản mẫu độc lập trên Windows bằng `tests/desktop.ps1`.
