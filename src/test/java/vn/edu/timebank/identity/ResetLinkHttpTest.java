package vn.edu.timebank.identity;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.edu.timebank.identity.application.port.out.SecureTokens;
import vn.edu.timebank.support.TestApi;

import static org.junit.jupiter.api.Assertions.*;

/** F01: liên kết quên mật khẩu trên PostgreSQL thật. */
@EnabledIfSystemProperty(named = "timebank.test.identity", matches = "true")
class ResetLinkHttpTest {
    private static TestApi api;

    @BeforeAll static void start() { api = new TestApi(); }
    @AfterAll static void stop() { if (api != null) api.close(); }

    private static Map<String,String> body(String token) { return Map.of("token", token, "password", "MatKhauMoi567"); }

    /** Ghi thẳng một mã với giờ hết hạn cho trước, giống dữ liệu mà ứng dụng tạo. */
    private static String token(String member, Instant expires) {
        String raw = "tu-tao-" + UUID.randomUUID();
        api.db.update("INSERT INTO tb.password_reset_token(id,member_id,token_hash,expires_at,created_at) VALUES(?,?,?,?,?)",
                UUID.randomUUID(), UUID.fromString(member), api.app.getBean(SecureTokens.class).hash(raw),
                Timestamp.from(expires), Timestamp.from(expires.minusSeconds(1800)));
        return raw;
    }

    @Test void reset_withExpiredUsedOrGuessedToken_returnsTheSameErrorAndKeepsThePassword() throws Exception {
        var user = api.register("link");
        String expired = token(user.id(), Instant.now().minusSeconds(5));
        String used = token(user.id(), Instant.now().plusSeconds(600));
        api.db.update("UPDATE tb.password_reset_token SET used_at=now() WHERE token_hash=?",
                api.app.getBean(SecureTokens.class).hash(used));
        var answer = api.expect(400, "POST", "auth/password/reset", null, body("doan-mo"));
        assertEquals("RESET_TOKEN_INVALID", answer.get("code").asText());
        for (String token : new String[]{expired, used, used + " ", used.toUpperCase()})
            assertEquals(answer, api.expect(400, "POST", "auth/password/reset", null, body(token)), token);
        api.login(user.email(), TestApi.PASSWORD);
        api.get("profile/me", user);
    }

    @Test void reset_whileOthersGuessTokens_stillWorksOnceForTheRealOtp() throws Exception {
        var user = api.register("guess");
        api.expect(202, "POST", "auth/password/forgot", null, Map.of("email", user.email()));
        for (int i = 0; i < 50; i++)
            api.refuse(400, "RESET_TOKEN_INVALID", "POST", "auth/password/reset", null, body(UUID.randomUUID().toString()));
        String code = TestApi.resetMail(user.email());
        assertTrue(code.matches("[0-9]{6}"));
        var reset = Map.of("email", user.email(), "otp", code, "password", "MatKhauMoi567");
        assertEquals(0, api.db.queryForObject("SELECT count(*) FROM tb.password_reset_token WHERE token_hash=?",
                Integer.class, code), "Database chỉ được giữ mã băm");
        api.expect(204, "POST", "auth/password/reset", null, reset);
        api.refuse(400, "RESET_TOKEN_INVALID", "POST", "auth/password/reset", null, reset);
        api.expect(401, "GET", "profile/me", user, null);
        api.login(user.email(), "MatKhauMoi567");
    }

    @Test void reset_withTokenOfAnotherMember_neverChangesTheVictim() throws Exception {
        var victim = api.register("victim");
        var attacker = api.register("attacker");
        String own = token(attacker.id(), Instant.now().plusSeconds(600));
        api.expect(400, "POST", "auth/password/reset", null,
                Map.of("token", own, "password", "MatKhauMoi567", "memberId", victim.id()));
        api.expect(204, "POST", "auth/password/reset", null, body(own));
        api.login(victim.email(), TestApi.PASSWORD);
        api.get("profile/me", victim);
    }
}
