package vn.edu.timebank.identity.application.port.in;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AdminTeamUseCase {
    record Admin(UUID memberId, String displayName, String email, String bio, boolean online,
                 Instant seenAt, Instant createdAt, boolean emailVerified) {}
    record Message(long id, UUID senderId, String text, Instant sentAt) {}

    List<Admin> list(UUID actor);
    Admin detail(UUID actor, UUID id);
    void edit(UUID actor, UUID id, String displayName, String bio);
    void remove(UUID actor, UUID id);
    List<Message> messages(UUID actor, UUID peer, long before);
    void send(UUID actor, UUID peer, String text);
}
