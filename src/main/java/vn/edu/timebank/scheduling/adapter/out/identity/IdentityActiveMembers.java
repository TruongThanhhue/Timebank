package vn.edu.timebank.scheduling.adapter.out.identity;

import java.util.UUID;
import org.springframework.stereotype.Component;
import vn.edu.timebank.identity.application.port.in.MemberQuery;
import vn.edu.timebank.identity.application.port.in.ProfileUseCase;
import vn.edu.timebank.scheduling.application.port.out.ActiveMembers;
import vn.edu.timebank.shared.domain.SkillCode;

@Component
public class IdentityActiveMembers implements ActiveMembers {
    private final MemberQuery members;
    private final ProfileUseCase profiles;

    public IdentityActiveMembers(MemberQuery members, ProfileUseCase profiles) {
        this.members = members;
        this.profiles = profiles;
    }

    @Override public boolean isActive(UUID id) { return members.isActive(id); }

    @Override public boolean offers(UUID id, SkillCode skill) {
        return profiles.get(id).skills().stream().anyMatch(s -> skill.value().equals(s.skillCode()));
    }
}
