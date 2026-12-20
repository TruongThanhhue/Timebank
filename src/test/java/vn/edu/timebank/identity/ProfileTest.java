package vn.edu.timebank.identity;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.timebank.identity.domain.MemberSkill;
import vn.edu.timebank.identity.domain.Profile;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.shared.domain.SkillCode;
import vn.edu.timebank.shared.domain.WorkMode;

import static org.junit.jupiter.api.Assertions.*;

class ProfileTest {
    private final UUID id = UUID.randomUUID();
    private final Instant now = Instant.parse("2026-12-18T09:00:00Z");
    private final Profile profile = new Profile(id, "Thành viên", "", WorkMode.EITHER, null, false, now);

    @Test void editingBioPreservesPrivatePreferences() {
        var p = profile.preferences(new SkillCode("java"), true, now)
                .update("  Nguyễn Tùng  ", "  Giúp học Java  ", "ONLINE", now);
        assertEquals("Nguyễn Tùng", p.displayName());
        assertEquals("Giúp học Java", p.bio());
        assertEquals(WorkMode.ONLINE, p.preferredMode());
        assertTrue(p.showEmployer());
        assertEquals("java", p.preferredSkill().value());
        var cleared = p.preferences(null, false, now);
        assertNull(cleared.preferredSkill());
        assertEquals(p.displayName(), cleared.displayName());
        assertFalse(cleared.showEmployer());
    }

    @Test void displayNameAndBioLimitsUseUnicodeCharacters() {
        assertDoesNotThrow(() -> profile.update("Đ".repeat(80), "🙂".repeat(500), "OFFLINE", now));
        for (var name : new String[]{null, "", " a ", "A\nB", "Đ".repeat(81)}) {
            var e = assertThrows(DomainException.class, () -> profile.update(name, "", "ONLINE", now));
            assertEquals("INVALID_DISPLAY_NAME", e.code());
        }
        for (var bio : new String[]{"x".repeat(501), "a\0b"}) {
            var e = assertThrows(DomainException.class, () -> profile.update("An", bio, "EITHER", now));
            assertEquals("INVALID_BIO", e.code());
        }
    }

    @Test void modeMustBeKnown() {
        for (String mode : new String[]{null, "", "HYBRID"}) {
            var e = assertThrows(DomainException.class, () -> profile.update("An", "", mode, now));
            assertEquals("INVALID_MODE", e.code());
        }
    }

    @Test void selfDeclaredLevelsRangeFromOneToFive() {
        var java = new SkillCode("java");
        assertDoesNotThrow(() -> new MemberSkill(id, java, 1));
        assertDoesNotThrow(() -> new MemberSkill(id, java, 5));
        assertThrows(DomainException.class, () -> new MemberSkill(id, java, 0));
        assertThrows(DomainException.class, () -> new MemberSkill(id, java, 6));
    }
}
