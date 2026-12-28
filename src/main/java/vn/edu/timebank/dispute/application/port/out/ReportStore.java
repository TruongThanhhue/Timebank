package vn.edu.timebank.dispute.application.port.out;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface ReportStore {
    record Entry(UUID targetId, UUID bookingId, UUID contractId, UUID jobId, String category, String reason) {}
    record History(Map<String,Object> report, List<Map<String,Object>> events) {}
    UUID insert(UUID actor, Entry entry, byte[] image);
    List<Map<String,Object>> subjects(UUID actor, String type, String query, int offset);
    List<Map<String,Object>> list(UUID actor, boolean admin, String status, String kind, int offset);
    History detail(UUID actor, UUID id);
    record Fine(long coins, BigDecimal stars, boolean lock) {}
    void change(UUID actor, UUID id, String action, int revision, String note, Long award, Fine fine, byte[] image);
    byte[] image(UUID actor, UUID id, int revision);
}
