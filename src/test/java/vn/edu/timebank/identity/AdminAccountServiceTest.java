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
import vn.edu.timebank.support.MutableClock;

class AdminAccountServiceTest {

    private final InMemoryMembers members = new InMemoryMembers();
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-19T00:00:00Z"));
    private final AdminAccountService service = new AdminAccountService(members, clock);

    private Member add(String email, Role role) {
        return add(email, role, Instant.EPOCH);
    }

    private Member add(String email, Role role, Instant createdAt) {
        Member m = Member.register(UUID.randomUUID(), email, "hash", createdAt);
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

    @Test void newestAccountsComeFirstAndTiesKeepAStableOrder() {
        Member admin = add("admin@example.com", Role.ADMIN, Instant.parse("2026-01-01T00:00:00Z"));
        for (int i = 0; i < 22; i++) add("u" + i + "@example.com", Role.USER, Instant.parse("2026-02-01T00:00:00Z").plusSeconds(i / 2)); // từng cặp trùng thời gian
        Member newest = add("newest@example.com", Role.USER, Instant.parse("2026-03-01T00:00:00Z"));

        var first = service.list(admin.id(), 0, 20);
        var second = service.list(admin.id(), 1, 20);
        assertEquals(newest.id(), first.get(0).memberId());
        assertEquals(20, first.size());
        assertEquals(4, second.size());                       // 24 tài khoản
        assertTrue(first.stream().noneMatch(a -> second.stream().anyMatch(b -> b.memberId().equals(a.memberId()))));
        assertEquals(admin.id(), second.get(second.size() - 1).memberId()); // cũ nhất ở cuối
        assertEquals(first, service.list(admin.id(), 0, 20)); // đọc lại không đổi chỗ
    }

    private static Member restored(String email, boolean active, Instant lockedUntil) {
        return Member.restore(UUID.randomUUID(), email, "h", active, lockedUntil == null ? 0 : 5, lockedUntil,
                Instant.EPOCH, Role.USER);
    }

    @Test void accountStatusIsInactiveLockedOrActiveWithClockCutoff() {
        Member admin = add("admin@example.com", Role.ADMIN);
        Instant until = clock.instant().plusSeconds(15 * 60);
        members.insert(restored("locked@example.com", true, until));
        members.insert(restored("disabled@example.com", false, null));
        members.insert(restored("disabled-and-locked@example.com", false, until));

        java.util.function.Function<String, String> status = email -> service.list(admin.id(), 0, 100).stream()
                .filter(a -> a.email().equals(email)).findFirst().orElseThrow().accountStatus();
        assertEquals("TEMPORARILY_LOCKED", status.apply("locked@example.com"));
        assertEquals("INACTIVE", status.apply("disabled@example.com"));
        assertEquals("INACTIVE", status.apply("disabled-and-locked@example.com")); // vô hiệu hóa được ưu tiên
        assertEquals("ACTIVE", status.apply("admin@example.com"));

        clock.advance(java.time.Duration.ofMinutes(16));   // hết hạn khóa
        assertEquals("ACTIVE", status.apply("locked@example.com"));
        assertEquals("INACTIVE", status.apply("disabled@example.com"));
        // trường active được giữ để tương thích
        assertTrue(service.list(admin.id(), 0, 100).stream()
                .filter(a -> a.email().equals("locked@example.com")).findFirst().orElseThrow().active());
    }
}
