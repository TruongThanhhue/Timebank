package vn.edu.timebank.identity.application.port.in;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ProfileUseCase {
    record CatalogItem(String code, String name, String category) {}
    record SkillView(String skillCode, String name, String category,
                     Integer selfDeclaredLevel, Integer verifiedLevel) {}
    record PublicProfile(UUID memberId, String displayName, String bio, String preferredMode,
                         List<SkillView> skills) {}
    record MyProfile(UUID memberId, String displayName, String bio, String preferredMode,
                     String preferredSkill, boolean showEmployer, String accountStatus,
                     Instant updatedAt, List<SkillView> skills, String role) {}

    MyProfile me(UUID actorId);
    PublicProfile get(UUID memberId);
    MyProfile update(UUID actorId, String displayName, String bio, String preferredMode);
    MyProfile preferences(UUID actorId, String preferredSkill, boolean showEmployer);
    MyProfile declareSkill(UUID actorId, String skillCode, int level);
    MyProfile removeSkill(UUID actorId, String skillCode);
    List<CatalogItem> catalog();
}
