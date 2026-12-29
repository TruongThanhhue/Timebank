# Chạy TimeBank bằng NetBeans 29

Bản form Java Swing kéo thả, đủ F01–F15. Mỗi form gồm một tệp `.java` và một tệp `.form`, mở được ở tab **Design** của NetBeans. Bấm Run là PostgreSQL 17 và máy chủ tự bật cùng form, không cần cài database.

## Chuẩn bị

- Windows 10 hoặc 11, 64 bit.
- JDK 21 trở lên. Kiểm tra trong NetBeans: **Tools → Java Platforms**.
- NetBeans 29.
- Có mạng ở lần chạy đầu để Maven tải thư viện, khoảng 200 MB. Các lần sau không cần mạng.

## Chạy

1. Giải nén vào thư mục ngắn, không dấu, ví dụ `C:\Timebank`. Nếu dùng Git thì clone rồi chuyển sang nhánh `develop-form`.
2. NetBeans: **File → Open Project**, chọn thư mục `Timebank` có biểu tượng Maven.
3. Bấm phải vào project, chọn **Set as Main Project**, rồi bấm **Run** (F6).
4. Chờ form **Đăng nhập TimeBank** hiện ra. Chọn một **Tài khoản mẫu** rồi bấm **Đăng nhập**.
5. Muốn thử hai người cùng lúc, bấm **Mở thêm cửa sổ** và đăng nhập tài khoản khác. Đóng cửa sổ cuối cùng là chương trình tắt.

Trong lúc chạy, bản web cũng mở được tại http://127.0.0.1:8080, dùng chung dữ liệu với form.

Mọi tài khoản mẫu có mật khẩu `TrangThai123`.

| Tài khoản | Dùng để thử |
| --- | --- |
| `mai@demo.test`, `bao@demo.test` | Chat, ra giá, ký quỹ, nghiệm thu, đánh giá |
| `ha@demo.test`, `nam@demo.test` | Đăng tin, gợi ý việc, việc ở gần |
| `an@demo.test` | Giờ rảnh, đặt lịch |
| `binh@example.test`, `lan@example.test` | Duyệt kết quả, tranh chấp |
| `admin@demo.test`, `admin1@example.test` | Các form quản trị |

Dữ liệu nằm trong `.runtime/netbeans`, tắt mở lại vẫn còn. Muốn về dữ liệu mẫu ban đầu: đóng chương trình, bấm phải vào project, chọn **Run Maven → Chạy lại từ dữ liệu mẫu**.

Tài khoản mới đăng ký phải xác minh email mới có 50 TimeCoin. Liên kết xác minh nằm ở dòng `[DEV MAIL]` trong cửa sổ **Output**, chép vào nút **Xác minh email** ở form đăng nhập.

## Sửa form

Mở **Source Packages → vn.edu.timebank.desktop**, bấm đúp vào form, chọn tab **Design** rồi kéo thả. Code trong `initComponents` do NetBeans sinh, đừng sửa tay. Code của mình viết ở phần trên và trong các hàm `btn…ActionPerformed`.

| Lớp | Việc |
| --- | --- |
| `DesktopApp` | Hàm `main`, mở form đăng nhập |
| `LocalServer` | Bật PostgreSQL, chạy migration và dữ liệu mẫu, bật máy chủ |
| `Api` | Gọi REST API, giữ token đăng nhập |
| `Ui` | Hàm dùng chung: chạy nền, báo lỗi, đổ bảng, định dạng ngày giờ |

Form chỉ hiển thị và gọi API. Luật nghiệp vụ nằm ở máy chủ như bản web, nên sửa luật một chỗ là cả hai bản cùng đổi.

## Form theo chức năng

| Mã | Form | Việc |
| --- | --- | --- |
| Chung | `StartForm` | Màn hình chờ trong lúc database và máy chủ khởi động |
| Chung | `MainForm` | Cửa sổ chính: thanh trên, menu bên trái, form đang mở nằm trong pnlContent |
| Chung | `HomeForm` | Trang chủ: số liệu của tôi, việc gợi ý và thông báo mới |
| F01 | `AccountAdminForm` | Quản trị viên xem danh sách tài khoản và mở khóa |
| F01 | `ForgotPasswordForm` | Quên mật khẩu: gửi liên kết rồi đặt mật khẩu mới |
| F01 | `LoginForm` | Đăng nhập. Form đầu tiên khi chạy chương trình |
| F01 | `RegisterForm` | Đăng ký tài khoản, lưu luôn hồ sơ ban đầu |
| F01 | `SettingsForm` | Cài đặt: email, mật khẩu, hủy tài khoản |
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
| F14 | `CodeForm` | Check-in, check-out: người thuê tạo mã kèm QR, người làm nhập mã |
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
| Vẫn lỗi | Xóa thư mục `.runtime/netbeans` rồi bấm Run lại |

Nút **Build** của project không chạy test cho nhanh. Muốn chạy test thì bấm **Test** (Alt+F6). GitHub Actions tự thử nút Run trên Windows bằng `tests/desktop.ps1`.
