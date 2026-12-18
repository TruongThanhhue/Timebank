package vn.edu.timebank.identity.domain;

import java.util.UUID;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.shared.domain.SkillCode;

/** Mức tự đánh giá F09 độc lập với chứng thực F11. */
public record MemberSkill(UUID memberId, SkillCode code, int level) {
    public MemberSkill {
        if (level < 1 || level > 5) {
            throw DomainException.invalid("INVALID_SKILL_LEVEL", "Mức kỹ năng phải từ 1 đến 5");
        }
    }
}
