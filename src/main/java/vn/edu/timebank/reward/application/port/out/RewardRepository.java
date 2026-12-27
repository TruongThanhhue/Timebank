package vn.edu.timebank.reward.application.port.out;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import vn.edu.timebank.reward.domain.Reward;

/** Những gì RewardService cần từ database. */
public interface RewardRepository {
    long coins(UUID member);                                    // TimeCoin được dùng để đổi quà
    List<Map<String, Object>> available(UUID member);
    void redeem(UUID key, UUID member, UUID reward);
    Map<String, Object> voucher(UUID id);
    List<Map<String, Object>> vouchersOf(UUID member);

    List<Map<String, Object>> all();
    UUID add(Reward reward);
    boolean addStock(UUID reward, int more);                    // false: không có quà này, hoặc kho vượt trần
    boolean show(UUID reward, boolean active);
    List<Map<String, Object>> vouchers(String code);
    boolean use(UUID admin, UUID voucher);                      // false: phiếu không còn chờ trao quà
    void cancel(UUID key, UUID admin, UUID voucher, String reason);
}
