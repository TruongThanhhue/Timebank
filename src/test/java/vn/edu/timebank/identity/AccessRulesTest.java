package vn.edu.timebank.identity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.timebank.identity.domain.AccessRules;
import vn.edu.timebank.identity.domain.Role;

class AccessRulesTest {
    private final UUID a = UUID.randomUUID();      // chủ chứng chỉ
    private final UUID b = UUID.randomUUID();      // thành viên khác
    private final UUID admin = UUID.randomUUID();

    @Test void ownerAndAdminMayViewOriginalOthersMayNot() {
        assertTrue(AccessRules.canViewOriginal(a, Role.USER, a));
        assertTrue(AccessRules.canViewOriginal(admin, Role.ADMIN, a));
        assertFalse(AccessRules.canViewOriginal(b, Role.USER, a));
        assertFalse(AccessRules.canViewOriginal(null, Role.USER, a));
    }

    @Test void onlyAdminOtherThanOwnerMayApprove() {
        assertTrue(AccessRules.canApprove(admin, Role.ADMIN, a));
        assertFalse(AccessRules.canApprove(a, Role.USER, a));
        assertFalse(AccessRules.canApprove(b, Role.USER, a));
        assertFalse(AccessRules.canApprove(admin, Role.ADMIN, admin)); // admin tự duyệt của mình
    }

    @Test void nobodyEditsSomeoneElsesProfileNotEvenAdmin() {
        assertTrue(AccessRules.canEditProfile(a, a));
        assertFalse(AccessRules.canEditProfile(b, a));
        assertFalse(AccessRules.canEditProfile(admin, a));
    }
}
