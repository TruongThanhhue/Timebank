# Đề xuất dữ liệu chung cho TimeBank

Nhóm cần thống nhất các mục sau trước khi ghép F01 và F09. Đây là quy ước đề xuất, chưa tạo bảng trong PR này.

| Dữ liệu | Quy ước PostgreSQL 17 |
|---|---|
| Thành viên | `tb.member.id` kiểu UUID. F01 tạo một lần. F13 tự mở ví bằng trigger khi đã cài migration ký quỹ. |
| Đăng nhập | `tb.account.id` tham chiếu cùng UUID. JWT dùng UUID này làm `sub`. |
| Hồ sơ | `tb.member_profile.member_id` tham chiếu thành viên. F09 ghi và F10 đọc. Chế độ không ưu tiên lưu NULL. |
| Kỹ năng | `tb.skill.code` là mã dùng chung. Tách mức tự khai của F09 khỏi chứng thực của F11. |
| Đánh giá | `tb.review` cho duyệt chứng thực F11. `tb.contract_review` cho đánh giá sau hợp đồng F07. |
| Hợp đồng | `tb.contract.employer_id` và `worker_id` xác định hai bên. Đề xuất chỉ cho đánh giá khi `tb.escrow.state` là RELEASED. |

## Bước tiếp theo

Người phụ trách tích hợp cùng Tùng chọn bộ migration gốc và cách chạy SQL trước khi merge F01. Nhánh F10/F11/F13 đã có V1–V7, nhánh của Tùng có V2 và V7 riêng. Nếu giữ bộ V1–V7, cần đưa bộ này vào môi trường tích hợp trước khi chạy migration bổ sung. Nếu tách lại cho database mới, cập nhật số phiên bản và phụ thuộc ở mọi nhánh trước khi ghép. Giữ nguyên lịch sử tại các database đã chạy migration.
