package vn.edu.timebank.community.application.port.in;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface RulingUseCase {
    Map<String, Object> summary(UUID member);
    List<Map<String, Object>> reports(UUID admin);
    void resolve(UUID key, UUID admin, UUID contract, long award, String reason);
}
