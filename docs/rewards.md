# F05 · Ưu đãi và quà tặng

## Nhớ trong một câu

**Thành viên dùng TimeCoin kiếm được từ việc làm để đổi quà. Trừ TimeCoin, bớt kho và phát phiếu nằm trong một giao dịch. Quản trị viên xem mã phiếu rồi trao quà.**

| Hàm trong `RewardUseCase` | HTTP (tiền tố `/api/v1`) | Ý nghĩa |
|---|---|---|
| `listAvailable` | GET `/rewards` | `coins` là số TimeCoin được dùng để đổi, `items` là quà đang hiện, còn hàng, còn hạn |
| `redeem` | POST `/rewards/{id}/redeem` | Đổi một phần, trả 201 và phiếu quà |
| `myVouchers` | GET `/rewards/mine` | 100 phiếu gần nhất của tôi, phiếu đang chờ đứng trước |
| `listAll`, `add` | GET, POST `/admin/rewards` | Mọi quà, thêm quà |
| `addStock` | POST `/admin/rewards/{id}/stock` `{"add":5}` | Thêm hàng |
| `show` | PUT `/admin/rewards/{id}/active` `{"active":false}` | Ẩn hoặc hiện lại |
| `vouchers` | GET `/admin/redemptions?code=E4CD8-ABDCB` | Tìm phiếu theo mã. Bỏ trống `code` thì ra các phiếu đang chờ |
| `use` | POST `/admin/redemptions/{id}/use` | Đã trao quà |
| `cancel` | POST `/admin/redemptions/{id}/cancel` `{"reason":"…"}` | Hủy phiếu, hoàn TimeCoin, trả kho |

`redeem` và `cancel` cần header `Idempotency-Key` là một UUID. Mọi đường dẫn `/admin` chỉ dành cho ADMIN.

## Phiếu quà

```mermaid
stateDiagram-v2
  [*] --> ISSUED: đổi quà, trừ TimeCoin
  ISSUED --> USED: quản trị viên đã trao quà
  ISSUED --> CANCELLED: quản trị viên hủy, hoàn đủ TimeCoin
```

`USED` và `CANCELLED` là điểm cuối, không quay lại được.

## Đường đi của một yêu cầu

`RewardController` → `TransactionalReward` (mở giao dịch) → `RewardService` → `RewardRepository` (interface) → `JdbcRewardRepository` → hàm SQL `tb.redeem`

| File | Chỉ cần nhớ |
|---|---|
| `reward/domain/Reward` | Quà hợp lệ là gì: tên, giá, số lượng, hạn |
| `reward/application/service/RewardService` | Ghép các bước, kiểm tra lý do hủy |
| `reward/adapter/out/jdbc/JdbcRewardRepository` | Gọi SQL, đổi mã lỗi thành câu tiếng Việt |
| `V43__reward_voucher.sql` | Bảng `tb.redemption`, ba hàm `gift_coins`, `redeem`, `cancel_voucher` |
| `static/rewards.js` | Trang **Ưu đãi** và mục **Quà tặng** trong Trang quản trị |

## Quy tắc

1. **Chỉ TimeCoin kiếm được từ việc làm mới đổi được quà.** `tb.gift_coins` = số nhỏ hơn giữa số dư và (đã kiếm − đã đổi quà). 50 TimeCoin chào mừng không tính, nên lập nhiều tài khoản để nhận chào mừng cũng không lấy được quà.
2. Mỗi quà có số lần tối đa cho một người (`per_member`). Phiếu đã hủy không tính vào số lần.
3. Tên, giá và hạn không sửa được sau khi thêm. Muốn đổi thì ẩn quà cũ và thêm quà mới, nhờ vậy giá đang xem luôn là giá bị trừ.
4. Ẩn quà thì không ai đổi thêm được, phiếu đã phát vẫn có giá trị.
5. Hủy phiếu dùng lại [quy tắc đảo bút toán](FINAL.md): hoàn toàn bộ, một lần, trong 7 ngày, lý do từ 10 ký tự, quản trị viên không tự hủy phiếu của mình. Đã trao quà thì không hủy được. Thành viên nhận thông báo kèm lý do.

## Mã lỗi khi đổi và hủy

| Mã | HTTP | Khi nào |
|---|---|---|
| `NOT_ENOUGH_COINS` | 409 | Không đủ TimeCoin kiếm được |
| `OUT_OF_STOCK`, `REWARD_EXPIRED`, `REWARD_LIMIT` | 409 | Hết hàng, hết hạn, đã đổi đủ số lần |
| `REWARD_NOT_FOUND` | 404 | Không có quà, hoặc quà đang ẩn |
| `IDEMPOTENCY_CONFLICT` | 409 | Khóa đã dùng cho người khác hoặc quà khác |
| `VOUCHER_CLOSED`, `VOUCHER_USED`, `ALREADY_REVERSED` | 409 | Phiếu đã trao hoặc đã hủy |
| `NOT_REVERSIBLE` | 409 | Phiếu đổi quá 7 ngày |
| `FORBIDDEN` | 409 | Quản trị viên hủy phiếu của chính mình |

## Câu hỏi vấn đáp thường gặp

**Hai người cùng đổi món cuối cùng thì sao?** `tb.redeem` khóa dòng quà bằng `FOR UPDATE` rồi mới đọc số lượng. Người thứ hai chờ, sau đó thấy kho bằng 0 và nhận `OUT_OF_STOCK`. Người này chưa bị trừ gì vì cả hàm nằm trong một giao dịch.

**Một người bấm đổi nhiều món cùng lúc có tiêu quá số đã kiếm không?** Không. Hàm khóa ví của người đó trước, nên các lần đổi xếp hàng, mỗi lần đều thấy lần trước.

**Mất mạng sau khi bấm thì sao?** Màn hình giữ nguyên khóa, bấm lại thì nhận đúng phiếu cũ. Mã phiếu (`redemption.id`) chính là khóa đó, nên một khóa có đúng một phiếu.

**Vì sao khóa ví trước, khóa quà sau?** Mọi lệnh tiền trong hệ thống đều khóa ví trước ([thứ tự khóa](ledger.md)). Nếu đổi quà khóa ngược lại thì lệnh đổi và lệnh hủy phiếu có thể chờ nhau mãi.

**Trao quà và hủy phiếu cùng lúc thì ai thắng?** Cả hai đều chỉ đổi được phiếu đang `ISSUED`. Ai khóa được dòng phiếu trước thì thắng, người kia nhận lỗi. Hủy mà thua thì tiền hoàn cũng được hoàn tác, vì trigger `cancel_voucher` chạy trong cùng giao dịch với lệnh đảo.

**Mã phiếu có đoán được không?** 10 số hex ngẫu nhiên, khoảng một nghìn tỷ khả năng, và chỉ ADMIN tra được mã.

**Vì sao luật nằm trong SQL mà không trong Java?** Đủ tiền, còn hàng, đủ lượt đều phải xét sau khi khóa dòng. Tài khoản ứng dụng không có quyền tạo phiếu hay sửa giá, nên code Java lỗi cũng không phát quà miễn phí được.

## Kiểm thử

`RewardServiceTest` (không cần database), `RewardHttpTest` (API, tranh nhau), `tests/reward.sql` (hàm SQL), `tests/rewards.cjs` (giao diện, chạy bằng `node --test`), `frontend/reward-check.cjs` (trình duyệt, chạy trong `tools/identity.ps1 -WithBrowser`).

## Demo bằng hai tài khoản

1. ADMIN mở **Trang quản trị → Xem quà tặng**, thêm một món giá 30, số lượng 1.
2. Thành viên đã làm xong một việc 50 TimeCoin mở **Ưu đãi**: đổi được 48, bấm **Đổi 30 TimeCoin**. Mã phiếu hiện ở **Phiếu quà của tôi**, quà biến khỏi danh sách vì đã hết.
3. ADMIN nhập mã ở mục **Phiếu quà**, bấm **Đã trao quà**. Hoặc bấm **Hủy phiếu**, nhập lý do: thành viên nhận lại 30 TimeCoin và quà hiện lại.

Demo trên máy thì cấp quyền ADMIN bằng `ops/promote-admin.sql`, xem [hướng dẫn](database.md).
