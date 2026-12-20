package vn.edu.timebank.identity;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.timebank.identity.application.service.AdminAccountService;
import vn.edu.timebank.identity.domain.Member;
import vn.edu.timebank.identity.domain.Role;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.support.InMemoryMembers;

class AdminAccountServiceTest {

    private final InMemoryMembers members = new InMemoryMembers();
    private final AdminAccountService service = new AdminAccountService(members);

    private Member add(String email, Role role) {
        Member m = Member.register(UUID.randomUUID(), email, "hash", Instant.EPOCH);
        members.insert(m);
        if (role != Role.USER) members.setRoleLikeAdminScript(m.id(), role);
        return m;
    }

    private static String codeOf(Runnable r) {
        try { r.run(); } catch (DomainException e) { return e.code(); }
        return "NO_ERROR";
    }

    @Test void userCannotList() {
        Member u = add("u@example.com", Role.USER);
        assertEquals("ADMIN_REQUIRED", codeOf(() -> service.list(u.id(), 0, 10)));
        assertEquals("ADMIN_REQUIRED", codeOf(() -> service.list(null, 0, 10)));
    }

    @Test void adminListsAccountsWithPagingAndNoPasswordData() {
        Member admin = add("admin@example.com", Role.ADMIN);
        add("u1@example.com", Role.USER);
        add("u2@example.com", Role.USER);
        assertEquals(3, service.list(admin.id(), 0, 10).size());
        assertEquals(2, service.list(admin.id(), 0, 2).size());
        assertEquals("ADMIN", service.list(admin.id(), 0, 10).stream()
                .filter(a -> a.memberId().equals(admin.id())).findFirst().orElseThrow().role());
        assertEquals("INVALID_PAGING", codeOf(() -> service.list(admin.id(), 0, 1000)));
        assertEquals("INVALID_PAGING", codeOf(() -> service.list(admin.id(), -1, 10)));
    }

    @Test void demotedAdminCanNoLongerList() {
        Member admin = add("admin@example.com", Role.ADMIN);
        members.setRoleLikeAdminScript(admin.id(), Role.USER);
        assertEquals("ADMIN_REQUIRED", codeOf(() -> service.list(admin.id(), 0, 10)));
    }
}
