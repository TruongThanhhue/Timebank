package vn.edu.timebank.identity;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.timebank.identity.application.service.AccessService;
import vn.edu.timebank.identity.domain.Member;
import vn.edu.timebank.identity.domain.Role;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.support.InMemoryMembers;

/** Chứng chỉ là dữ liệu giả lập: chỉ cần ownerId do "máy chủ" cung cấp (TC07-TC10, TC13 ở mức nghiệp vụ). */
class AccessServiceTest {

    private final InMemoryMembers members = new InMemoryMembers();
    private final AccessService access = new AccessService(members);

    private Member add(String email, Role role) {
        Member m = Member.register(UUID.randomUUID(), email, "hash", Instant.EPOCH);
        members.insert(m);
        if (role != Role.USER) members.setRoleLikeAdminScript(m.id(), role);
        return m;
    }

    @Test void currentUserReportsRoleFromStorage() {
        Member u = add("u@example.com", Role.USER);
        Member admin = add("admin@example.com", Role.ADMIN);
        assertEquals("USER", access.currentUser(u.id()).role());
        assertFalse(access.currentUser(u.id()).isAdmin());
        assertTrue(access.currentUser(admin.id()).isAdmin());
    }

    @Test void currentUserFailsForUnknownAccount() {
        try { access.currentUser(UUID.randomUUID()); fail("phải ném lỗi"); }
        catch (DomainException e) { assertEquals("SESSION_INVALID", e.code()); }
    }

    @Test void inactiveAccountHasNoPrivileges() {
        Member u = Member.restore(UUID.randomUUID(), "x@example.com", "h", false, 0, null,
                Instant.EPOCH, Role.ADMIN);
        members.insert(u);
        assertFalse(access.canViewOriginal(u.id(), UUID.randomUUID()));
    }

    @Test void tc08UserCannotViewOthersOriginalButCanViewOwn() {
        Member a = add("a@example.com", Role.USER);
        Member b = add("b@example.com", Role.USER);
        assertTrue(access.canViewOriginal(a.id(), a.id()));
        assertFalse(access.canViewOriginal(b.id(), a.id()));
    }

    @Test void tc09AdminMayViewOthersOriginal() {
        Member a = add("a@example.com", Role.USER);
        Member admin = add("admin@example.com", Role.ADMIN);
        assertTrue(access.canViewOriginal(admin.id(), a.id()));
    }

    @Test void tc10AdminCannotSelfApproveButAnotherAdminCan() {
        Member admin1 = add("admin1@example.com", Role.ADMIN);
        Member admin2 = add("admin2@example.com", Role.ADMIN);
        assertFalse(access.canApprove(admin1.id(), admin1.id()));
        assertTrue(access.canApprove(admin2.id(), admin1.id()));
        assertFalse(access.canApprove(add("u@example.com", Role.USER).id(), admin1.id()));
    }

    @Test void demotedAdminLosesRightsAtOnce() {
        Member a = add("a@example.com", Role.USER);
        Member admin = add("admin@example.com", Role.ADMIN);
        assertTrue(access.canViewOriginal(admin.id(), a.id()));
        members.setRoleLikeAdminScript(admin.id(), Role.USER);
        assertFalse(access.canViewOriginal(admin.id(), a.id()));
        assertFalse(access.canApprove(admin.id(), a.id()));
    }

    @Test void profileEditingIsOwnerOnly() {
        Member a = add("a@example.com", Role.USER);
        Member admin = add("admin@example.com", Role.ADMIN);
        assertTrue(access.canEditProfile(a.id(), a.id()));
        assertFalse(access.canEditProfile(admin.id(), a.id()));
    }

    @Test void unknownActorGetsNoPrivileges() {
        Member a = add("a@example.com", Role.USER);
        assertFalse(access.canViewOriginal(UUID.randomUUID(), a.id()));
        assertFalse(access.canApprove(null, a.id()));
    }
}
