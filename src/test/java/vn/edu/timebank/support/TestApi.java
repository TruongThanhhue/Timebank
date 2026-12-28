package vn.edu.timebank.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.timebank.TimeBankApplication;
import vn.edu.timebank.identity.application.port.out.MailPort;
import vn.edu.timebank.identity.application.port.out.VerificationMailPort;

import static org.junit.jupiter.api.Assertions.*;

/** Mở ứng dụng thật ở cổng ngẫu nhiên và gọi HTTP. Chỉ dùng với PostgreSQL tạm của tools/identity.ps1. */
public final class TestApi implements AutoCloseable {
    public static final String PASSWORD = "TrangThai123";
    /** Mã trong thư, tra theo email. Không gửi thư ra ngoài. */
    public static final Map<String,String> RESET = new ConcurrentHashMap<>(), VERIFY = new ConcurrentHashMap<>();
    /** Thư đặt lại mật khẩu gửi ở luồng riêng, có thể tới sau câu trả lời 202. */
    public static String resetMail(String email) throws InterruptedException {
        for (int i = 0; i < 100 && !RESET.containsKey(email); i++) Thread.sleep(50);
        return Objects.requireNonNull(RESET.get(email), "Chưa nhận được thư");
    }
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final ObjectMapper JSON = new ObjectMapper();

    public record User(String id, String email, String jwt) {}

    @TestConfiguration
    static class Mailbox {
        @Bean @Primary MailPort resetMail() { return RESET::put; }
        @Bean @Primary VerificationMailPort verifyMail() { return VERIFY::put; }
    }

    public final ServletWebServerApplicationContext app;
    public final JdbcTemplate db;
    private final String base;

    public TestApi() {
        assertEquals("tb_app_test", System.getenv("BUSINESS_DB_USER"));
        assertTrue(System.getenv("BUSINESS_DB_URL").startsWith("jdbc:postgresql://127.0.0.1:"));
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(TimeBankApplication.class, Mailbox.class)
                .run("--server.port=0", "--logging.level.root=WARN", "--spring.main.banner-mode=off");
        base = "http://127.0.0.1:" + app.getWebServer().getPort() + "/api/v1/";
        db = app.getBean("businessJdbc", JdbcTemplate.class);
    }

    @Override public void close() { app.close(); }

    private HttpResponse<byte[]> send(String method, String path, String jwt, UUID key, String type, BodyPublisher body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(25)).method(method, body);
        if (jwt != null) request.header("Authorization", "Bearer " + jwt);
        if (key != null) request.header("Idempotency-Key", key.toString());
        if (type != null) request.header("Content-Type", type);
        return HTTP.send(request.build(), HttpResponse.BodyHandlers.ofByteArray());
    }

    public HttpResponse<byte[]> call(String method, String path, User user, Object body) throws Exception {
        return call(null, method, path, user, body);
    }

    /** key là Idempotency-Key, gửi lại cùng khóa thì máy chủ không làm hai lần. */
    public HttpResponse<byte[]> call(UUID key, String method, String path, User user, Object body) throws Exception {
        return send(method, path, user == null ? null : user.jwt(), key, body == null ? null : "application/json",
                body == null ? BodyPublishers.noBody() : BodyPublishers.ofString(
                        body instanceof String text ? text : JSON.writeValueAsString(body)));
    }

    /** Gọi và kiểm tra mã HTTP. Trả về JSON, hoặc null nếu phản hồi rỗng hay không phải JSON. */
    public JsonNode expect(int status, String method, String path, User user, Object body) throws Exception {
        return check(status, method + " " + path, call(method, path, user, body));
    }

    /** Như expect, nhưng là POST kèm Idempotency-Key. */
    public JsonNode post(int status, UUID key, String path, User user, Object body) throws Exception {
        return check(status, "POST " + path, call(key, "POST", path, user, body));
    }

    /** Như expect nhưng so cả mã lỗi nghiệp vụ. */
    public void refuse(int status, String code, String method, String path, User user, Object body) throws Exception {
        assertEquals(code, expect(status, method, path, user, body).path("code").asText(), method + " " + path);
    }

    /** Tải lên một tệp, thân request chính là tệp đó. */
    public JsonNode put(int status, String path, User user, byte[] file) throws Exception {
        return check(status, "PUT " + path, send("PUT", path, user == null ? null : user.jwt(), null,
                "application/octet-stream", BodyPublishers.ofByteArray(file)));
    }

    public JsonNode get(String path, User user) throws Exception { return expect(200, "GET", path, user, null); }

    private static JsonNode check(int status, String label, HttpResponse<byte[]> response) throws Exception {
        boolean json = response.headers().firstValue("Content-Type").orElse("").contains("json");
        assertEquals(status, response.statusCode(),
                () -> label + (json ? " " + new String(response.body(), StandardCharsets.UTF_8) : ""));
        return json && response.body().length > 0 ? JSON.readTree(response.body()) : null;
    }

    public User register(String prefix) throws Exception {
        String email = prefix + "-" + UUID.randomUUID() + "@example.test";
        expect(201, "POST", "auth/register", null, Map.of("email", email, "password", PASSWORD));
        return login(email, PASSWORD);
    }

    /** Đã xác minh email nên có 50 coin, đăng tin được. */
    public User welcomed(String prefix) throws Exception {
        User user = register(prefix);
        welcome(app, user.id());
        return user;
    }
    public static void welcome(ApplicationContext app, String member) {
        app.getBean("businessJdbc", JdbcTemplate.class).queryForList("SELECT tb.confirm_email(?::uuid)", member);
    }

    public User login(String email, String password) throws Exception {
        var session = expect(200, "POST", "auth/login", null, Map.of("email", email, "password", password));
        return new User(session.get("memberId").asText(), email, session.get("accessToken").asText());
    }

    public JsonNode upload(int status, User user, byte[] file, String name, String type) throws Exception {
        var body = new ByteArrayOutputStream();
        // frontend/verify.cjs tìm đúng một hồ sơ tên "Chứng chỉ thử", nên ở đây phải đặt tên khác
        for (var field : Map.of("title", "Hồ sơ QA", "skillCode", "java").entrySet())
            body.writeBytes(("--TbForm\r\nContent-Disposition: form-data; name=\"" + field.getKey() + "\"\r\n\r\n"
                    + field.getValue() + "\r\n").getBytes(StandardCharsets.UTF_8));
        body.writeBytes(("--TbForm\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + name
                + "\"\r\nContent-Type: " + type + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.writeBytes(file);
        body.writeBytes("\r\n--TbForm--\r\n".getBytes(StandardCharsets.UTF_8));
        return check(status, "upload " + name, send("POST", "credentials", user == null ? null : user.jwt(), null,
                "multipart/form-data; boundary=TbForm", BodyPublishers.ofByteArray(body.toByteArray())));
    }

    /** Hồ sơ PDF một trang đã được chủ che, gửi và ADMIN duyệt. Trả về "credentials/{id}". */
    public String approved(User owner, User admin, byte[] pdf) throws Exception {
        String path = "credentials/" + upload(201, owner, pdf, "a.pdf", "application/pdf").get("id").asText();
        String review = path + "/review";
        expect(200, "POST", review + "/draft", owner, Map.of("revision", 0, "pages", List.of(List.of())));
        expect(200, "GET", review + "/1/pages/1", owner, null);
        expect(200, "POST", review + "/submit", owner, Map.of("revision", 1, "allPagesChecked", true));
        expect(200, "GET", review + "/1/pages/1", admin, null);
        expect(200, "GET", review + "/1/pages/1?original=true", admin, null);
        expect(200, "POST", review + "/decision", admin, decision("2099-12-31"));
        return path;
    }

    public static Map<String,Object> decision(String validUntil) {
        return Map.of("revision", 1, "evidenceOk", true, "imageOk", true, "level", 2, "issuer", "Demo",
                "validUntil", validUntil, "feedback", "");
    }

    public static Map<String,Object> proof(long sequence, String action, String reason) {
        return Map.of("revision", 1, "expectedSequence", sequence, "action", action, "reason", reason);
    }
}
