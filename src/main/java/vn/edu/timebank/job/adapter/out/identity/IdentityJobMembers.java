package vn.edu.timebank.job.adapter.out.identity;

import java.util.UUID;
import org.springframework.stereotype.Component;
import vn.edu.timebank.identity.application.port.in.MemberQuery;
import vn.edu.timebank.identity.application.port.in.ProfileUseCase;
import vn.edu.timebank.job.application.port.out.JobMembers;

@Component
public class IdentityJobMembers implements JobMembers {
    private final MemberQuery members;
    private final ProfileUseCase profiles;
    public IdentityJobMembers(MemberQuery members, ProfileUseCase profiles) {
        this.members=members;
        this.profiles=profiles;
    }
    @Override public boolean active(UUID member) { return members.isActive(member); }
    @Override public boolean knownSkill(String code) {
        return profiles.catalog().stream().anyMatch(item -> item.code().equals(code));
    }
}
