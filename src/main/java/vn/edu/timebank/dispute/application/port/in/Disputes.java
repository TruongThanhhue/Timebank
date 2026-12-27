package vn.edu.timebank.dispute.application.port.in;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface Disputes {
    enum Category { NO_SHOW, HARASSMENT, FRAUD, PAYMENT_DISPUTE, MISREPRESENTATION, OTHER }
    enum Decision { CLAIM, REQUEST_INFO, REJECT, RESOLVE }
    record Submission(UUID targetId, UUID bookingId, UUID contractId, UUID jobId, Category category, String reason) {}
    record Step(Integer revision, String note, Long award) {}
    record Receipt(UUID id) {}
    record Detail(Map<String,Object> report, List<Map<String,Object>> events) {}
    record Evidence(Map<String,Object> contract, List<Map<String,Object>> messages) {}

    Receipt submit(UUID actor, Submission entry, byte[] image);
    List<Map<String,Object>> subjects(UUID actor, String type, String query, int page);
    List<Map<String,Object>> list(UUID actor, boolean admin, String status, String kind, int page);
    Detail detail(UUID actor, UUID id);
    void change(UUID actor, UUID id, String action, Step step, byte[] image);
    byte[] image(UUID actor, UUID id, int revision);
    Evidence evidence(UUID admin, UUID id, int page);
    byte[] file(UUID admin, UUID id);
}
