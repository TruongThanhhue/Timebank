# Bản cuối (nền develop d110db7)

## Chạy
mvn clean package
powershell.exe -NoProfile -File .\tools\identity.ps1 -Demo   (PostgreSQL 17) rồi mở http://127.0.0.1:8080

## Quy tắc đảo bút toán
1. Chỉ ADMIN đang hoạt động, không đảo giao dịch của chính mình; lý do từ 10 ký tự.
2. Chỉ đảo đổi quà, bằng nút **Hủy phiếu** của [F05](rewards.md) (lệnh nạp xu cũ nếu có thì gọi `tb.reverse_command`, từ V29 không còn nạp xu). Tiền hợp đồng xử lý bằng hoàn tiền hoặc phân xử, không đảo.
3. Đảo toàn phần, một lần, trong 7 ngày; không đảo một lệnh đảo. Giữ nguyên dòng gốc.
4. Đảo đổi quà thì trả lại tồn kho và phiếu quà thành đã hủy. Phiếu đã trao quà thì không đảo được. Thu hồi lệnh nạp cũ bị từ chối nếu số dư không đủ.

## Chưa kiểm chứng
Java chưa build bằng Maven; ArchUnit, API thật, trình duyệt và trợ lý AI chưa chạy.
