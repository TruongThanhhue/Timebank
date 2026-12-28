package vn.edu.timebank.community.application.port.in;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface CommunityUseCase {
    void report(UUID actor, UUID contract, String reason);
    List<Map<String, Object>> notifications(UUID member);
}
