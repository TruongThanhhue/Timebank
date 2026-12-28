# Dữ liệu dùng chung của TimeBank

| Thành phần | Quy ước |
|---|---|
| F01 | `tb.member.id` là UUID gốc. `tb.account.id` và JWT `sub` dùng cùng giá trị. F13 tự mở ví khi tạo thành viên. |
| F09 | `tb.member_profile.member_id` tham chiếu thành viên. F09 ghi hồ sơ. F10 đọc tùy chọn khi dùng cùng database. `EITHER` được lưu thành NULL. |
| Kỹ năng | `tb.skill.code` là mã chung. `tb.member_skill.self_declared_level` của F09 từ 1 đến 5. `tb.verified_skill` của F11 từ 1 đến 3. |
| F04 | Dùng chung `tb.availability` và `tb.free_time` từ V6. V15 bổ sung `tb.booking`, `tb.booking_event` và khóa theo thành viên. [Quy tắc giữ chỗ](scheduling.md). |
| F07 | V46 thêm nhận xét, điểm nổi bật và cờ ẩn vào `tb.rating` (có từ V19), view `tb.rating_board` giữ mọi luật (ai được gửi, hạn 14 ngày, khi nào hiện), view `tb.reputation` có điểm theo từng vai. `tb.review` thuộc F11. Xem [đánh giá](ratings.md). |
| F08 | [Tố cáo và tranh chấp](disputes.md) dùng chung `tb.report` với ví, theo dõi qua `tb.report_event`, chỉ F13 phân xử tiền. |
| F10 | Hội thoại nằm ở `tb.chat_thread` (V7), dịch vụ ở `tb.service_offer`, ca dự kiến ở `tb.job_schedule`. Ca dự kiến chỉ để tìm việc theo lịch, giờ thật vẫn là thỏa thuận của F03. V47 thêm hàm `tb.assistant_jobs` giữ mọi điều kiện lọc việc và view `tb.open_title` để trợ lý học từ trong tiêu đề tin. Tính năng đổi luật thì sửa hướng dẫn tương ứng trong `tb.search_doc` (`kind` là `FAQ`). Xem [trợ lý](assistant.md). |
| F12 | V16 mở rộng `tb.job` và giữ khóa đôi của `tb.application`. Bảng `tb.job_submission` lưu lời ứng tuyển và trạng thái. Xem [quy tắc ứng tuyển](jobs.md). |
| F02 | V38 thêm view `tb.match_pair` (cặp tin và người nộp đơn được), `tb.reputation`, bảng `tb.job_invite`, cột `member_profile.open_to_work`, hàm `tb.free_with` (giờ rảnh chung, dùng `tb.scheduling_free` của F04), `tb.find_jobs` và hai chỉ mục theo người trên `tb.contract`. Đổi luật nộp đơn của F12 thì sửa cả `tb.match_pair`. Xem [quy tắc ghép cặp](matching.md). |
| F03 | V27 thêm `tb.negotiation_message`. Mã phòng chat là `tb.job_submission.id`. Thỏa thuận cuối là dòng có `status` ACCEPTED. Xem [quy tắc thương lượng](negotiation.md). |
| F01, F13 | V30 thêm `account.email_verified_at`, `account.closed_at`, bảng `tb.welcome` (mỗi hộp thư một dòng) và hàm `tb.hiring_limit` (được nợ bao nhiêu khi thuê). |
| F13 | V28 thêm `tb.agreed_price` (nơi duy nhất quyết định giá ký quỹ) và view `tb.escrow_board`. V29 chỉ còn một chat F03, không nạp xu, tiền phạt được ghi nợ vào ví. Xem [quy tắc ký quỹ](escrow.md). |
| F05 | V43 thêm hạn đổi, số lần đổi và cờ ẩn vào `tb.reward`, thêm phiếu quà `tb.redemption` (`id` trùng mã giao dịch trừ TimeCoin) và hàm `tb.gift_coins`. Hủy phiếu đi qua `tb.reverse_command`. Xem [ưu đãi](rewards.md). |
| Hợp đồng | `tb.contract.employer_id` và `worker_id` xác định hai bên. Đánh giá được khi `tb.escrow.state` là RELEASED hoặc RESOLVED. |
| F14 | V39 thêm view `tb.contract_submission_time` (giờ nộp thật, có cả khi phải duyệt tay), cột `tb.otp.issue_id` và bảng `tb.otp_attempt` (mỗi lượt nhập OTP một dòng, không sửa, không xóa). Bằng chứng nghiệm thu vẫn là `tb.evidence_file` và `tb.otp_use`. Xem [nghiệm thu](contract.md). |

V40 của F14 thêm cột `phase` (`CHECK_IN` hoặc `CHECK_OUT`) cho `tb.otp` và `tb.otp_attempt`, cùng bảng `tb.issued_visit_code` chỉ giữ mã băm của các mã đã cấp. Dòng `accepted` trong `tb.otp_attempt` là biên nhận của từng mốc. Ứng dụng không đọc được các bảng này, chỉ gọi hàm `tb.issue_checkin`, `tb.use_checkin`, `tb.issue_otp` và `tb.use_otp`. Trigger `checkin_before_start` chặn việc tại chỗ bắt đầu khi chưa Check-in.

Giữ lịch sử V1–V7, dùng V8 cho xác thực, V9 cho tích hợp hồ sơ và V10 cho vai trò USER/ADMIN. [V11](credential-upload.md) lưu chứng chỉ riêng tư. [V12](credential-review.md) thêm xét duyệt từng phiên bản đã che. Tải lên chưa tạo bản ghi trong `tb.credential` và không cấp quyền nhận việc. [V13](credential-signing.md) cấp chứng thực có chữ ký và bảo toàn khóa ngoại từ hợp đồng cũ. Tra [hướng dẫn nâng cấp](database.md) trước khi chạy SQL. Module bên ngoài đọc tóm tắt thành viên qua `identity.application.port.in.MemberQuery` từ adapter đầu ra của mình.
