package vn.edu.timebank.notification.application.port.in;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface RiskQuery {
    // Giữ tên trường của hai API từ V22 và V24.
    record Pair(UUID member_a, UUID member_b, long contracts, long aHired, long bHired, String volume, Instant latest) {}
    record Group(String mailbox, String members) {}
    List<Pair> suspects(UUID admin);
    List<Group> clones(UUID admin);
    /** Mảng JSON do PostgreSQL dựng sẵn: người, hợp đồng làm bằng chứng, trạng thái và lý do. */
    String alerts(UUID admin);
    long scan();
    /** state là ACKNOWLEDGED (đã xem) hoặc DISMISSED (bỏ qua, phải có lý do). */
    void review(UUID admin, UUID alert, String state, String reason);
}
