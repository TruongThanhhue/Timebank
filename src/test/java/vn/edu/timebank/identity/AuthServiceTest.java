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
    private static final String IP = "10.0.0.1", OTHER_IP = "10.0.0.2";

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
        Session s = auth.login("A@example.com", "matkhau123", IP);
        assertEquals(id, s.memberId());
        assertEquals("jwt-" + id, s.accessToken());
    }

    @Test void unknownEmailAndWrongPasswordGiveSameError() {
        auth.register("a@example.com", "matkhau123");
        assertEquals("INVALID_CREDENTIALS", codeOf(() -> auth.login("khong-co@example.com", "matkhau123", IP)));
        assertEquals("INVALID_CREDENTIALS", codeOf(() -> auth.login("a@example.com", "sai-mat-khau1", IP)));
        assertEquals("INVALID_CREDENTIALS", codeOf(() -> auth.login("email-hong", "matkhau123", IP)));
        assertEquals("INVALID_CREDENTIALS", codeOf(() -> auth.login("a@example.com", null, IP)));
    }

    private void wrong(String email, String ip, int times) {
        for (int i = 0; i < times; i++)
            assertEquals("INVALID_CREDENTIALS", codeOf(() -> auth.login(email, "sai-mat-khau1", ip)));
    }

    /** Khóa người thử, không khóa tài khoản: chủ tài khoản ở máy khác vẫn vào được. */
    @Test void fiveWrongPasswordsStopThatIpButNotTheOwner() {
        auth.register("a@example.com", "matkhau123");
        wrong("a@example.com", IP, AuthService.MAX_WRONG_PER_EMAIL);
        assertEquals("TOO_MANY_LOGINS", codeOf(() -> auth.login("a@example.com", "matkhau123", IP)));
        assertNotNull(auth.login("a@example.com", "matkhau123", OTHER_IP));
        assertEquals("TOO_MANY_LOGINS", codeOf(() -> auth.login("a@example.com", "matkhau123", IP)));
    }

    /** Nếu chỉ email có thật mới bị chặn thì người lạ dò được email nào đã đăng ký. */
    @Test void unknownEmailIsStoppedExactlyLikeARealOne() {
        wrong("khong-co@example.com", IP, AuthService.MAX_WRONG_PER_EMAIL);
        assertEquals("TOO_MANY_LOGINS", codeOf(() -> auth.login("khong-co@example.com", "sai-mat-khau1", IP)));
    }

    /** Mật khẩu của băm giả nằm công khai trong mã nguồn, nhập đúng nó cũng chỉ là một lần sai. */
    @Test void thePasswordOfTheDummyHashIsStillWrong() {
        for (int i = 0; i < AuthService.MAX_WRONG_PER_EMAIL; i++)
            assertEquals("INVALID_CREDENTIALS", codeOf(() -> auth.login("khong-co@example.com", "timebank-dummy-password-1", IP)));
        assertEquals("TOO_MANY_LOGINS", codeOf(() -> auth.login("khong-co@example.com", "timebank-dummy-password-1", IP)));
    }

    @Test void theBlockEndsAfterFifteenMinutesAndASuccessResetsTheCounter() {
        auth.register("a@example.com", "matkhau123");
        wrong("a@example.com", IP, AuthService.MAX_WRONG_PER_EMAIL);
        clock.advance(AuthService.WRONG_WINDOW.minusSeconds(1));
        assertEquals("TOO_MANY_LOGINS", codeOf(() -> auth.login("a@example.com", "matkhau123", IP)));
        clock.advance(Duration.ofSeconds(1));
        for (int round = 0; round < 3; round++) { // đăng nhập đúng thì đếm lại từ đầu
            wrong("a@example.com", IP, AuthService.MAX_WRONG_PER_EMAIL - 1);
            assertNotNull(auth.login("a@example.com", "matkhau123", IP));
        }
    }

    /** Thử một mật khẩu trên rất nhiều email cũng bị chặn. */
    @Test void oneIpGetsAHundredWrongPasswordsOverAllEmails() {
        auth.register("a@example.com", "matkhau123");
        for (int i = 0; i < AuthService.MAX_WRONG_PER_IP; i++) wrong("u" + i + "@example.com", IP, 1);
        assertEquals("TOO_MANY_LOGINS", codeOf(() -> auth.login("a@example.com", "matkhau123", IP)));
        assertNotNull(auth.login("a@example.com", "matkhau123", OTHER_IP));
    }

    @Test void goodLoginsNeverUseUpTheIp() {
        auth.register("a@example.com", "matkhau123");
        for (int i = 0; i < 2 * AuthService.MAX_WRONG_PER_IP; i++) assertNotNull(auth.login("a@example.com", "matkhau123", IP));
    }

    @Test void tc01NewAccountIsUser() {
        UUID id = auth.register("a@example.com", "matkhau123");
        assertEquals(vn.edu.timebank.identity.domain.Role.USER, members.findById(id).orElseThrow().role());
    }
}
