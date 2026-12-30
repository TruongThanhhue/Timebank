package vn.edu.timebank.identity;

import static org.junit.jupiter.api.Assertions.*;

import vn.edu.timebank.identity.application.service.AuthService;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.support.*;

class PasswordResetTest {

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

    @Test void knownEmailGetsMailUnknownEmailGetsNothing() {
        auth.register("a@example.com", "matkhau123");
        auth.requestReset("a@example.com");
        auth.requestReset("khong-co@example.com");
        auth.requestReset("email-hong");
        assertEquals(1, mail.sent.size());
        assertEquals("a@example.com", mail.sent.get(0).email());
    }

    @Test void resetChangesPasswordAndTokenIsSingleUse() {
        auth.register("a@example.com", "matkhau123");
        auth.requestReset("a@example.com");
        String token = mail.sent.get(0).token();

        auth.resetOtp("a@example.com", token, "matkhauMoi456");
        assertNotNull(auth.login("a@example.com", "matkhauMoi456", "10.0.0.1"));
        assertEquals("INVALID_CREDENTIALS", codeOf(() -> auth.login("a@example.com", "matkhau123", "10.0.0.1")));
        assertEquals("RESET_TOKEN_INVALID", codeOf(() -> auth.resetOtp("a@example.com", token, "matkhauKhac789")));
    }

    @Test void expiredTokenIsRejected() {
        auth.register("a@example.com", "matkhau123");
        auth.requestReset("a@example.com");
        String token = mail.sent.get(0).token();
        clock.advance(Duration.ofMinutes(31));
        assertEquals("RESET_TOKEN_INVALID", codeOf(() -> auth.resetOtp("a@example.com", token, "matkhauMoi456")));
    }

    @Test void unknownOrBlankTokenIsRejected() {
        assertEquals("RESET_TOKEN_INVALID", codeOf(() -> auth.resetOtp("a@example.com", "khong-ton-tai", "matkhauMoi456")));
        assertEquals("RESET_TOKEN_INVALID", codeOf(() -> auth.resetOtp("a@example.com", "  ", "matkhauMoi456")));
        assertEquals("RESET_TOKEN_INVALID", codeOf(() -> auth.resetOtp("a@example.com", null, "matkhauMoi456")));
    }

    @Test void weakNewPasswordDoesNotBurnToken() {
        auth.register("a@example.com", "matkhau123");
        auth.requestReset("a@example.com");
        String token = mail.sent.get(0).token();
        assertEquals("WEAK_PASSWORD", codeOf(() -> auth.resetOtp("a@example.com", token, "yeu")));
        auth.resetOtp("a@example.com", token, "matkhauMoi456"); // vẫn dùng được
    }

    @Test void secondRequestInsideCooldownSendsNothingAfterwardsOldTokenDies() {
        auth.register("a@example.com", "matkhau123");
        auth.requestReset("a@example.com");
        auth.requestReset("a@example.com"); // trong 60 giây: bỏ qua
        assertEquals(1, mail.sent.size());

        clock.advance(Duration.ofSeconds(61));
        auth.requestReset("a@example.com");
        assertEquals(2, mail.sent.size());
        String oldToken = mail.sent.get(0).token();
        String newToken = mail.sent.get(1).token();
        assertEquals("RESET_TOKEN_INVALID", codeOf(() -> auth.resetOtp("a@example.com", oldToken, "matkhauMoi456")));
        auth.resetOtp("a@example.com", newToken, "matkhauMoi456");
    }

    @Test void resetLetsTheOwnerInAgainAtOnce() {
        auth.register("a@example.com", "matkhau123");
        for (int i = 0; i < 5; i++) codeOf(() -> auth.login("a@example.com", "sai-mat-khau1", "10.0.0.1"));
        assertEquals("TOO_MANY_LOGINS", codeOf(() -> auth.login("a@example.com", "matkhau123", "10.0.0.1")));
        auth.requestReset("a@example.com");
        auth.resetOtp("a@example.com", mail.sent.get(0).token(), "matkhauMoi456");
        assertNotNull(auth.login("a@example.com", "matkhauMoi456", "10.0.0.1"));
    }

    @Test void mailFailureDoesNotLeakOrThrow() {
        auth.register("a@example.com", "matkhau123");
        mail.failing = true;
        auth.requestReset("a@example.com"); // không ném lỗi => phản hồi giống email không tồn tại
        assertTrue(mail.sent.isEmpty());
    }

    @Test void reset_atExactlyFiveMinutes_isRejectedButOneSecondEarlierWorks() {
        auth.register("a@example.com", "matkhau123");
        auth.requestReset("a@example.com");
        clock.advance(Duration.ofMinutes(5));
        assertEquals("RESET_TOKEN_INVALID", codeOf(() -> auth.resetOtp("a@example.com", mail.sent.get(0).token(), "matkhauMoi456")));
        auth.requestReset("a@example.com");
        clock.advance(Duration.ofMinutes(5).minusSeconds(1));
        auth.resetOtp("a@example.com", mail.sent.get(1).token(), "matkhauMoi456");
    }

    @Test void reset_afterMalformedInput_neverSucceedsAndRealTokenStillWorks() {
        auth.register("a@example.com", "matkhau123");
        auth.requestReset("a@example.com");
        var generator = new vn.edu.timebank.identity.adapter.out.security.SecureTokenAdapter();
        for (int i = 0; i < 1000; i++) {
            assertEquals("RESET_TOKEN_INVALID", codeOf(() -> auth.resetOtp("a@example.com", generator.newToken(), "matkhauMoi456")));
        }
        auth.resetOtp("a@example.com", mail.sent.get(0).token(), "matkhauMoi456");
    }

    @Test void newToken_has256RandomBitsAndNeverRepeats() {
        var generator = new vn.edu.timebank.identity.adapter.out.security.SecureTokenAdapter();
        var seen = new java.util.HashSet<String>();
        for (int i = 0; i < 1000; i++) {
            String token = generator.newToken();
            assertEquals(32, java.util.Base64.getUrlDecoder().decode(token).length);
            assertTrue(seen.add(token));
        }
        assertFalse(seen.contains(generator.hash(seen.iterator().next())));
    }
}
