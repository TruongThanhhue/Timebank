package vn.edu.timebank.identity;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.timebank.TimeBankApplication;
import vn.edu.timebank.identity.application.port.in.MemberQuery;
import vn.edu.timebank.identity.application.port.out.MailPort;
import vn.edu.timebank.identity.application.port.out.VerificationMailPort;

import static org.junit.jupiter.api.Assertions.*;

/** Chỉ chạy trên PostgreSQL tạm do tools/identity.ps1 cấp. Không gửi thư ra ngoài. */
@EnabledIfSystemProperty(named = "timebank.test.identity", matches = "true")
class IdentityHttpTest {
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String PASSWORD = "TrangThai123";
    private static ServletWebServerApplicationContext app;
    private static JdbcTemplate db;
    private static String base;
    private static final BlockingQueue<String> RESET_MAILS = new LinkedBlockingQueue<>();
    private static volatile String verifyToken;

    @TestConfiguration
    static class TestMail {
        @Bean @Primary
        MailPort capture(javax.sql.DataSource source) {
            return (email, token) -> {
                // Đọc bằng kết nối khác để xác nhận commit đã hoàn tất.
                try (var connection = source.getConnection();
                     var stmt = connection.prepareStatement(
                             "select count(*) from tb.password_reset_token t join tb.account a on t.member_id=a.id where a.email=? and t.kind='RESET' and t.used_at is null")) {
                    assertTrue(token.matches("[0-9]{6}"));
                    stmt.setString(1, email);
                    try (var rows = stmt.executeQuery()) {
                        assertTrue(rows.next());
                        assertEquals(1, rows.getInt(1));
                    }
                    RESET_MAILS.add(token);
                } catch (java.sql.SQLException ex) {
                    throw new AssertionError(ex);
                }
            };
        }
    }

    @TestConfiguration
    static class TestVerification {
        @Bean @Primary
        VerificationMailPort captureVerification() { return (email, token) -> verifyToken = token; }
    }

    @BeforeAll static void start() {
        assertEquals("tb_app_test", System.getenv("BUSINESS_DB_USER"));
        assertTrue(System.getenv("BUSINESS_DB_URL").startsWith("jdbc:postgresql://127.0.0.1:"));
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(TimeBankApplication.class, TestMail.class, TestVerification.class)
                .run("--server.port=0", "--logging.level.root=WARN", "--spring.main.banner-mode=off");
        base = "http://127.0.0.1:" + app.getWebServer().getPort() + "/api/v1/";
        db = app.getBean("businessJdbc", JdbcTemplate.class);
        assertEquals("tb_app_test", db.queryForObject("select current_user", String.class));
    }

    @AfterAll static void close() { if (app != null) app.close(); }

    private static HttpResponse<String> call(String method, String path, String jwt, Object body) throws Exception {
        var req = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(15));
        if (jwt != null) req.header("Authorization", "Bearer " + jwt);
        if (body != null) req.header("Content-Type", "application/json");
        return HTTP.send(req.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static JsonNode expect(int status, String verb, String path, String jwt, Object body) throws Exception {
        var response = call(verb, path, jwt, body);
        assertEquals(status, response.statusCode(), verb + " " + path);
        return JSON.readTree(response.body());
    }

    private static Map<String,String> account(String email) {
        return Map.of("email", email, "password", PASSWORD);
    }

    private static String register(String email) throws Exception {
        return expect(201, "POST", "auth/register", null, account(email)).get("memberId").asText();
    }

    private static String login(String email) throws Exception {
        return expect(200, "POST", "auth/login", null, account(email)).get("accessToken").asText();
    }

    private static String resetMail() throws Exception {
        return java.util.Objects.requireNonNull(RESET_MAILS.poll(5, TimeUnit.SECONDS), "Chưa nhận được thư");
    }

    private static List<Integer> race(Callable<Integer> a, Callable<Integer> b) throws Exception {
        try (var executor = Executors.newFixedThreadPool(2)) {
            var one = executor.submit(a);
            var two = executor.submit(b);
            return List.of(one.get(20, TimeUnit.SECONDS), two.get(20, TimeUnit.SECONDS))
                    .stream().sorted().toList();
        }
    }

    @Test void anonymousUsersCanLoadTheAccountPageAndAssets() throws Exception {
        for (String path : List.of("/", "/index.html", "/identity.js", "/identity.css", "/preview.js",
                "/navigation.js", "/assets/tailwind.css", "/assets/fonts.css", "/assets/team-home.jpg",
                "/assets/leaflet.js", "/assets/lucide.min.js")) {
            var request = HttpRequest.newBuilder(URI.create(base).resolve(path)).GET().build();
            var response = HTTP.send(request, HttpResponse.BodyHandlers.ofByteArray());
            assertEquals(200, response.statusCode(), path);
            assertTrue(response.body().length > 0, path);
            if (path.equals("/") || path.equals("/index.html")) {
                String html = new String(response.body(), java.nio.charset.StandardCharsets.UTF_8);
                assertTrue(html.contains("id=\"view-profile\""));
                assertTrue(html.contains("id=\"form-login\""));
                assertFalse(html.contains("exitAuthToDemo"));
                assertFalse(html.contains("cdn.tailwindcss.com"));
            }
        }
    }

    @Test void guestViewsDoNotGrantAccessToPrivateProfile() throws Exception {
        expect(401, "GET", "profile/me", null, null);
        expect(401, "GET", "profiles/" + UUID.randomUUID(), null, null);
    }


    @Test void registrationCreatesOnlyOneIdentityUnderContention() throws Exception {
        String email = "same@example.test";
        Callable<Integer> register = () -> call("POST","auth/register", null, account(email)).statusCode();
        assertEquals(List.of(201,409), race(register, register));
        expect(409, "POST","auth/register",null, account("  SAME@example.test "));
        String jwt = login(email);
        JsonNode p = expect(200, "GET", "profile/me", jwt, null);
        assertEquals("Thành viên", p.get("displayName").asText());
        assertEquals("EITHER", p.get("preferredMode").asText());
        assertFalse(p.get("showEmployer").asBoolean());
        assertEquals("ACTIVE", p.get("accountStatus").asText());
        assertTrue(db.queryForObject("select password_hash like '$2%' from tb.account where email=?",
                Boolean.class, email));
        UUID id = UUID.fromString(p.get("memberId").asText());
        var query = app.getBean(MemberQuery.class);
        assertTrue(query.isActive(id));
        assertEquals("Thành viên", query.summary(id).orElseThrow().displayName());
    }

    @Test void profileFailureRollsBackRegistration() throws Exception {
        var error = expect(500, "POST", "auth/register", null, account("rollback@example.test"));
        assertEquals("INTERNAL_ERROR", error.get("code").asText());
        assertFalse(error.toString().contains("TEST_PROFILE_REJECTED"));
        assertEquals(0, db.queryForObject("select count(*) from tb.account where email='rollback@example.test'",
                Integer.class));
    }

    @Test void resetIsSingleUseAndInvalidatesOldSessions() throws Exception {
        String email = "reset@example.test";
        register(email);
        String jwt = login(email);
        var unknown = expect(202,"POST","auth/password/forgot",null,Map.of("email","missing@example.test"));
        for (int i=0; i<2; i++) {
            assertEquals(unknown, expect(202,"POST","auth/password/forgot",null,Map.of("email",email)));
        }
        var reset = Map.of("email",email,"otp",resetMail(),"password","NewPassword567");
        assertNull(RESET_MAILS.poll(500, TimeUnit.MILLISECONDS), "Email lạ và lần gửi lại trong 60 giây không có thư");
        Callable<Integer> attempt = () -> call("POST","auth/password/reset",null,reset).statusCode();
        assertEquals(List.of(204,400), race(attempt, attempt));
        expect(401, "GET", "profile/me", jwt, null);
        expect(401, "POST", "auth/login", null, account(email));
        var logged = expect(200,"POST","auth/login",null,Map.of("email", email,"password","NewPassword567"));
        expect(200,"GET","profile/me",logged.get("accessToken").asText(),null);
    }

    @Test void verifiedEmailGetsTheWelcomeCoinsOnce() throws Exception {
        String email = "verify@example.test";
        register(email);
        String jwt = login(email);
        assertFalse(expect(200,"GET","account",jwt,null).get("emailVerified").asBoolean());
        expect(204,"POST","account/verification",jwt,null);
        assertEquals("MAIL_COOLDOWN", expect(429,"POST","account/verification",jwt,null).get("code").asText());
        expect(400,"POST","auth/email/verify",null,Map.of("token","sai"));
        expect(204,"POST","auth/email/verify",null,Map.of("email",email,"otp",verifyToken));
        expect(400,"POST","auth/email/verify",null,Map.of("email",email,"otp",verifyToken));
        assertTrue(expect(200,"GET","account",jwt,null).get("emailVerified").asBoolean());
        assertEquals(50, expect(200,"GET","me/wallet",jwt,null).get("balance").asInt());
        assertEquals("ALREADY_VERIFIED", expect(409,"POST","account/verification",jwt,null).get("code").asText());
    }

    @Test void closedAccountReopensByEmailAndKeepsItsId() throws Exception {
        String email = "comeback@example.test";
        String id = register(email);
        String jwt = login(email);
        expect(204,"POST","account/close",jwt,null);
        expect(401,"GET","profile/me",jwt,null);
        expect(401,"POST","auth/login",null,account(email));
        assertEquals("EMAIL_TAKEN", expect(409,"POST","auth/register",null,account(email)).get("code").asText());

        expect(202,"POST","auth/password/forgot",null,Map.of("email",email));
        expect(204,"POST","auth/password/reset",null,Map.of("email",email,"otp",resetMail(),"password","QuayLai12345"));
        var back = expect(200,"POST","auth/login",null,Map.of("email",email,"password","QuayLai12345"));
        assertEquals(id, back.get("memberId").asText());
        // Mã trong thư cũng là bằng chứng đọc được email.
        assertTrue(expect(200,"GET","account",back.get("accessToken").asText(),null).get("emailVerified").asBoolean());
    }

    /** Đăng nhập từ một địa chỉ khác, như khi có reverse proxy trên cùng máy chuyển tiếp. */
    private static HttpResponse<String> loginFrom(String forwarded, Object body) throws Exception {
        return HTTP.send(HttpRequest.newBuilder(URI.create(base + "auth/login")).header("Content-Type", "application/json")
                .header("X-Forwarded-For", forwarded).POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @Test void fiveWrongPasswordsStopTheGuesserNotTheOwner() throws Exception {
        String email = "guessed@example.test";
        register(email);
        var wrong = Map.of("email", email, "password", "notThePassword1");
        for (int n=0; n<5; n++) assertEquals(401, loginFrom("203.0.113.7", wrong).statusCode());
        var stopped = loginFrom("203.0.113.7", account(email));
        assertEquals(429, stopped.statusCode());
        assertEquals("TOO_MANY_LOGINS", JSON.readTree(stopped.body()).get("code").asText());
        // Người thử tự khai thêm địa chỉ giả ở đầu, proxy vẫn ghi địa chỉ thật ở cuối.
        assertEquals(429, loginFrom("198.51.100.1, 203.0.113.7", account(email)).statusCode());
        assertEquals(200, loginFrom("203.0.113.8", account(email)).statusCode());
        login(email);
    }

    @Test void ownerPreferencesAndPublicFieldsStaySeparate() throws Exception {
        String id = register("owner@example.test");
        String owner = login("owner@example.test");
        register("viewer@example.test");
        String viewer = login("viewer@example.test");
        expect(401,"GET","profile/me",null,null);
        expect(200,"GET","skills",null,null); // biểu mẫu đăng ký cần danh mục kỹ năng
        var prefs = Map.of("preferredSkill","JAVA", "showEmployer",true);
        expect(200,"PUT","profile/me/preferences",owner,prefs);
        JsonNode p = expect(200,"PUT","profile/me",owner,
                Map.of("displayName","  Nguyễn Tùng  ","bio","Dạy Java","preferredMode","ONLINE"));
        assertEquals("java", p.get("preferredSkill").asText());
        assertTrue(p.get("showEmployer").asBoolean());
        var profile = expect(200,"GET","profiles/"+id, viewer,null);
        assertEquals("Nguyễn Tùng",profile.get("displayName").asText());
        for (String field : List.of("accountStatus","email","passwordHash","preferredSkill","showEmployer")) {
            assertFalse(profile.has(field));
        }
        expect(400,"PUT","profile/me",viewer, Map.of("memberId",id, "displayName","Đổi tên",
                "bio","","preferredMode","OFFLINE"));
        assertEquals("Thành viên",expect(200,"GET","profile/me",viewer,null).get("displayName").asText());
        assertEquals("Nguyễn Tùng",expect(200,"GET","profile/me",owner,null).get("displayName").asText());
        expect(404,"GET","profiles/11111111-1111-4111-8111-111111111111",viewer,null);
        expect(404,"GET","profiles/"+UUID.randomUUID(),viewer,null);
        expect(200,"PUT","profile/me",owner, Map.of("displayName","Tên mới","bio","","preferredMode","EITHER"));
        assertNull(db.queryForObject("select preferred_mode from tb.member_profile where member_id=?",
                String.class, UUID.fromString(id)));
        var clear = JSON.createObjectNode().putNull("preferredSkill").put("showEmployer",false);
        assertTrue(expect(200,"PUT","profile/me/preferences",owner,clear).get("preferredSkill").isNull());
    }

    @Test void declarationsDoNotBecomeCredentials() throws Exception {
        register("tutor@example.test");
        String jwt = login("tutor@example.test");
        assertTrue(expect(200,"GET","skills",jwt,null).size() >= 12);
        String path = "profile/me/skills";
        expect(400,"POST",path,jwt,Map.of("skillCode","java","level",6));
        expect(400,"POST",path,jwt,Map.of("skillCode","java","level",2.5));
        expect(400,"POST",path,jwt,Map.of("skillCode","!","level",1));
        expect(404,"POST",path,jwt,Map.of("skillCode","unknown","level",1));
        expect(200,"POST",path,jwt,Map.of("skillCode"," JAVA ","level",1));
        var skills = expect(200,"POST",path,jwt,Map.of("skillCode","java","level",5)).get("skills");
        assertEquals(1, skills.size());
        assertEquals(5,skills.get(0).get("selfDeclaredLevel").asInt());
        assertTrue(skills.get(0).get("verifiedLevel").isNull());
        assertTrue(expect(200,"DELETE",path+"/java",jwt,null).get("skills").isEmpty());
        expect(404,"DELETE",path+"/java",jwt,null);
    }

    @Test void concurrentSkillDeclarationsCannotExceedThirty() throws Exception {
        UUID id = UUID.fromString(register("limit@example.test"));
        String jwt = login("limit@example.test");
        db.update("insert into tb.member_skill select ?, 'test-'||n, 2 from generate_series(1,29) n", id);
        String path = "profile/me/skills";
        assertEquals(List.of(200,409), race(
                () -> call("POST",path,jwt,Map.of("skillCode","test-30","level",1)).statusCode(),
                () -> call("POST",path,jwt,Map.of("skillCode","test-31","level",1)).statusCode()));
        assertEquals(30,expect(200,"POST",path,jwt,Map.of("skillCode","test-1","level",4)).get("skills").size());
    }

    // ---- PR07: phân quyền USER / ADMIN ----------------------------------------------------------------
    // Tài khoản admin1..admin3@example.test (mật khẩu PASSWORD) do tests/roles.sql tạo bằng chủ sở hữu migration;
    // tài khoản ứng dụng không có quyền ghi cột role.

    private static JsonNode jwtPayload(String jwt) throws Exception {
        String body = jwt.split("\\.")[1];
        return JSON.readTree(java.util.Base64.getUrlDecoder().decode(body));
    }

    /** Tự ký JWT bằng JWT_SECRET của cụm thử để kiểm tra cách máy chủ xử lý token bất thường. */
    private static String signedJwt(String sub, String stamp, String role, long expiresAtEpoch) throws Exception {
        var enc = java.util.Base64.getUrlEncoder().withoutPadding();
        var utf8 = java.nio.charset.StandardCharsets.UTF_8;
        String header = enc.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(utf8));
        var claims = JSON.createObjectNode().put("iss", "timebank").put("sub", sub)
                .put("iat", expiresAtEpoch - 60).put("exp", expiresAtEpoch);
        if (stamp != null) claims.put("stamp", stamp);
        if (role != null) claims.put("role", role);
        String payload = enc.encodeToString(JSON.writeValueAsBytes(claims));
        var mac = javax.crypto.Mac.getInstance("HmacSHA256");
        mac.init(new javax.crypto.spec.SecretKeySpec(System.getenv("JWT_SECRET").getBytes(utf8), "HmacSHA256"));
        return header + "." + payload + "." + enc.encodeToString(mac.doFinal((header + "." + payload).getBytes(utf8)));
    }

    private static String stampOf(String memberId) {
        return db.queryForObject("select session_stamp::text from tb.account where id=?",
                String.class, UUID.fromString(memberId));
    }

    @Test void tc01To03RegistrationIsUserAndLoginCarriesTheRole() throws Exception {
        String id = register("plain@example.test");
        assertEquals("USER", db.queryForObject("select role from tb.account where email=?",
                String.class, "plain@example.test"));
        String user = login("plain@example.test");
        assertEquals("USER", jwtPayload(user).get("role").asText());
        assertEquals("USER", expect(200, "GET", "profile/me", user, null).get("role").asText());

        String admin = login("admin1@example.test");
        assertEquals("ADMIN", jwtPayload(admin).get("role").asText());
        assertEquals("ADMIN", expect(200, "GET", "profile/me", admin, null).get("role").asText());
        // Hồ sơ công khai không lộ vai trò
        assertFalse(expect(200, "GET", "profiles/" + id, admin, null).has("role"));
    }

    @Test void tc04To06AdminApiIsForAdminsOnly() throws Exception {
        register("member@example.test");
        String user = login("member@example.test");
        expect(401, "GET", "admin/accounts", null, null);
        expect(403, "GET", "admin/accounts", user, null);
        JsonNode accounts = expect(200, "GET", "admin/accounts?size=100", login("admin1@example.test"), null);
        assertTrue(accounts.size() >= 3);
        for (JsonNode account : accounts) {
            assertFalse(account.has("passwordHash"));
            assertTrue(List.of("USER", "ADMIN").contains(account.get("role").asText()));
        }
        expect(400, "GET", "admin/accounts?size=1000", login("admin1@example.test"), null);
    }

    @Test void tc07To08UsersOnlySeeOthersPublicFields() throws Exception {
        String ownerId = register("private-owner@example.test");
        String owner = login("private-owner@example.test");
        register("private-other@example.test");
        String other = login("private-other@example.test");
        assertEquals("USER", expect(200, "GET", "profile/me", owner, null).get("role").asText());
        JsonNode seen = expect(200, "GET", "profiles/" + ownerId, other, null);
        for (String field : List.of("role", "email", "accountStatus", "preferredSkill", "showEmployer")) {
            assertFalse(seen.has(field), field);
        }
    }

    @Test void tc11RegistrationCannotChooseARole() throws Exception {
        expect(400, "POST", "auth/register", null,
                Map.of("email", "wannabe@example.test", "password", PASSWORD, "role", "ADMIN"));
        assertEquals(0, db.queryForObject("select count(*) from tb.account where email='wannabe@example.test'",
                Integer.class));
    }

    @Test void tc12ProfileUpdateCannotChangeTheRole() throws Exception {
        register("stays-user@example.test");
        String jwt = login("stays-user@example.test");
        expect(400, "PUT", "profile/me", jwt,
                Map.of("displayName", "Tên", "bio", "", "preferredMode", "EITHER", "role", "ADMIN"));
        assertEquals("USER", expect(200, "GET", "profile/me", jwt, null).get("role").asText());
        assertEquals("USER", db.queryForObject("select role from tb.account where email=?",
                String.class, "stays-user@example.test"));
    }

    @Test void tc13DemotionRevokesOldTokensAndLaterLoginGetsForbidden() throws Exception {
        String email = "admin3@example.test";
        String old = login(email);
        expect(200, "GET", "admin/accounts", old, null);
        try {
            // Mô phỏng ops/promote-admin.sql ... -v role=USER (hàm chỉ có trong cụm thử, xem tests/roles.sql)
            assertEquals(1, db.queryForObject("select tb.test_set_role(?, 'USER')", Integer.class, email));
            expect(401, "GET", "admin/accounts", old, null);
            expect(401, "GET", "profile/me", old, null);
            String fresh = login(email);
            assertEquals("USER", jwtPayload(fresh).get("role").asText());
            expect(403, "GET", "admin/accounts", fresh, null);
        } finally {
            db.queryForObject("select tb.test_set_role(?, 'ADMIN')", Integer.class, email);
        }
        expect(200, "GET", "admin/accounts", login(email), null);
    }

    @Test void tc14ExpiredOrAbnormalTokensAreRejected() throws Exception {
        String id = register("token-user@example.test");
        long now = java.time.Instant.now().getEpochSecond();
        String stamp = stampOf(id);
        expect(200, "GET", "profile/me", signedJwt(id, stamp, "USER", now + 600), null);
        expect(401, "GET", "profile/me", signedJwt(id, stamp, "USER", now - 3600), null);            // hết hạn
        expect(401, "GET", "profile/me", signedJwt(id, null, "USER", now + 600), null);              // thiếu stamp
        expect(401, "GET", "profile/me", signedJwt(id, UUID.randomUUID().toString(), "USER", now + 600), null);
        // Token ký đúng nhưng tự ghi role=ADMIN: máy chủ lấy vai trò từ database nên vẫn chỉ là USER
        String forged = signedJwt(id, stamp, "ADMIN", now + 600);
        expect(403, "GET", "admin/accounts", forged, null);
        assertEquals("USER", expect(200, "GET", "profile/me", forged, null).get("role").asText());
    }

    @Test void adminCanCreateOnlyNewAccountsAndOwnerSetsPasswordWithOtp() throws Exception {
        String path = "admin/accounts/admins";
        String existing = "kept-member@example.test";
        register(existing);
        String user = login(existing), admin = login("admin1@example.test");
        String email = "added-admin@example.test";
        var body = Map.of("email", "  ADDED-admin@example.test ", "displayName", "  Quản trị mới ");
        expect(401, "POST", path, null, body);
        expect(403, "POST", path, user, body);
        expect(400, "POST", path, admin, Map.of("email", email, "displayName", " "));
        expect(400, "POST", path, admin, Map.of("email", "invalid", "displayName", "An"));
        expect(409, "POST", path, admin, Map.of("email", existing, "displayName", "An"));
        assertEquals("USER", expect(200, "GET", "profile/me", user, null).get("role").asText());
        assertEquals(List.of(201, 409), race(() -> call("POST", path, admin, body).statusCode(),
                () -> call("POST", path, admin, body).statusCode()));
        assertEquals(1, db.queryForObject("select count(*) from tb.account where email=? and role='ADMIN'",
                Integer.class, email));
        expect(401, "POST", "auth/login", null, account(email));
        expect(202, "POST", "auth/password/forgot", null, Map.of("email", email));
        var reset = Map.of("email", email, "otp", resetMail(), "password", PASSWORD);
        expect(204, "POST", "auth/password/reset", null, reset);
        expect(400, "POST", "auth/password/reset", null, reset);
        String jwt = login(email);
        var me = expect(200, "GET", "profile/me", jwt, null);
        assertEquals("Quản trị mới", me.get("displayName").asText());
        assertEquals("ADMIN", me.get("role").asText());
        expect(200, "GET", "admin/accounts", jwt, null);
    }

    @Test void adminDirectoryAndPrivateMessages() throws Exception {
        String root = "admin/accounts/admins", alice = login("admin1@example.test"), bob = login("admin2@example.test");
        String a = expect(200,"GET","profile/me",alice,null).get("memberId").asText();
        String b = expect(200,"GET","profile/me",bob,null).get("memberId").asText();
        String uid = register("regular-team@example.test"), user = login("regular-team@example.test");
        String path = root + "/" + b + "/messages", reverse = root + "/" + a + "/messages";
        var msg = Map.of("text","  Lịch trực hôm nay  ");
        expect(401,"GET",root,null,null);
        expect(403,"GET",root,user,null);
        expect(403,"POST",path,user,msg);
        expect(403,"GET",path,user,null);
        expect(400,"POST",reverse,alice,msg);
        expect(400,"POST",path,alice,Map.of("text","  "));
        expect(400,"POST",path,alice,Map.of("text","x".repeat(2001)));
        expect(404,"POST",root+"/"+uid+"/messages",alice,msg);
        expect(404,"GET",root+"/"+uid+"/messages",alice,null);
        expect(204,"POST",path,alice,msg);
        expect(204,"POST",reverse,bob,Map.of("text","Đã nhận"));
        JsonNode history = expect(200,"GET",reverse,bob,null);
        assertEquals(2,history.size());
        assertEquals("Lịch trực hôm nay",history.get(0).get("text").asText());
        assertEquals(a,history.get(0).get("senderId").asText());
        assertEquals(b,history.get(1).get("senderId").asText());
        assertEquals(history,expect(200,"GET",path,alice,null));
        assertEquals(1,expect(200,"GET",path+"?before="+history.get(1).get("id"),alice,null).size());
        assertTrue(expect(200,"GET",path,login("admin3@example.test"),null).isEmpty());
        assertFalse(expect(200,"GET",root,alice,null).toString().contains(uid));
        String email = "remove-team@example.test";
        String id = expect(201,"POST",root,alice,Map.of("email",email,"displayName","Admin mới")).get("memberId").asText();
        String one = root+"/"+id;
        var change = Map.of("displayName","Hà Anh","bio","Phụ trách duyệt chứng chỉ");
        expect(403,"PUT",one,user,change);
        expect(404,"PUT",root+"/"+uid,alice,change);
        expect(400,"PUT",one,alice,Map.of("displayName"," ","bio",""));
        expect(204,"PUT",one,alice,change);
        JsonNode info = expect(200,"GET",one,alice,null);
        assertEquals(change.get("displayName"),info.get("displayName").asText());
        assertEquals(change.get("bio"),info.get("bio").asText());
        assertEquals(email,info.get("email").asText());
        assertFalse(info.has("passwordHash"));
        expect(403,"DELETE",one,user,null);
        expect(409,"DELETE",root+"/"+a,alice,null);
        expect(404,"DELETE",root+"/"+uid,alice,null);
        expect(202,"POST","auth/password/forgot",null,Map.of("email",email));
        expect(204,"POST","auth/password/reset",null,Map.of("email",email,"otp",resetMail(),"password",PASSWORD));
        String previous = login(email);
        expect(204,"POST",one+"/messages",bob,msg);
        expect(204,"DELETE",one,alice,null);
        expect(401,"GET",root,previous,null);
        expect(404,"GET",one,alice,null);
        expect(404,"POST",one+"/messages",bob,msg);
        expect(409,"POST","admin/accounts/"+id+"/unlock",alice,null);
        assertFalse(expect(200,"GET",root,alice,null).toString().contains(id));
        assertFalse(expect(200,"GET","admin/accounts?size=100",alice,null).toString().contains(id));
    }

    @Test void adminListShowsNewestFirst() throws Exception {
        String admin = login("admin1@example.test");
        String email = "list-newest-" + UUID.randomUUID().toString().substring(0, 8) + "@example.test";
        String id = register(email);
        JsonNode first = expect(200, "GET", "admin/accounts?page=0&size=20", admin, null);
        assertEquals(id, first.get(0).get("memberId").asText());      // tài khoản mới nhất đứng đầu
        assertEquals("ACTIVE", first.get(0).get("accountStatus").asText());
        assertTrue(first.get(0).get("active").asBoolean());
        assertEquals("ACTIVE", accountStatusOf(admin, "admin1@example.test"));
        // Hai trang liên tiếp không trùng nhau
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int page = 0; page < 3; page++) {
            for (JsonNode a : expect(200, "GET", "admin/accounts?page=" + page + "&size=5", admin, null)) {
                assertTrue(seen.add(a.get("memberId").asText()));
            }
        }
    }

    private static String accountStatusOf(String adminJwt, String email) throws Exception {
        // Các bộ test HTTP dùng chung database. Tài khoản mẫu có thể nằm sau 100 tài khoản mới nhất.
        int size = 100;
        var seen = new java.util.HashSet<String>();
        for (int page = 0; ; page++) {
            String path = "admin/accounts?page=" + page + "&size=" + size;
            JsonNode accounts = expect(200, "GET", path, adminJwt, null);
            for (JsonNode account : accounts) {
                String id = account.get("memberId").asText();
                assertTrue(seen.add(id), "Tài khoản lặp giữa các trang: " + id);
                if (email.equals(account.get("email").asText())) return account.get("accountStatus").asText();
            }
            if (accounts.size() < size) break;
        }
        throw new AssertionError("không thấy " + email);
    }
}
