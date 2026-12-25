package vn.edu.timebank.community.application.port.in;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface CommunityUseCase {
    List<Map<String, Object>> matches(UUID member);
    List<Map<String, Object>> messages(UUID actor, UUID job, UUID worker);
    void send(UUID actor, UUID job, UUID worker, String body);
    List<Map<String, Object>> offer(UUID actor, UUID job, UUID worker);
    void propose(UUID actor, UUID job, UUID worker, long price);
    void accept(UUID actor, UUID job, UUID worker, long price);
    void fix(UUID employer, UUID job);
    void rate(UUID actor, UUID contract, int stars);
    void report(UUID actor, UUID contract, String reason);
    Map<String, Object> reputation(UUID member);
    List<Map<String, Object>> notifications(UUID member);
}
