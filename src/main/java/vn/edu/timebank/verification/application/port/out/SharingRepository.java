package vn.edu.timebank.verification.application.port.out;

import java.util.List;
import java.util.UUID;
import vn.edu.timebank.verification.domain.ProfileConsent;

public interface SharingRepository {
    record Candidate(UUID share, ProfileConsent consent, String skillName, int pages) {}

    void lockOwner(UUID owner, boolean writing);
    void lockProofs();
    ProfileConsent latest(UUID document);
    void append(ProfileConsent consent);
    List<Candidate> find(UUID owner, UUID share, int offset, int limit);
}
