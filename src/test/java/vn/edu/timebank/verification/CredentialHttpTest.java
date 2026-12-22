package vn.edu.timebank.verification;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.timebank.TimeBankApplication;

import static java.net.http.HttpRequest.BodyPublishers.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "timebank.test.identity", matches = "true")
class CredentialHttpTest {
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static ServletWebServerApplicationContext app;
    private static JdbcTemplate db;
    private static String base, owner, other, admin;

    @BeforeAll static void start() throws Exception {
        assertEquals("tb_app_test", System.getenv("BUSINESS_DB_USER"));
        assertTrue(System.getenv("BUSINESS_DB_URL").startsWith("jdbc:postgresql://127.0.0.1:"));
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(TimeBankApplication.class)
                .run("--server.port=0", "--logging.level.root=WARN", "--spring.main.banner-mode=off");
        base = "http://127.0.0.1:" + app.getWebServer().getPort() + "/api/v1/";
        db = app.getBean("businessJdbc", JdbcTemplate.class);
        owner = account("files-a@example.test", true);
        other = account("files-b@example.test", true);
        admin = account("admin1@example.test", false);
    }

    @AfterAll static void stop() { if (app != null) app.close(); }

    private static String account(String email, boolean create) throws Exception {
        String json = JSON.writeValueAsString(Map.of("email", email, "password", "TrangThai123"));
        if (create) send(request("auth/register", null).header("Content-Type","application/json").POST(ofString(json)), 201);
        return JSON.readTree(send(request("auth/login", null).header("Content-Type","application/json")
                .POST(ofString(json)), 200).body()).get("accessToken").asText();
    }

    private static HttpRequest.Builder request(String path, String jwt) {
        var builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(java.time.Duration.ofSeconds(25));
        return jwt == null ? builder : builder.header("Authorization", "Bearer " + jwt);
    }

    private static HttpResponse<byte[]> send(HttpRequest.Builder builder, int expected) throws Exception {
        var result = HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(expected, result.statusCode(), result.uri().getPath());
        return result;
    }

    private static JsonNode get(String path, String jwt) throws Exception {
        return JSON.readTree(send(request(path, jwt), 200).body());
    }

    private static String field(String key, String value) {
        return "--TbForm\r\nContent-Disposition: form-data; name=\"" + key + "\"\r\n\r\n" + value + "\r\n";
    }

    private static HttpRequest.Builder upload(String path, String jwt, byte[] file, String filename, String type,
                                              String skill, int level) {
        return upload(path, jwt, file, filename, type, skill, level, "Chứng chỉ thử");
    }

    private static HttpRequest.Builder upload(String path, String jwt, byte[] file, String filename, String type,
                                              String skill, int level, String title) {
        String fields = field("title", title) + field("skillCode", skill) + field("level", ""+level)
                + field("ownerId", UUID.randomUUID().toString())
                + "--TbForm\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + filename
                + "\"\r\nContent-Type: " + type + "\r\n\r\n";
        return request(path, jwt).header("Content-Type", "multipart/form-data; boundary=TbForm")
                .POST(concat(ofString(fields), ofByteArray(file), ofString("\r\n--TbForm--\r\n")));
    }

    @Test void onlyOwnerAndAdminSeeTheDocument() throws Exception {
        var pdf = FileProtectionTest.pdf(2);
        var item = JSON.readTree(send(upload("credentials", owner, pdf, "private.pdf","application/pdf","java",2), 201).body());
        assertEquals("PRIVATE", item.get("status").asText());
        assertEquals("Chứng chỉ thử", item.get("title").asText());
        assertEquals(2, item.get("pages").asInt());
        assertEquals(get("profile/me", owner).get("memberId"), item.get("ownerId"));
        assertFalse(item.toString().contains("private.pdf"));
        assertFalse(item.has("sha256"));
        String id = item.get("id").asText();
        String url = "credentials/" + id;
        assertNotEquals(0, get("credentials/me",owner).get("items").size());
        assertEquals(0, get("credentials/me",other).get("items").size());
        assertTrue(get("admin/credentials",admin).toString().contains(id));
        send(request("admin/credentials", owner), 403);
        send(request("admin/credentials", null), 401);
        for (String suffix : new String[]{"", "/original", "/preview"}) {
            send(request(url + suffix, other), 404);
            send(request(url + suffix, null), 401);
        }
        for (String actor : new String[]{owner, admin}) {
            assertEquals(item, get(url, actor));
            var response = send(request(url + "/original", actor), 200);
            assertArrayEquals(pdf, response.body());
            assertTrue(response.headers().firstValue("Cache-Control").orElseThrow().contains("no-store"));
            assertTrue(response.headers().firstValue("Content-Disposition").orElseThrow().startsWith("attachment"));
            assertEquals("image/png", send(request(url + "/preview?page=2", actor), 200)
                    .headers().firstValue("Content-Type").orElseThrow());
        }
        send(request(url + "/preview?page=3", owner), 400);
        assertTrue(db.queryForObject("""
                SELECT ciphertext <> ? AND sha256 = sha256(?) FROM tb.credential_file WHERE document_id=?
                """, Boolean.class, pdf, pdf, UUID.fromString(id)));
        assertFalse(get("profiles/" + item.get("ownerId").asText(), other).toString().contains(id));
    }

    @Test void jpegPreviewDoesNotPersistAndPaginationIsStable() throws Exception {
        var buffer = new ByteArrayOutputStream();
        try (var out = new MemoryCacheImageOutputStream(buffer)) {
            ImageIO.write(new BufferedImage(40, 20, BufferedImage.TYPE_INT_RGB), "jpg", out);
        }
        var jpeg = buffer.toByteArray();
        var before = get("credentials/me", owner);
        send(upload("credentials/preview", owner, jpeg, "a.jpeg","image/jpeg","java",1), 200);
        assertEquals(before, get("credentials/me", owner));
        for (int i = 0; i < 2; i++) {
            send(upload("credentials", owner, jpeg, "a.jpg","image/jpeg","java",1), 201);
        }
        var first = get("credentials/me?size=1",owner);
        assertTrue(first.get("hasNext").asBoolean());
        assertNotEquals(first.at("/items/0/id"), get("credentials/me?page=1&size=1",owner).at("/items/0/id"));
        send(request("credentials/me?page=2147483647&size=50", owner), 400);
    }

    @Test void auditFailureRollsBackDocumentAndFile() throws Exception {
        Integer count = db.queryForObject("SELECT count(*) FROM tb.credential_file", Integer.class);
        var response = send(upload("credentials", owner, FileProtectionTest.pdf(1), "test.pdf",
                "application/pdf", "java", 2, "TEST_AUDIT_ROLLBACK"), 500);
        assertEquals("INTERNAL_ERROR", JSON.readTree(response.body()).get("code").asText());
        assertEquals(count, db.queryForObject("SELECT count(*) FROM tb.credential_file", Integer.class));
        assertEquals(0, db.queryForObject("SELECT count(*) FROM tb.credential_document WHERE title='TEST_AUDIT_ROLLBACK'",
                Integer.class));
    }

    @Test void invalidUploadsLeaveNoDocument() throws Exception {
        var pdf = FileProtectionTest.pdf(1);
        var before = get("credentials/me", owner);
        send(upload("credentials", null, pdf, "test.pdf","application/pdf","java",1), 401);
        send(upload("credentials", owner, pdf, "test.png","image/png","java",1), 400);
        send(upload("credentials", owner, pdf, "test.pdf","application/pdf","java",4), 400);
        send(upload("credentials", owner, pdf, "test.pdf","application/pdf","unknown-skill",1), 400);
        send(upload("credentials", owner, new byte[5242881], "test.pdf","application/pdf","java",1), 413);
        assertEquals(before, get("credentials/me", owner));
    }
}
