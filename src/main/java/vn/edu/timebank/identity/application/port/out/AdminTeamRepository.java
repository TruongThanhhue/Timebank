package vn.edu.timebank.identity.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AdminTeamRepository {
    record Entry(UUID id, String name, String email, String bio, boolean online,
                 Instant seenAt, Instant createdAt, boolean verified) {}
    record Line(long id, UUID sender, String body, Instant sentAt) {}

    List<Entry> admins(UUID filterId);
    boolean remove(UUID actor, UUID id);
    List<Line> history(UUID actor, UUID peer, long before, int limit);
    void send(UUID actor, UUID peer, String text);
}
