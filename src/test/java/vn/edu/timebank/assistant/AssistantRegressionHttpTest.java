package vn.edu.timebank.assistant;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import vn.edu.timebank.TimeBankApplication;
import vn.edu.timebank.support.TestApi;
import static org.junit.jupiter.api.Assertions.*;

/** Lỗi cũ chỉ thấy khi có từ điển và tin thật trong PostgreSQL. Mã F10-xx theo báo cáo kiểm thử 28/12/2026. */
@EnabledIfSystemProperty(named = "timebank.test.identity", matches = "true")
class AssistantRegressionHttpTest {
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static ServletWebServerApplicationContext app;
    private static String base;

    @BeforeAll static void start() {
        assertEquals("tb_app_test", System.getenv("BUSINESS_DB_USER"));
        assertTrue(System.getenv("BUSINESS_DB_URL").startsWith("jdbc:postgresql://127.0.0.1:"));
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(TimeBankApplication.class).run("--server.port=0",
                "--logging.level.root=ERROR", "--spring.main.banner-mode=off", "--timebank.ai.enabled=false");
        base = "http://127.0.0.1:" + app.getWebServer().getPort() + "/api/v1/";
    }
    @AfterAll static void stop() { if (app != null) app.close(); }

    private static HttpResponse<String> send(String method, String route, String jwt, Object body) throws Exception {
        var req = HttpRequest.newBuilder(URI.create(base + route)).timeout(Duration.ofSeconds(20)).header("Content-Type", "application/json");
        if (jwt != null) req.header("Authorization", "Bearer " + jwt);
        return HTTP.send(req.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(FakeAiServer.JSON.writeValueAsString(body))).build(), HttpResponse.BodyHandlers.ofString());
    }
    private static JsonNode expect(int status, String method, String route, String jwt, Object body) throws Exception {
        var res = send(method, route, jwt, body);
        assertEquals(status, res.statusCode(), method + " " + route + " " + res.body());
        return res.body().isEmpty() ? null : FakeAiServer.JSON.readTree(res.body());
    }
    private static String member() throws Exception {
        var login = Map.of("email", "f10old-" + UUID.randomUUID() + "@example.test", "password", "TimeBank123!");
        TestApi.welcome(app, expect(201, "POST", "auth/register", null, login).get("memberId").asText()); // có 50 coin để đăng tin
        return expect(200, "POST", "auth/login", null, login).get("accessToken").asText();
    }
    private static String job(String owner, String title, String skill) throws Exception {
        return expect(201, "POST", "jobs", owner, Map.of("title", title, "description", "Mô tả công việc", "skillCode", skill, "workMode", "ONLINE",
                "requiredLevel", 0, "price", 30, "maxApplicants", 5, "deadline", Instant.now().plus(Duration.ofDays(5)).toString())).get("id").asText();
    }
    private static boolean finds(String worker, String question, String job) throws Exception {
        return expect(200, "POST", "assistant", worker, Map.of("question", question)).get("cards").findValuesAsText("id").contains(job);
    }

    /** F10-05. Từ điển chỉ học từ hướng dẫn và 12 kỹ năng, nên "flutter" bị sửa thành "letter" và tin có thật không ra. */
    @ParameterizedTest @CsvSource({"Dạy Flutter cho người mới,Flutter", "Lập trình Android bằng Kotlin,Android", "Dựng Docker cho đồ án,Docker",
            "Viết bài marketing cho quán,marketing", "Dạy piano căn bản,piano"})
    void f10_05_wordsInAJobTitleAreNotTypos(String title, String word) throws Exception {
        String job = job(member(), title + " " + System.nanoTime(), "web-design");
        assertTrue(expect(200, "GET", "jobs?q=" + word, member(), null).toString().contains(job), "ô tìm kiếm của F12 phải thấy tin này");
        assertTrue(finds(member(), "tìm việc " + word, job), "trợ lý không thấy: " + title);
    }

    /** F10-09. Ca dự kiến đã qua mà tin còn hạn: tin vẫn OPEN trong Việc làm nhưng biến mất khỏi trợ lý, kể cả khi không lọc giờ. */
    @Test void f10_09_aPastShiftDoesNotHideAnOpenJob() throws Exception {
        String owner = member(), worker = member(), job = job(owner, "Kèm Java " + System.nanoTime(), "java");
        String question = "tìm việc java kèm";
        assertTrue(finds(worker, question, job));
        var start = Instant.now().plusSeconds(2);
        expect(204, "PUT", "assistant/jobs/" + job + "/slot", owner, Map.of("start", start.toString(), "end", start.plusSeconds(1).toString()));
        Thread.sleep(Math.max(0, Duration.between(Instant.now(), start).toMillis()) + 300);
        assertEquals("OPEN", expect(200, "GET", "jobs/" + job, worker, null).get("state").asText());
        assertTrue(finds(worker, question, job), "tin đang tuyển phải hiện khi không lọc theo giờ");
    }

    /** F10-18. Mốc giờ ngoài khả năng của PostgreSQL phải là 400, không phải 500. */
    @Test void f10_18_impossibleDatesAreABadRequest() throws Exception {
        String owner = member(), job = job(owner, "Kèm Java " + System.nanoTime(), "java");
        assertEquals(400, send("PUT", "assistant/jobs/" + job + "/slot", owner,
                Map.of("start", "+1000000000-12-31T00:00:00Z", "end", "+1000000000-12-31T01:00:00Z")).statusCode());
    }
}
