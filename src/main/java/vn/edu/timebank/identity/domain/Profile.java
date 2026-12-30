package vn.edu.timebank.identity.domain;

import java.time.Instant;
import java.util.UUID;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.shared.domain.SkillCode;
import vn.edu.timebank.shared.domain.VisibleText;
import vn.edu.timebank.shared.domain.WorkMode;

/** F09. Một hồ sơ dùng chung cho cả người thuê và người nhận việc. */
public record Profile(UUID memberId, String displayName, String bio, WorkMode preferredMode,
                      SkillCode preferredSkill, boolean showEmployer, Instant updatedAt) {

    public static String validateDisplayName(String name) {
        String cleanName = name == null ? "" : name.strip();
        int length = cleanName.codePointCount(0, cleanName.length());
        if (length < 2 || length > 80 || cleanName.codePoints().anyMatch(Character::isISOControl)
                || !VisibleText.ok(cleanName)) {
            throw DomainException.invalid("INVALID_DISPLAY_NAME",
                    "Tên hiển thị phải từ 2 đến 80 ký tự và không chứa ký tự điều khiển");
        }
        return cleanName;
    }

    public Profile update(String name, String intro, String mode, Instant now) {
        String cleanName = validateDisplayName(name);
        String text = intro == null ? "" : intro.strip();
        if (text.codePointCount(0, text.length()) > 500 || text.indexOf(0) >= 0) {
            throw DomainException.invalid("INVALID_BIO", "Giới thiệu tối đa 500 ký tự hợp lệ");
        }
        WorkMode selected;
        try {
            selected = WorkMode.valueOf(mode == null ? "" : mode);
        } catch (IllegalArgumentException e) {
            throw DomainException.invalid("INVALID_MODE", "Chọn ONLINE, OFFLINE hoặc EITHER");
        }
        return new Profile(memberId, cleanName, text, selected, preferredSkill, showEmployer, now);
    }

    public Profile preferences(SkillCode skill, boolean visible, Instant now) {
        return new Profile(memberId, displayName, bio, preferredMode, skill, visible, now);
    }
}
