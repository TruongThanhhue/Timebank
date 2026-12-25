package vn.edu.timebank.community.application.port.in;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface RewardUseCase {
    void topUp(UUID key, UUID admin, UUID member, long amount);
    void reverse(UUID key, UUID admin, UUID original, String reason);
    Map<String, Object> summary(UUID member);
    List<Map<String, Object>> rewards();
    void redeem(UUID key, UUID member, UUID reward);
    List<Map<String, Object>> reports(UUID admin);
    void resolve(UUID key, UUID admin, UUID contract, long award, String reason);
}
