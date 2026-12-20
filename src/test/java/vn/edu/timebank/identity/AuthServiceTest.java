package vn.edu.timebank.identity;

import static org.junit.jupiter.api.Assertions.*;

import vn.edu.timebank.identity.application.port.in.AuthUseCase.Session;
import vn.edu.timebank.identity.application.service.AuthService;
import vn.edu.timebank.identity.domain.Member;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.support.*;

class AuthServiceTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-19T00:00:00Z"));
    private final InMemoryMembers members = new InMemoryMembers();
    private final AuthFakes.Profiles profiles = new AuthFakes.Profiles();
    private final AuthFakes.Mail mail = new AuthFakes.Mail();
    private final AuthService auth = new AuthService(members, members, profiles,
            new AuthFakes.Hasher(), new AuthFakes.Tokens(), mail, new AuthFakes.Sessions(), clock);

    private static String codeOf(Runnable r) {
        try { r.run(); } catch (DomainException e) { return e.code(); }
        return "NO_ERROR";
    }

    @Test void registerCreatesMemberAndDefaultProfile() {
        UUID id = auth.register("  Tung@Example.COM ", "matkhau123");
        Member m = members.findById(id).orElseThrow();
        assertEquals("tung@example.com", m.email());
        assertEquals("hash:matkhau123", m.passwordHash());
        assertEquals(1, profiles.created.size());
        assertEquals(id, profiles.created.get(0).memberId());
        assertEquals(AuthService.DEFAULT_DISPLAY_NAME, profiles.created.get(0).displayName());
    }

    @Test void registerPropagatesProfileFailureSoTransactionCanRollBack() {
        profiles.failing = true;
        try { auth.register("a@example.com", "matkhau123"); fail("phải ném lỗi"); }
        catch (IllegalStateException expected) { /* lỗi phải nổi lên để giao dịch bao ngoài rollback cả tb.member và tb.account */ }
        assertEquals(0, profiles.created.size());
    }

    @Test void registerRejectsDuplicateEmailIgnoringCase() {
        auth.register("a@example.com", "matkhau123");
        assertEquals("EMAIL_TAKEN", codeOf(() -> auth.register("A@EXAMPLE.com", "matkhau123")));
    }

    @Test void registerRejectsBadEmailAndWeakPassword() {
        assertEquals("INVALID_EMAIL", codeOf(() -> auth.register("khong-phai-email", "matkhau123")));
        assertEquals("INVALID_EMAIL", codeOf(() -> auth.register(null, "matkhau123")));
        assertEquals("WEAK_PASSWORD", codeOf(() -> auth.register("a@example.com", "ngan1")));
        assertEquals("WEAK_PASSWORD", codeOf(() -> auth.register("a@example.com", "chiCoChuCai")));
        assertEquals("WEAK_PASSWORD", codeOf(() -> auth.register("a@example.com", "123456789")));
        assertEquals("WEAK_PASSWORD", codeOf(() -> auth.register("a@example.com", "a1" + "x".repeat(80))));
    }

    @Test void loginReturnsSession() {
        UUID id = auth.register("a@example.com", "matkhau123");
        Session s = auth.login("A@example.com", "matkhau123");
        assertEquals(id, s.memberId());
        assertEquals("jwt-" + id, s.accessToken());
    }

    @Test void unknownEmailAndWrongPasswordGiveSameError() {
        auth.register("a@example.com", "matkhau123");
        assertEquals("INVALID_CREDENTIALS", codeOf(() -> auth.login("khong-co@example.com", "matkhau123")));
        assertEquals("INVALID_CREDENTIALS", codeOf(() -> auth.login("a@example.com", "sai-mat-khau1")));
        assertEquals("INVALID_CREDENTIALS", codeOf(() -> auth.login("email-hong", "matkhau123")));
        assertEquals("INVALID_CREDENTIALS", codeOf(() -> auth.login("a@example.com", null)));
    }

    @Test void accountLocksAfterFiveFailuresEvenForCorrectPassword() {
        auth.register("a@example.com", "matkhau123");
        for (int i = 0; i < Member.MAX_FAILED_ATTEMPTS; i++) {
            assertEquals("INVALID_CREDENTIALS", codeOf(() -> auth.login("a@example.com", "sai-mat-khau1")));
        }
        assertEquals("ACCOUNT_LOCKED", codeOf(() -> auth.login("a@example.com", "matkhau123")));
    }

    @Test void lockExpiresAndSuccessResetsCounter() {
        auth.register("a@example.com", "matkhau123");
        for (int i = 0; i < Member.MAX_FAILED_ATTEMPTS; i++) {
            codeOf(() -> auth.login("a@example.com", "sai-mat-khau1"));
        }
        clock.advance(Member.LOCK_DURATION.plusSeconds(1));
        assertNotNull(auth.login("a@example.com", "matkhau123"));
        // bộ đếm đã về 0: sai thêm 4 lần vẫn chưa khóa
        for (int i = 0; i < Member.MAX_FAILED_ATTEMPTS - 1; i++) {
            codeOf(() -> auth.login("a@example.com", "sai-mat-khau1"));
        }
        assertNotNull(auth.login("a@example.com", "matkhau123"));
    }

    @Test void failedAttemptsArePersisted() {
        UUID id = auth.register("a@example.com", "matkhau123");
        codeOf(() -> auth.login("a@example.com", "sai-mat-khau1"));
        assertEquals(1, members.findById(id).orElseThrow().failedAttempts());
    }

    @Test void tc01NewAccountIsUser() {
        UUID id = auth.register("a@example.com", "matkhau123");
        assertEquals(vn.edu.timebank.identity.domain.Role.USER, members.findById(id).orElseThrow().role());
    }
}
