package vn.edu.timebank.community.application.port.in;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface CommunityUseCase {
    List<Map<String, Object>> matches(UUID member);
    void rate(UUID actor, UUID contract, int stars);
    void report(UUID actor, UUID contract, String reason);
    Map<String, Object> reputation(UUID member);
    List<Map<String, Object>> notifications(UUID member);
}
