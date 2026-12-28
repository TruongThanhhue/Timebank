package vn.edu.timebank.matching;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.timebank.TimeBankApplication;
import vn.edu.timebank.support.TestApi;
import vn.edu.timebank.matching.application.port.in.MatchUseCase;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Chỉ chạy với DB tạm của tools/identity.ps1, migration V38 và quyền tb_backend.
 * Các lớp thử dùng chung database: mỗi bài dùng một kỹ năng riêng và chỉ xét những tin, những người do chính nó tạo.
 */
@EnabledIfSystemProperty(named = "timebank.test.identity", matches = "true")
class MatchHttpTest {
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static ServletWebServerApplicationContext app;
    private static JdbcTemplate db;
    private static String base;
    private record User(UUID id, String jwt, String email) {}

    @BeforeAll static void start() {
        assertEquals("tb_app_test", System.getenv("BUSINESS_DB_USER"));
        assertTrue(System.getenv("BUSINESS_DB_URL").startsWith("jdbc:postgresql://127.0.0.1:"));
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(TimeBankApplication.class)
                .run("--server.port=0", "--logging.level.root=WARN", "--spring.main.banner-mode=off");
        base = "http://127.0.0.1:" + app.getWebServer().getPort() + "/api/v1/";
        db = app.getBean("businessJdbc", JdbcTemplate.class);
    }
    @AfterAll static void stop() { if (app != null) app.close(); }

    private static HttpResponse<String> call(String method, String route, User user, Object body) throws Exception {
        var req = HttpRequest.newBuilder(URI.create(base + route)).timeout(Duration.ofSeconds(20));
        if (user != null) req.header("Authorization", "Bearer " + user.jwt());
        if (body != null) req.header("Content-Type", "application/json");
        return HTTP.send(req.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))).build(), HttpResponse.BodyHandlers.ofString());
    }
    private static JsonNode expect(int status, String method, String route, User user, Object body) throws Exception {
        var res = call(method, route, user, body);
        assertEquals(status, res.statusCode(), method + " " + route + " " + res.body());
        return res.body().isEmpty() ? null : JSON.readTree(res.body());
    }
    private static JsonNode get(User user, String route) throws Exception { return expect(200, "GET", route, user, null); }

    private static User person(String skill, int level) throws Exception {
        var login = Map.of("email", "f02-" + UUID.randomUUID() + "@example.test", "password", "TimeBank123!");
        var id = UUID.fromString(expect(201, "POST", "auth/register", null, login).get("memberId").asText());
        var user = new User(id, expect(200, "POST", "auth/login", null, login).get("accessToken").asText(), login.get("email"));
        TestApi.welcome(app, id.toString()); // có 50 coin để đăng tin
        if (skill != null) expect(200, "POST", "profile/me/skills", user, Map.of("skillCode", skill, "level", level));
        return user;
    }
    private static User open(User user) throws Exception {
        expect(204, "PUT", "matching/open-to-work", user, Map.of("open", true));
        return user;
    }
    private static String job(User owner, String title, String skill, int level, int slots) throws Exception {
        return expect(201, "POST", "jobs", owner, Map.of("title", title, "description", "Cần hỗ trợ", "skillCode", skill,
                "workMode", "ONLINE", "requiredLevel", level, "price", 30, "maxApplicants", slots,
                "deadline", Instant.now().plusSeconds(86400).toString())).get("id").asText();
    }
    private static JsonNode apply(int status, User worker, String job) throws Exception {
        return expect(status, "POST", "jobs/" + job + "/applications", worker, Map.of("revision", 0, "message", "Tôi làm được"));
    }
    /** Các mã trong mine có mặt trong danh sách, theo đúng thứ tự máy chủ trả về. */
    private static List<String> among(JsonNode list, String... mine) {
        var ids = new ArrayList<String>();
        list.forEach(x -> ids.add(x.get("id").asText()));
        ids.retainAll(List.of(mine));
        return ids;
    }
    private static JsonNode card(JsonNode list, String id) {
        for (var x : list) if (x.get("id").asText().equals(id)) return x;
        throw new AssertionError("không thấy " + id);
    }
    private static JsonNode find(User user, String keyword) throws Exception {
        return get(user, "matching/jobs?keyword=" + URLEncoder.encode(keyword, StandardCharsets.UTF_8));
    }

    /** Trước F02, /me/matches gợi ý cả năm tin đầu, bốn tin trong đó nộp đơn là bị từ chối. */
    @Test void everySuggestedJobAcceptsMyApplication() throws Exception {
        var boss = person(null, 0); var rival = person("guitar", 5); var me = person("guitar", 4);
        String good = job(boss, "Dạy đệm hát", "guitar", 0, 5), filled = job(boss, "Đệm đàn", "guitar", 0, 5),
                full = job(boss, "Lên dây đàn", "guitar", 0, 1), applied = job(boss, "Tập hợp âm", "guitar", 0, 5);
        String expert = job(boss, "Biểu diễn chuyên nghiệp", "guitar", 2, 5);  // cần chứng thực mà tôi chưa có
        String own = job(me, "Tin của chính tôi", "guitar", 0, 5), other = job(boss, "Việc khác kỹ năng", "ielts", 0, 5);
        String[] all = {good, filled, full, applied, expert, own, other};
        expect(200, "POST", "job-applications/" + apply(201, rival, filled).get("id").asText() + "/accept", boss, null);
        apply(201, rival, full);
        apply(201, me, applied);

        assertEquals(List.of(good), among(get(me, "matching/jobs"), all));
        apply(201, me, good);
        assertEquals(List.of(), among(get(me, "matching/jobs"), all));  // nộp rồi thì không gợi ý nữa
        expect(401, "GET", "matching/jobs", null, null);
    }

    @Test void workersAppearOnlyAfterOptingIn() throws Exception {
        var boss = person(null, 0); var worker = person("photography", 3); var stranger = person("photography", 5);
        String job = job(boss, "Chụp ảnh kỷ yếu", "photography", 0, 5), list = "matching/jobs/" + job + "/workers";
        String him = worker.id().toString(), her = stranger.id().toString();
        assertFalse(get(worker, "matching/open-to-work").get("open").asBoolean());
        assertEquals(List.of(), among(get(boss, list), him, her));
        open(worker);
        var found = get(boss, list);
        assertEquals(List.of(him), among(found, him, her));
        // Không lộ email, không lộ giờ rảnh cụ thể: chỉ có hay không.
        assertFalse(found.toString().contains("@"));
        assertTrue(card(found, him).get("bothFree").isBoolean());
        // Chỉ chủ tin được xem.
        expect(403, "GET", list, stranger, null);
        expect(403, "POST", list + "/" + him + "/invite", stranger, null);
        expect(404, "GET", "matching/jobs/" + UUID.randomUUID() + "/workers", boss, null);
        // Tắt là biến mất ngay, kể cả khi chủ tin còn mở danh sách cũ.
        expect(204, "PUT", "matching/open-to-work", worker, Map.of("open", false));
        assertEquals(List.of(), among(get(boss, list), him, her));
        assertEquals("NOT_INVITABLE", expect(409, "POST", list + "/" + him + "/invite", boss, null).get("code").asText());
        expect(409, "POST", list + "/" + her + "/invite", boss, null);  // chưa bật thì biết mã cũng không mời được
    }

    @Test void invitationIsDeliveredOnceAndPinnedFirst() throws Exception {
        var boss = person(null, 0); var friend = person("video", 1); var worker = open(person("video", 2));
        expect(200, "PUT", "profile/me", worker, Map.of("displayName", "Thợ dựng phim", "bio", "", "preferredMode", "ONLINE"));
        String invited = job(boss, "Dựng video lễ hội", "video", 0, 5), better = job(friend, "Cắt ghép video", "video", 0, 5);
        var free = Instant.now().plusSeconds(86400).truncatedTo(ChronoUnit.MINUTES);
        for (var both : List.of(friend, worker)) expect(201, "POST", "scheduling/availability", both,
                Map.of("startsAt", free.toString(), "endsAt", free.plusSeconds(7200).toString(), "busy", false));
        assertEquals(List.of(better, invited), among(get(worker, "matching/jobs"), better, invited)); // cùng rảnh nên đứng trước

        String invite = "matching/jobs/" + invited + "/workers/" + worker.id() + "/invite";
        expect(204, "POST", invite, boss, null);
        expect(409, "POST", invite, boss, null);
        var mine = get(worker, "matching/jobs");
        assertEquals(List.of(invited, better), among(mine, better, invited)); // được mời thì ghim lên đầu dù điểm thấp hơn
        assertTrue(card(mine, invited).get("invited").asBoolean());
        assertTrue(card(mine, invited).get("score").asInt() < card(mine, better).get("score").asInt());
        var notes = get(worker, "me/notifications").toString();
        assertEquals(2, notes.split("Dựng video lễ hội", -1).length, "đúng một thông báo");
        assertTrue(card(get(boss, "matching/jobs/" + invited + "/workers"), worker.id().toString()).get("invited").asBoolean());
    }

    @Test void tenInvitesPerJobEvenInParallel() throws Exception {
        var boss = person(null, 0);
        String job = job(boss, "Viết thư xin việc", "cv", 0, 5);
        var calls = new ArrayList<Callable<Integer>>();
        for (int i = 0; i < 13; i++) {
            var worker = open(person("cv", 3));
            calls.add(() -> call("POST", "matching/jobs/" + job + "/workers/" + worker.id() + "/invite", boss, null).statusCode());
        }
        try (var pool = Executors.newFixedThreadPool(13)) {
            var codes = new ArrayList<Integer>();
            for (var done : pool.invokeAll(calls)) codes.add(done.get());
            assertEquals(10, codes.stream().filter(c -> c == 204).count(), codes.toString());
            assertEquals(3, codes.stream().filter(c -> c == 429).count(), codes.toString());
        }
        assertEquals(10, db.queryForObject("SELECT count(*) FROM tb.job_invite WHERE job_id=?::uuid", Integer.class, job));
    }

    @Test void keywordForgivesTyposOrderAndMissingMarks() throws Exception {
        var boss = person(null, 0); var me = person("guitar", 1);
        String flute = job(boss, "Hướng dẫn thổi sáo trúc", "math", 0, 5);
        assertEquals(List.of(), among(find(me, ""), flute));    // không gõ gì thì chỉ thấy tin đúng kỹ năng của mình
        for (String q : List.of("thổi sáo trúc", "thoi sao truc", "trúc sáo", "thoi sao turc", "thoisao truc", "sáo trúc\0"))
            assertEquals(List.of(flute), among(find(me, q), flute), q);
        for (String q : List.of("' OR 1=1 --", "%", "nấu ăn")) assertEquals(0, find(me, q).size(), q);
        expect(400, "GET", "matching/jobs?keyword=" + "a".repeat(101), me, null);
    }

    @Test void betterEvidenceRanksHigherAndEmployerNameFollowsTheirChoice() throws Exception {
        var boss = person(null, 0);
        expect(200, "PUT", "profile/me", boss, Map.of("displayName", "Chủ Lan", "bio", "", "preferredMode", "EITHER"));
        String job = job(boss, "Luyện viết IELTS", "english", 0, 5);
        var weak = open(person("english", 1)); var strong = open(person("english", 5)); var fan = open(person("english", 5));
        expect(200, "PUT", "profile/me/preferences", fan, Map.of("preferredSkill", "english", "showEmployer", false));
        String a = fan.id().toString(), b = strong.id().toString(), c = weak.id().toString();
        var list = get(boss, "matching/jobs/" + job + "/workers");
        assertEquals(List.of(a, b, c), among(list, c, b, a));
        assertEquals(List.of(47, 42, 22), List.of(card(list, a).get("score").asInt(), card(list, b).get("score").asInt(),
                card(list, c).get("score").asInt()));

        assertTrue(card(find(weak, "Luyện viết IELTS"), job).get("employerName").isNull());
        expect(200, "PUT", "profile/me/preferences", boss, Map.of("preferredSkill", "english", "showEmployer", true));
        assertEquals("Chủ Lan", card(find(weak, "Luyện viết IELTS"), job).get("employerName").asText());
    }

    // Dữ liệu lớn: nạp bằng SQL, gọi thẳng bean thật trong cùng giao dịch rồi hoàn tác. Nhanh và không lẫn vào bài thử khác.

    private static void sandbox(Consumer<MatchUseCase> test) {
        new TransactionTemplate(app.getBean("businessTx", PlatformTransactionManager.class)).executeWithoutResult(tx -> {
            tx.setRollbackOnly();
            test.accept(app.getBean(MatchUseCase.class));
        });
    }
    private static List<UUID> insert(int n, Consumer<String> sql) {
        var ids = Stream.generate(UUID::randomUUID).limit(n).toList();
        sql.accept("{" + String.join(",", ids.stream().map(UUID::toString).toList()) + "}");
        return ids;
    }
    private static List<UUID> people(int n, String skill, int level) {
        return insert(n, ids -> {
            db.update("INSERT INTO tb.member(id) SELECT unnest(?::uuid[])", ids);
            db.update("INSERT INTO tb.account(id,email,password_hash) SELECT i,i||'@rank.test','x' FROM unnest(?::uuid[]) i", ids);
            db.update("INSERT INTO tb.member_profile(member_id,display_name) SELECT i,'Người thử' FROM unnest(?::uuid[]) i", ids);
            db.update("INSERT INTO tb.member_skill(member_id,skill_code,self_declared_level) SELECT i,?,? FROM unnest(?::uuid[]) i", skill, level, ids);
            db.update("UPDATE tb.member_profile SET open_to_work=true, preferred_mode='ONLINE' WHERE member_id=ANY(?::uuid[])", ids);
        });
    }
    private static List<UUID> jobs(UUID owner, int n, String title, String skill, String mode) {
        return insert(n, ids -> db.update("INSERT INTO tb.job(id,employer_id,title,description,skill_code,work_mode,required_level,"
                + "price,max_applicants,deadline) SELECT i,?,?,'Cần hỗ trợ',?,?,0,30,5,now()+interval '1 day' FROM unnest(?::uuid[]) i",
                owner, title, skill, mode, ids));
    }
    private static List<Object> ids(List<Map<String, Object>> list) { return list.stream().map(x -> x.get("id")).toList(); }

    /** 500 tin, 10 tin tốt nhất rải từ cũ tới mới. Trước đây SQL chỉ lấy 200 tin mới nhất rồi mới chấm nên mất 6 tin. */
    @Test void everyValidJobIsScoredAndNoInviteIsCutOff() {
        sandbox(match -> {
            UUID boss = people(1, "design", 1).getFirst(), me = people(1, "design", 5).getFirst();
            var best = new ArrayList<UUID>();
            var rest = new ArrayList<UUID>();
            for (int i = 0; i < 10; i++) {
                best.addAll(jobs(boss, 1, "Dựng phim", "design", "ONLINE"));
                rest.addAll(jobs(boss, 49, "Dựng phim", "design", "OFFLINE"));
            }
            var top = match.jobs(me, "");
            assertEquals(20, top.size());
            assertEquals(best.reversed(), ids(top).subList(0, 10));     // bằng điểm thì tin mới hơn đứng trước
            assertEquals(rest.reversed().subList(0, 10), ids(top).subList(10, 20));
            assertEquals(List.of(42, 37), List.of(top.get(9).get("score"), top.get(10).get("score")));

            UUID old = jobs(boss, 1, "Tin được mời", "design", "OFFLINE").getFirst();
            match.invite(boss, old, me);
            jobs(boss, 250, "Tin mới hơn", "design", "ONLINE");
            assertEquals(old, ids(match.jobs(me, "")).getFirst());      // 250 tin mới và điểm cao hơn cũng không đẩy được
            assertEquals(20, match.jobs(me, "").size());

            var more = jobs(boss, 24, "Tin được mời thêm", "design", "OFFLINE");
            for (UUID job : more) match.invite(boss, job, me);
            var all = match.jobs(me, "");                               // 25 lời mời thì hiện đủ 25
            assertEquals(25, all.size());
            assertTrue(all.stream().allMatch(x -> (boolean) x.get("invited")));
            db.update("DELETE FROM tb.member_skill WHERE member_id=?", me);
            assertEquals(Set.copyOf(ids(all)), Set.copyOf(ids(match.jobs(me, "")))); // bỏ kỹ năng khỏi hồ sơ thì lời mời vẫn còn
        });
    }

    /** Người hợp nhất chỉ tự khai 4/5 nhưng có giờ rảnh chung. Trước đây 200 người khai 5/5 là đủ đẩy họ ra ngoài. */
    @Test void bestWorkerIsFoundAmongHundredsAndTiesAreFair() {
        sandbox(match -> {
            UUID boss = people(1, "web-design", 1).getFirst(), best = people(1, "web-design", 4).getFirst();
            people(300, "web-design", 5);
            for (UUID both : List.of(boss, best)) db.update("INSERT INTO tb.availability(member_id,starts_at,ends_at) "
                    + "VALUES(?,now()+interval '1 day',now()+interval '1 day 2 hours')", both);
            var jobs = jobs(boss, 2, "Chụp ảnh sự kiện", "web-design", "ONLINE");
            var first = match.workers(boss, jobs.get(0));
            assertEquals(20, first.size());
            assertEquals(best, first.getFirst().get("id"));
            assertEquals(List.of(57, 42), List.of(first.get(0).get("score"), first.get(1).get("score")));
            // Bằng điểm: gọi lại vẫn đúng thứ tự đó, còn tin khác thì nhường chỗ cho người khác.
            assertEquals(ids(first), ids(match.workers(boss, jobs.get(0))));
            assertNotEquals(Set.copyOf(ids(first)), Set.copyOf(ids(match.workers(boss, jobs.get(1)))));
        });
    }

    /** Tin trùng khít câu gõ sai nhưng tôi không nộp được thì không được che mất tin gần giống. */
    @Test void jobsICannotTakeNeverHideNearMatches() {
        sandbox(match -> {
            UUID boss = people(1, "design", 1).getFirst(), me = people(1, "design", 1).getFirst();
            UUID flute = jobs(boss, 1, "Hướng dẫn thổi sáo trúc", "design", "ONLINE").getFirst();
            assertTrue(ids(match.jobs(me, "thoi sao turc")).contains(flute));
            jobs(me, 1, "Hướng dẫn thổi sáo turc", "design", "ONLINE");
            UUID closed = jobs(boss, 1, "Hướng dẫn thổi sáo turc", "design", "ONLINE").getFirst();
            db.update("UPDATE tb.job SET open=false WHERE id=?", closed);
            assertTrue(ids(match.jobs(me, "thoi sao turc")).contains(flute));
        });
    }
}
