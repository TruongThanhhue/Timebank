# Bản cuối (nền develop d110db7)

## Chạy
mvn clean package
powershell.exe -NoProfile -File .\tools\identity.ps1 -Demo   (PostgreSQL 17) rồi mở http://127.0.0.1:8080

## Quy tắc đảo bút toán
1. Chỉ ADMIN đang hoạt động, không đảo giao dịch của chính mình; lý do từ 10 ký tự.
2. Chỉ đảo nạp xu và đổi quà. Tiền hợp đồng xử lý bằng hoàn tiền hoặc phân xử, không đảo.
3. Đảo toàn phần, một lần, trong 7 ngày; không đảo một lệnh đảo. Giữ nguyên dòng gốc.
4. Thu hồi xu đã nạp bị từ chối nếu số dư không đủ. Đảo đổi quà thì trả lại tồn kho.

## Chưa kiểm chứng
Java chưa build bằng Maven; ArchUnit, API thật, trình duyệt và trợ lý AI chưa chạy.
