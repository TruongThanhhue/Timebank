# F06 – Sổ cái và sao kê

- `GET /api/v1/me/wallet` → `{"balance":-45,"creditLimit":100}`. Từ V30, `creditLimit` là mức được nợ khi thuê (0 cho tới khi xong 3 việc cho 3 người thuê khác nhau).
- `GET /api/v1/me/statement?from&to&reason&beforeId&limit&snapshotId` (kỳ [from, to), limit 1–100, mới nhất trước)
  → `{"openingBalance":0,"closingBalance":-45,"to":null,"nextBeforeId":null,"snapshotId":7,"entries":[{"postingId":7,"transactionId":"…","contractId":"…","reason":"REFUND","delta":50,"balanceAfter":-45,"postedAt":"…"}]}`
- `GET /api/v1/me/statement.csv?from&to&reason&snapshotId` → toàn bộ kỳ đã lọc.

`delta` dương là tăng, âm là giảm. Thời gian gửi lên theo ISO-8601 kèm múi giờ (dấu + trong URL viết `%2B`), trả về UTC.
Số dư đầu/cuối kỳ tính trên toàn bộ sổ, không phụ thuộc bộ lọc `reason`. `reason` không có trong sổ thì trả 400 `INVALID_FILTER`, giống bộ lọc của F12.
**Một lần xem, một thời điểm:** trang đầu trả về `snapshotId`, là dòng sổ mới nhất lúc đó. Gửi lại `snapshotId` cho các trang sau và CSV thì bảng, số dư cuối kỳ và CSV luôn khớp nhau, dù có giao dịch mới tới giữa chừng. Sổ chỉ ghi thêm vào cuối nên cắt tại một dòng là đủ. Làm mới hoặc đổi bộ lọc thì lấy mốc mới.

Test: `StatementServiceTest` (mvn test) và `tests/ledger.sql` (chạy qua tools/identity.ps1).

Màn "Ký quỹ & Ví" lọc theo ngày, theo loại và tải CSV của đúng kỳ đang lọc. "Đến ngày" tính hết ngày đó theo giờ máy.

**Thứ tự khóa:** ví thành viên và ví ký quỹ theo id, rồi dòng quà (`tb.reward`) nếu là đổi quà hoặc hủy phiếu quà, ví hệ thống (quỹ phí, phát hành) sau cùng. Ký quỹ, quyết toán, tặng coin, đổi quà và đảo giao dịch đều theo thứ tự này. Lệnh mới có khóa thêm bảng khác thì phải xếp vào cùng thứ tự, nếu không có thể chờ vòng.
