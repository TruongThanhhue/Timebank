package vn.edu.timebank.identity;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import vn.edu.timebank.identity.application.service.AccountService;
import vn.edu.timebank.identity.domain.Member;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.support.AuthFakes;
import vn.edu.timebank.support.InMemoryMembers;
import vn.edu.timebank.support.MutableClock;

/** Trang Cài đặt: đổi email và đổi mật khẩu. */
class AccountSettingsTest {
    private static final String OLD = "MatKhauCu123", NEW = "MatKhauMoi456";
    private final InMemoryMembers members = new InMemoryMembers();
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-01T00:00:00Z"));
    private String sentTo, token;
    private final AccountService account = new AccountService(members, members, new AuthFakes.Tokens(),
            (email, raw) -> { sentTo = email; token = raw; }, new AuthFakes.Hasher(), clock);
    private final UUID me = UUID.randomUUID();

    @BeforeEach void register() { members.insert(Member.register(me, "cu@example.com", "hash:" + OLD, clock.instant())); }

    private static void fails(String code, Executable action) {
        assertEquals(code, assertThrows(DomainException.class, action).code());
    }
    private String email() { return members.findById(me).orElseThrow().email(); }

    @Test void emailChangesOnlyAfterTheNewMailboxConfirms() {
        account.sendVerification(me);
        String oldLink = token;
        account.changeEmail(me, OLD, " Moi@Example.com ");
        assertEquals("moi@example.com", sentTo);
        assertEquals("cu@example.com", email());
        assertEquals("moi@example.com", account.status(me).newEmail());
        String link = token;
        account.confirmChange(me, link);
        assertEquals("moi@example.com", email());
        assertTrue(account.status(me).emailVerified());
        assertNull(account.status(me).newEmail());
        fails("VERIFY_TOKEN_INVALID", () -> account.confirmChange(me, link));    // dùng một lần
        fails("VERIFY_TOKEN_INVALID", () -> account.verifyOtp("cu@example.com", oldLink)); // thư ở hộp thư cũ hết hiệu lực
    }

    @Test void emailChangeRefusesWrongPasswordAndTakenAddress() {
        members.insert(Member.register(UUID.randomUUID(), "ban@example.com", "h", clock.instant()));
        fails("WRONG_PASSWORD", () -> account.changeEmail(me, NEW, "moi@example.com"));
        fails("EMAIL_TAKEN", () -> account.changeEmail(me, OLD, "ban@example.com"));
        fails("SAME_EMAIL", () -> account.changeEmail(me, OLD, "CU@example.com"));
        fails("INVALID_EMAIL", () -> account.changeEmail(me, OLD, "khong-phai-email"));
        assertNull(sentTo);
        account.changeEmail(me, OLD, "moi@example.com");
        fails("MAIL_COOLDOWN", () -> account.changeEmail(me, OLD, "khac@example.com"));
        // Có người đăng ký email đó trước khi liên kết được mở.
        members.insert(Member.register(UUID.randomUUID(), "moi@example.com", "h", clock.instant()));
        fails("EMAIL_TAKEN", () -> account.confirmChange(me, token));
        assertEquals("cu@example.com", email());
    }

    /** Thư thứ hai thay thư thứ nhất, nên liên kết đầu không được chuyển sang email thứ hai. */
    @Test void onlyTheLatestNewEmailCounts() {
        account.changeEmail(me, OLD, "mot@example.com");
        String first = token;
        clock.advance(java.time.Duration.ofSeconds(61));
        account.changeEmail(me, OLD, "hai@example.com");
        fails("VERIFY_TOKEN_INVALID", () -> account.confirmChange(me, first));
        account.confirmChange(me, token);
        assertEquals("hai@example.com", email());
    }

    @Test void passwordChangeNeedsTheCurrentPassword() {
        fails("WRONG_PASSWORD", () -> account.changePassword(me, NEW, OLD));
        fails("SAME_PASSWORD", () -> account.changePassword(me, OLD, OLD));
        assertThrows(DomainException.class, () -> account.changePassword(me, OLD, "ngan"));
        account.changePassword(me, OLD, NEW);
        assertEquals("hash:" + NEW, members.findById(me).orElseThrow().passwordHash());
        for (int i = 0; i < 5; i++) fails("WRONG_PASSWORD", () -> account.changePassword(me, OLD, NEW));
        fails("TOO_MANY_LOGINS", () -> account.changePassword(me, NEW, OLD)); // đang bị đoán mật khẩu
    }
}
