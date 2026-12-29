# Chạy TimeBank bằng NetBeans 29

Cả 56 màn hình đều có một cặp `.java` và `.form`. NetBeans 29 sinh `initComponents()` từ bố cục trong **Design**. Ứng dụng dùng chung API với website. Hãy mở thư mục có `pom.xml` và `Run_Swing.cmd` của bản Designer56.

## Chuẩn bị

- Windows 10 hoặc 11, 64 bit.
- JDK 21 trở lên. Kiểm tra trong NetBeans: **Tools → Java Platforms**.
- NetBeans 29.
- Lần chạy đầu Maven cần tải thư viện. Bản đồ Esri cần mạng. Có thể nhập tọa độ khi không tải được bản đồ.

## Chạy

1. Khởi động máy chủ web TimeBank ở cổng 8081. Giải nén bản Swing vào thư mục riêng, ví dụ `C:\TimebankSwing`.
2. NetBeans: **File → Open Project**, chọn thư mục `Timebank` có biểu tượng Maven.
3. Bấm phải vào project, chọn **Set as Main Project**, rồi bấm **Run** (F6).
4. Đăng nhập bằng tài khoản trên máy chủ đang kết nối hoặc bấm **Đăng ký**. Thư xác minh gửi qua Gmail nếu đã làm [bước cài Gmail](#gửi-thư-xác-minh-qua-gmail), nếu chưa thì liên kết hiện ở dòng `[DEV MAIL]` trong cửa sổ máy chủ.
5. Muốn thử hai người cùng lúc, bấm **Mở thêm cửa sổ** và đăng nhập tài khoản khác. Đóng cửa sổ cuối cùng là chương trình tắt.

## Dùng chung PostgreSQL với web

Mở `Run_TimeBank.cmd` trong dự án web nếu máy chủ chưa chạy. Ở dự án Swing, mở `Run_Swing.cmd` hoặc nhấn **F6** trong NetBeans. Swing mặc định kết nối `http://127.0.0.1:8081`. Nếu kết nối thất bại, ứng dụng sẽ báo lỗi và dừng. Đóng Swing vẫn giữ nguyên máy chủ web. Để chọn máy chủ cục bộ khác, thêm `-Dtimebank.webPort=8083` vào VM options của action Run và thay số cổng tương ứng.

## Gửi thư xác minh qua Gmail

Máy chủ là nơi gửi thư, nên cấu hình phải nằm ở dự án đang chạy máy chủ. Swing dùng chung máy chủ với web thì đó là dự án web.

1. Mở `Cai_Gmail.cmd` trong dự án Swing.
2. Nhập địa chỉ Gmail gửi thư và mật khẩu ứng dụng 16 chữ, có dấu cách hay không đều được.
3. Nhập thư mục dự án web, nơi có `Run_TimeBank.cmd`. Chỉ dùng bản mẫu độc lập thì bấm Enter.
4. Script gửi một thư thử về chính hộp thư đó. Gửi được mới lưu vào `config/mail.properties` của cả hai dự án.
5. Tắt máy chủ TimeBank rồi mở lại, sau đó đăng ký bằng một hộp thư thật.

Mật khẩu chỉ nằm trong `config/mail.properties` trên máy, git bỏ qua tệp này. Đừng gửi tệp đó cùng project. Cách tạo mật khẩu ứng dụng ở [docs/identity.md](identity.md#gửi-thư-thật-qua-gmail).

## Thanh điều hướng và bản đồ

- Bấm tên một nhóm ở sidebar để mở hoặc thu gọn các chức năng con. Nút ba gạch ẩn hoặc hiện sidebar. Trên cùng có số dư, thông báo và menu tài khoản. Trang quản trị dành riêng cho ADMIN.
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

Tài khoản mới đăng ký phải xác minh email mới có 50 TimeCoin. Liên kết xác minh nằm ở dòng `[DEV MAIL]` trong cửa sổ **Output**, chép vào nút **Xác minh email** ở form đăng nhập.

## Sửa form

Mở **Source Packages → vn.edu.timebank.desktop**, chọn lớp cần sửa và mở tab **Design**. Dùng **Navigator** để chọn thành phần, kéo thả trong Design, chỉnh **Properties** và lưu bằng **Ctrl+S**. Dùng **Preview Design** để xem từng form và **F6** để mở ứng dụng. NetBeans quản lý phần `initComponents()` và các biến thành phần. Giữ cả hai tệp cùng tên khi chia sẻ.

- **MainForm** chứa `pnlRail` và `pnlMenu` bên trái, `pnlTop` phía trên, `scrPage` hiển thị trang được chọn. Từng menu con là một panel, gồm `pnlJobs`, `pnlSchedule`, `pnlWallet`, `pnlProfile`, `pnlSettings`, `pnlAdmin`. Menu tài khoản `account` nằm trong **Other Components**. Trong Design, cuộn danh sách hoặc chọn nhóm trong Navigator. Khi chạy, ứng dụng mở nhóm đang dùng và kiểm tra quyền quản trị.
- **HomeForm** chứa các nút truy cập nhanh, năm ô thống kê và hai bảng. Mở riêng form tương ứng để sửa nội dung mỗi trang. Nút **Đăng nhu cầu** chung cho nhóm việc làm nằm trong `MainForm.pnlJobHeader` còn bộ lọc nằm ở `f12.JobForm`.
- **f02.MatchWorkerForm** là hộp thoại **Gợi ý người làm** mở từ **Việc làm → Tin của tôi**. Chọn `pnlBody` để sửa bảng và hàng nút của hộp thoại.
- **f12.NearbyForm** và **f12.JobEditForm** có `pnlLocation` chứa nút GPS, ô tọa độ, nút bỏ chọn, hai nút thu phóng và `lblMap`. Khi chạy, `lblMap` vẽ bản đồ thật. Ở trang đăng tin, chọn **Trực tiếp** để hiện nhóm này.
- **f01.SettingsForm** chứa năm tab. Trong Design, chọn từng tab để chỉnh các ô và nút bên trong.
- **f14.CodeForm** hiển thị mã cho người tạo. Người xác nhận có thể nhập 6 chữ số, quét QR hoặc chọn ảnh bằng trình duyệt. Ảnh được đọc tại thiết bị. Sau khi Swing nhận mã, kiểm tra thông tin rồi nhấn **Xác nhận**.

Các dòng như "Tên công việc" hay "Mô tả công việc hiện ở đây." trong Design là chữ mẫu, khi chạy được thay bằng dữ liệu thật. Design dùng màu và phông chữ của chế độ sáng. Dữ liệu API, ảnh hồ sơ, quyền người dùng, trạng thái menu và giao diện tối chỉ áp dụng khi chạy. Kiểu viền và khoảng cách có thể khác nhẹ theo giao diện NetBeans, FlatLaf và tỉ lệ màn hình.

| Lớp | Việc |
| --- | --- |
| `DesktopApp` | Hàm `main`, mở form đăng nhập |
| `LocalServer` | Kết nối máy chủ web dùng chung hoặc chạy bản mẫu độc lập |
| `Workspace`, `Style` | Điều hướng, màu và phông chữ, giao diện sáng và tối |
| `Mark` | Biểu tượng vẽ bằng nét vector. Tab Design cần tệp ảnh nên form dùng PNG trong `src/main/resources/desktop/icons`, khi chạy `Style.sharp` thay PNG bằng `Mark` cùng tên để không mờ ở màn hình 125%, 150% |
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
| F01 | `ForgotPasswordForm` | Quên mật khẩu: gửi liên kết rồi đặt mật khẩu mới |
| F01 | `LoginForm` | Đăng nhập. Form đầu tiên khi chạy chương trình |
| F01 | `RegisterForm` | Đăng ký tài khoản, lưu luôn hồ sơ ban đầu |
| F01 | `SettingsForm` | Email, mật khẩu, hiển thị, tùy chọn gợi ý và hủy tài khoản |
| F01 | `VerifyEmailForm` | Nhập liên kết xác minh trong thư, xong thì được tặng 50 TimeCoin |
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
| Đăng ký xong không thấy thư | Xem mục Spam. Vẫn không có thì chạy lại `Cai_Gmail.cmd`, nhập đúng thư mục dự án web rồi mở lại máy chủ |
| Chưa kết nối được TimeBank | Kiểm tra máy chủ web đã chạy và trình duyệt mở được `http://127.0.0.1:8081/api/v1/skills` rồi chạy lại Swing |

Nút **Build** của project không chạy test cho nhanh. Muốn chạy test thì bấm **Test** (Alt+F6). GitHub Actions kiểm tra bản mẫu độc lập trên Windows bằng `tests/desktop.ps1`.
