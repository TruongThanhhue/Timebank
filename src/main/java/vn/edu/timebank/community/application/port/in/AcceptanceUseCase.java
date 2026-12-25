package vn.edu.timebank.community.application.port.in;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface AcceptanceUseCase {
    void submitFile(UUID key, UUID worker, UUID contract, byte[] data);
    byte[] file(UUID actor, UUID contract);
    String issueOtp(UUID employer, UUID contract);
    boolean useOtp(UUID key, UUID worker, UUID contract, String code);
    List<Map<String, Object>> suspects(UUID admin);
    List<Map<String, Object>> clones(UUID admin);
}
