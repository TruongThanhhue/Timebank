package vn.edu.timebank.reward.application.port.in;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Các việc của F05. me là người đang đăng nhập, admin là quản trị viên đang đăng nhập. */
public interface RewardUseCase {
    record NewReward(String name, String description, long cost, int stock, int perMember, Instant expiresAt) {}

    Map<String, Object> listAvailable(UUID me);                 // quà đang đổi được và số TimeCoin được dùng để đổi
    Map<String, Object> redeem(UUID key, UUID me, UUID reward); // trừ TimeCoin, trả về phiếu quà
    List<Map<String, Object>> myVouchers(UUID me);

    List<Map<String, Object>> listAll();                        // từ đây trở xuống chỉ ADMIN gọi được
    UUID add(NewReward reward);
    void addStock(UUID reward, int more);
    void show(UUID reward, boolean active);                     // false: ẩn, không ai đổi thêm được
    List<Map<String, Object>> vouchers(String code);            // mã rỗng: các phiếu đang chờ trao quà
    void use(UUID admin, UUID voucher);                         // đã trao quà
    void cancel(UUID key, UUID admin, UUID voucher, String reason); // hủy phiếu, hoàn TimeCoin, trả kho
}
