package vn.edu.timebank.identity.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import vn.edu.timebank.identity.domain.MemberSkill;
import vn.edu.timebank.identity.domain.Profile;
import vn.edu.timebank.shared.domain.SkillCode;

public interface ProfileRepository {
    record Skill(SkillCode code, String name, String category) {}
    record SkillLevel(Skill skill, Integer declared, Integer verified) {}

    Optional<Profile> find(UUID memberId);
    Optional<Profile> lock(UUID memberId);
    void update(Profile profile);
    void touch(UUID memberId, Instant now);
    boolean exists(SkillCode code);
    List<Skill> catalog();
    List<SkillLevel> skills(UUID memberId);
    void upsert(MemberSkill skill);
    boolean remove(UUID memberId, SkillCode code);
}
