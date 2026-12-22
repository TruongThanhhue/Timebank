package vn.edu.timebank.verification.application.port.in;

import java.time.Instant;
import java.util.UUID;

public interface ProofUseCase {
    enum Action { ISSUE, SUSPEND, RESUME, REVOKE }
    record Command(int revision, long expectedSequence, Action action, String reason) {}
    record Status(String state, boolean canManage, long sequence, UUID credentialId, String keyId,
                  Instant expiresAt, Instant changedAt, String reason, String eventHash) {}
    Status check(UUID actor, UUID document);
    Status change(UUID actor, UUID document, Command command);
}
