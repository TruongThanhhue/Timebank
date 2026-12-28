package vn.edu.timebank.identity;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import vn.edu.timebank.TimeBankApplication;
import vn.edu.timebank.identity.application.port.out.SessionRegistry;
import vn.edu.timebank.identity.domain.Role;

import static org.junit.jupiter.api.Assertions.*;

/** F01: lớp chặn JWT của MỌI API. Dùng profile example nên không cần PostgreSQL. */
class EndpointSecurityTest {
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final String EXAMPLE = "/api/v1/examples/skills/java";
    private static final UUID MEMBER = UUID.randomUUID(), STAMP = UUID.randomUUID();
    /** API duy nhất được gọi khi chưa đăng nhập. Thêm dòng vào đây là một quyết định cần review. */
    private static final Set<String> PUBLIC = Set.of("POST /api/v1/auth/register", "POST /api/v1/auth/login",
            "POST /api/v1/auth/password/forgot", "POST /api/v1/auth/password/reset", "POST /api/v1/auth/email/verify",
            "GET /api/v1/skills");
    private static ServletWebServerApplicationContext app;
    private static byte[] key;

    @TestConfiguration
    static class OneUser {
        @Bean @Primary SessionRegistry session() {
            return id -> MEMBER.equals(id) ? Optional.of(new SessionRegistry.ActiveSession(STAMP, Role.USER)) : Optional.empty();
        }
    }

    @BeforeAll static void start() {
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(TimeBankApplication.class, OneUser.class)
                .run("--spring.profiles.active=example", "--server.port=0", "--server.address=127.0.0.1",
                        "--logging.level.root=WARN", "--spring.main.banner-mode=off",
                        // Việc định kỳ của F14 không có PostgreSQL ở đây: không ghi log lỗi và không chờ 30 giây khi tắt.
                        "--logging.level.org.springframework.scheduling=OFF", "--spring.lifecycle.timeout-per-shutdown-phase=1s");
        key = app.getBean(SecretKey.class).getEncoded();
    }

    @AfterAll static void stop() { if (app != null) app.close(); }

    private static int call(String method, String path, String authorization) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + app.getWebServer().getPort() + path))
                .method(method, HttpRequest.BodyPublishers.noBody());
        if (authorization != null) request.header("Authorization", authorization);
        return HTTP.send(request.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    private static String jwt(String alg, byte[] secret, String issuer, UUID sub, UUID stamp, String role, long expires) throws Exception {
        var encoder = Base64.getUrlEncoder().withoutPadding();
        String head = encoder.encodeToString(("{\"alg\":\"" + alg + "\",\"typ\":\"JWT\"}").getBytes(StandardCharsets.UTF_8));
        String body = encoder.encodeToString("""
                {"iss":"%s","sub":"%s","stamp":"%s","role":"%s","iat":%d,"exp":%d}
                """.formatted(issuer, sub, stamp, role, expires - 7200, expires).getBytes(StandardCharsets.UTF_8));
        if (alg.equals("none")) return head + "." + body + ".";
        var mac = Mac.getInstance(alg.equals("HS512") ? "HmacSHA512" : "HmacSHA256");
        mac.init(new SecretKeySpec(secret, mac.getAlgorithm()));
        return head + "." + body + "." + encoder.encodeToString(mac.doFinal((head + "." + body).getBytes(StandardCharsets.UTF_8)));
    }

    private static long inOneHour() { return Instant.now().getEpochSecond() + 3600; }
    private static String valid(String role) throws Exception {
        return jwt("HS256", key, "timebank", MEMBER, STAMP, role, inOneHour());
    }

    record Attack(String name, String header) { @Override public String toString() { return name; } }

    static List<Attack> badTokens() throws Exception {
        String good = valid("USER"), signature = good.substring(good.lastIndexOf('.') + 1);
        String flipped = good.substring(0, good.length() - signature.length()) + (signature.startsWith("A") ? "B" : "A") + signature.substring(1);
        String other = valid("ADMIN");
        return List.of(
                new Attack("thiếu header", null),
                new Attack("header không có Bearer", good),
                new Attack("sai scheme Basic", "Basic " + good),
                new Attack("Bearer rỗng", "Bearer "),
                new Attack("chuỗi rác", "Bearer abc.def.ghi"),
                new Attack("hết hạn 2 phút trước", "Bearer " + jwt("HS256", key, "timebank", MEMBER, STAMP, "USER", inOneHour() - 3720)),
                new Attack("đổi một ký tự chữ ký", "Bearer " + flipped),
                new Attack("ghép payload ADMIN với chữ ký USER", "Bearer " + other.substring(0, other.lastIndexOf('.') + 1) + signature),
                new Attack("ký bằng khóa khác", "Bearer " + jwt("HS256", "x".repeat(64).getBytes(StandardCharsets.UTF_8), "timebank", MEMBER, STAMP, "USER", inOneHour())),
                new Attack("alg none", "Bearer " + jwt("none", key, "timebank", MEMBER, STAMP, "USER", inOneHour())),
                new Attack("alg HS512", "Bearer " + jwt("HS512", key, "timebank", MEMBER, STAMP, "USER", inOneHour())),
                new Attack("issuer lạ", "Bearer " + jwt("HS256", key, "evil", MEMBER, STAMP, "USER", inOneHour())),
                new Attack("thành viên không tồn tại", "Bearer " + jwt("HS256", key, "timebank", UUID.randomUUID(), STAMP, "USER", inOneHour())),
                new Attack("dấu phiên cũ", "Bearer " + jwt("HS256", key, "timebank", MEMBER, UUID.randomUUID(), "USER", inOneHour())));
    }

    @ParameterizedTest(name = "{0}") @MethodSource("badTokens")
    void exampleSkill_withBadToken_returns401(Attack attack) throws Exception {
        assertEquals(401, call("GET", EXAMPLE, attack.header()));
        assertEquals(401, call("GET", "/api/v1/profile/me", attack.header()));
        assertEquals(401, call("GET", "/api/v1/admin/accounts", attack.header()));
    }

    @Test void exampleSkill_withTokenInQueryString_returns401() throws Exception {
        assertEquals(401, call("GET", EXAMPLE + "?access_token=" + valid("USER"), null));
    }

    @Test void exampleSkill_withValidToken_returns200() throws Exception {
        assertEquals(200, call("GET", EXAMPLE, "Bearer " + valid("USER")));
    }

    /** Đọc thẳng bảng định tuyến của Spring: API mới thêm sau này tự động được kiểm tra. */
    private static List<String> routes() {
        var result = new TreeSet<String>();
        app.getBean("requestMappingHandlerMapping", RequestMappingHandlerMapping.class).getHandlerMethods().forEach((route, handler) -> {
            if (!handler.getBeanType().getName().startsWith("vn.edu.timebank.")) return;
            for (String path : route.getPatternValues())
                for (var method : route.getMethodsCondition().getMethods())
                    result.add(method + " " + path.replaceAll("\\{[^}]+}", UUID.randomUUID().toString()));
        });
        assertTrue(result.size() > 50, "Không đọc được bảng định tuyến: " + result.size());
        return new ArrayList<>(result);
    }

    @Test void everyRoute_withoutToken_returns401ExceptThePublicList() throws Exception {
        var open = new TreeSet<String>();
        for (String route : routes()) {
            String[] part = route.split(" ");
            if (call(part[0], part[1], null) != 401) open.add(route);
        }
        assertEquals(new TreeSet<>(PUBLIC), open);
    }

    @Test void everyAdminRoute_withUserToken_returns403EvenIfTheTokenClaimsAdmin() throws Exception {
        var admin = routes().stream().filter(r -> r.contains(" /api/v1/admin/")).toList();
        assertFalse(admin.isEmpty());
        for (String route : admin) {
            String[] part = route.split(" ");
            assertEquals(403, call(part[0], part[1], "Bearer " + valid("USER")), route);
            assertEquals(403, call(part[0], part[1], "Bearer " + valid("ADMIN")), route);
        }
    }

    /** R13. Lớp chặn thứ hai: lỡ sửa sai luật đường dẫn thì API quản trị vẫn không mở ra. */
    @Test void everyAdminRoute_alsoChecksTheRoleAtTheController() {
        app.getBean("requestMappingHandlerMapping", RequestMappingHandlerMapping.class).getHandlerMethods().forEach((route, handler) -> {
            if (route.getPatternValues().stream().anyMatch(path -> path.startsWith("/api/v1/admin/")))
                assertTrue(handler.hasMethodAnnotation(PreAuthorize.class)
                        || handler.getBeanType().isAnnotationPresent(PreAuthorize.class), handler.toString());
        });
    }
}
