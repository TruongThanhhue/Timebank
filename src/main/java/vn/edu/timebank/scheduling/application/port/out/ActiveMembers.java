package vn.edu.timebank.scheduling.application.port.out;

import java.util.UUID;
import vn.edu.timebank.shared.domain.SkillCode;

public interface ActiveMembers {
    boolean isActive(UUID id);
    boolean offers(UUID id, SkillCode skill);
}
