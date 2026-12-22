package vn.edu.timebank.verification.application.port.in;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface CredentialSharing {
    record Publish(int revision, UUID credentialId, long expectedSequence, long expectedChange) {}
    record Setting(long change, boolean enabled, long proofSequence) {}
    record Card(UUID shareId, String skillCode, String skillName, int level, String issuer,
                LocalDate validUntil, int pages) {}
    record Page(List<Card> items, boolean hasNext) {}

    Setting setting(UUID actor, UUID document);
    Setting publish(UUID actor, UUID document, Publish command);
    Setting withdraw(UUID actor, UUID document);
    Page list(UUID owner, int page);
    byte[] image(UUID viewer, UUID owner, UUID share, int page);
}
