package vn.edu.timebank.trust;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.edu.timebank.support.TestApi;
import vn.edu.timebank.support.TestApi.User;

import static org.junit.jupiter.api.Assertions.*;

/** F07 qua HTTP thật và PostgreSQL tạm của tools/identity.ps1. Hợp đồng đã giải ngân do tb.test_finished tạo sẵn. */
@EnabledIfSystemProperty(named = "timebank.test.identity", matches = "true")
class RatingHttpTest {
    private static final String OK = "Làm việc đúng hẹn";
    private static TestApi api;
    private static User admin;

    @BeforeAll static void start() throws Exception {
        api = new TestApi();
        admin = api.login("admin1@example.test", TestApi.PASSWORD);
    }
    @AfterAll static void stop() { if (api != null) api.close(); }

    private static String finished(User boss, User worker, int daysAgo) {
        return api.db.queryForObject("SELECT tb.test_finished(?::uuid,?::uuid,?)", String.class, boss.id(), worker.id(), daysAgo);
    }
    private static String path(String contract) { return "contracts/" + contract + "/rating"; }
    private static Map<String, Object> body(int stars, String comment, String... tags) {
        return Map.of("stars", stars, "tags", List.of(tags), "comment", comment);
    }
    private static void rate(String contract, User me, int stars) throws Exception {
        api.expect(204, "POST", path(contract), me, body(stars, OK));
    }
    private static void refuse(String code, String contract, User me) throws Exception {
        api.refuse(409, code, "POST", path(contract), me, body(5, OK));
    }
    /** Điểm uy tín dạng "số người đánh giá x số sao", rỗng là chưa có. Ai đăng nhập cũng xem được. */
    private static String score(User who, String role) throws Exception {
        for (var r : api.get("members/" + who.id() + "/reputation", admin))
            if (r.get("role").asText().equals(role)) return r.get("ratings").asInt() + "x" + r.get("stars").asDouble();
        return "";
    }
    private static JsonNode about(User who) throws Exception { return api.get("members/" + who.id() + "/ratings", admin); }
    private static JsonNode only(JsonNode list) {
        assertEquals(1, list.size(), list.toString());
        return list.get(0);
    }
    private static Set<String> fields(JsonNode row) {
        var names = new HashSet<String>();
        row.fieldNames().forEachRemaining(names::add);
        return names;
    }
    private static List<Integer> together(List<Callable<Integer>> work) throws Exception {
        try (var pool = Executors.newFixedThreadPool(work.size())) {
            var result = new ArrayList<Integer>();
            for (var done : pool.invokeAll(work)) result.add(done.get());
            return result;
        }
    }

    @Test void rate_byOneSide_staysSecretUntilThePartnerHasRatedToo() throws Exception {
        var boss = api.register("f07");
        var worker = api.register("f07");
        String contract = finished(boss, worker, 0);
        assertEquals("WORKER", only(api.get("me/ratings/waiting", boss)).get("role").asText());
        assertFalse(only(api.get("me/ratings/waiting", worker)).get("answered").asBoolean());

        api.expect(204, "POST", path(contract), boss, body(5, "Code <b>gọn</b> & đúng hạn", "Nhiệt tình", "Đúng giờ", "Nhiệt tình"));
        assertEquals(0, api.get("me/ratings/waiting", boss).size());
        var mine = only(api.get("me/ratings/sent", boss));
        assertEquals("Đúng giờ, Nhiệt tình", mine.get("tags").asText());
        assertFalse(mine.get("visible").asBoolean());

        // Người được đánh giá chỉ biết là đã có đánh giá. Số sao và nhận xét không lộ ở đâu cả.
        var waiting = only(api.get("me/ratings/waiting", worker));
        assertTrue(waiting.get("answered").asBoolean());
        assertEquals(Set.of("contractId", "title", "partnerName", "role", "due", "answered"), fields(waiting));
        assertEquals("", score(worker, "WORKER"));
        assertEquals(0, about(worker).size());
        assertEquals(0, api.get("me/ratings/received", worker).size());
        String notes = api.get("me/notifications", worker).toString();
        assertTrue(notes.contains("Đối tác đã đánh giá bạn ở việc"), notes);
        assertFalse(notes.contains("5 sao") || notes.contains("gọn"), notes);

        rate(contract, worker, 2);
        assertEquals("1x5.0", score(worker, "WORKER"));
        assertEquals("1x2.0", score(boss, "EMPLOYER"));
        assertEquals("", score(boss, "WORKER"));
        assertTrue(only(api.get("me/ratings/sent", boss)).get("visible").asBoolean());
        assertEquals("Việc của F07", only(api.get("me/ratings/received", worker)).get("title").asText());
        // Người ngoài không biết ai viết và viết về việc nào: chủ tin được chọn không hiện tên (F09).
        var shown = only(about(worker));
        assertEquals("Code <b>gọn</b> & đúng hạn", shown.get("comment").asText());
        assertEquals(Set.of("id", "role", "stars", "tags", "comment", "hidden", "createdAt", "skill"), fields(shown));
    }

    @Test void rate_byAnOutsiderOrBeforeTheEnd_isRefused() throws Exception {
        var boss = api.register("f07");
        var worker = api.register("f07");
        var stranger = api.register("f07");
        String done = finished(boss, worker, 0);
        String submitted = api.db.queryForObject("SELECT tb.test_finished(?::uuid,?::uuid,NULL)", String.class, stranger.id(), worker.id());
        refuse("RATING_NOT_ALLOWED", done, stranger);
        refuse("RATING_NOT_ALLOWED", submitted, worker);
        refuse("RATING_NOT_ALLOWED", UUID.randomUUID().toString(), boss);
        api.expect(401, "POST", path(done), null, body(5, OK));
        api.expect(401, "GET", "members/" + worker.id() + "/ratings", null, null);
        api.expect(400, "POST", path("abc"), boss, body(5, OK));
        assertEquals(0, api.get("me/ratings/sent", stranger).size());
    }

    @Test void rate_atTheSameMoment_countsOncePerSide() throws Exception {
        var boss = api.register("f07");
        var worker = api.register("f07");
        String contract = finished(boss, worker, 0);
        var clicks = new ArrayList<Callable<Integer>>();
        for (int i = 0; i < 10; i++) {
            var who = i % 2 == 0 ? boss : worker;
            int stars = 1 + i / 2;
            clicks.add(() -> api.call("POST", path(contract), who, body(stars, OK)).statusCode());
        }
        var codes = together(clicks);
        assertEquals(2, codes.stream().filter(c -> c == 204).count(), codes.toString());
        assertEquals(8, codes.stream().filter(c -> c == 409).count(), codes.toString());
        assertEquals(1, api.get("me/notifications", worker).findValuesAsText("body").stream()
                .filter(text -> text.startsWith("Đối tác đã đánh giá bạn")).count());
        assertEquals(1, about(worker).size());
        assertEquals(1, about(boss).size());
        refuse("ALREADY_RATED", contract, boss);
    }

    @Test void rate_isOpenForFourteenDaysOnly() throws Exception {
        var boss = api.register("f07");
        var worker = api.register("f07");
        String late = finished(boss, worker, 14), inTime = finished(boss, worker, 13);
        assertEquals(inTime, only(api.get("me/ratings/waiting", boss)).get("contractId").asText());
        refuse("RATING_CLOSED", late, boss);
        rate(inTime, boss, 4);
        assertEquals(0, about(worker).size()); // còn một ngày, đối tác chưa đánh giá
    }

    @Test void score_isOneVoicePerPersonAndSeparateForEachRole() throws Exception {
        var a = api.register("f07");
        var b = api.register("f07");
        var c = api.register("f07");
        for (int stars : new int[]{5, 5, 5, 1}) {
            String contract = finished(a, b, 0);
            rate(contract, a, stars);
            rate(contract, b, 5);
        }
        assertEquals("1x1.0", score(b, "WORKER")); // bốn lần của a vẫn là một phiếu, tính lần mới nhất
        String second = finished(c, b, 0);
        rate(second, b, 5);
        rate(second, c, 4);
        assertEquals("2x2.5", score(b, "WORKER"));
        String swapped = finished(b, a, 0); // đổi vai
        rate(swapped, a, 3);
        rate(swapped, b, 4);
        assertEquals("1x3.0", score(b, "EMPLOYER"));
        assertEquals("2x2.5", score(b, "WORKER"));
        assertEquals("1x4.0", score(a, "WORKER"));
        assertEquals(6, about(b).size()); // nhận xét thì vẫn hiện đủ
    }

    @Test void rate_withABadBody_isRefusedAndNothingIsSaved() throws Exception {
        var boss = api.register("f07");
        String contract = finished(boss, api.register("f07"), 0);
        for (String json : List.of("{}", "{\"stars\":5}", "null", "[]", "{\"stars\":",
                "{\"stars\":0,\"tags\":[],\"comment\":\"Làm việc đúng hẹn\"}",
                "{\"stars\":6,\"tags\":[],\"comment\":\"Làm việc đúng hẹn\"}",
                "{\"stars\":4.5,\"tags\":[],\"comment\":\"Làm việc đúng hẹn\"}",
                "{\"stars\":null,\"tags\":[],\"comment\":\"Làm việc đúng hẹn\"}",
                "{\"stars\":99999999999,\"tags\":[],\"comment\":\"Làm việc đúng hẹn\"}",
                "{\"stars\":5,\"tags\":[null],\"comment\":\"Làm việc đúng hẹn\"}",
                "{\"stars\":5,\"tags\":\"Đúng giờ\",\"comment\":\"Làm việc đúng hẹn\"}",
                "{\"stars\":5,\"tags\":[\"Rẻ\"],\"comment\":\"Làm việc đúng hẹn\"}",
                "{\"stars\":5,\"tags\":[],\"comment\":\"ngắn\"}",
                "{\"stars\":5,\"tags\":[],\"comment\":null}",
                "{\"stars\":5,\"tags\":[],\"comment\":\"Làm việc \\u0000 đúng hẹn\"}",
                "{\"stars\":5,\"tags\":[],\"comment\":\"Làm việc đúng hẹn\",\"rateeId\":\"x\"}"))
            assertEquals(400, api.call("POST", path(contract), boss, json).statusCode(), json);
        assertEquals(0, api.get("me/ratings/sent", boss).size());
        assertEquals(1, api.get("me/ratings/waiting", boss).size());
    }

    @Test void hide_byAdmin_removesTheWordsAndKeepsTheStars() throws Exception {
        var boss = api.register("f07");
        var worker = api.register("f07");
        String contract = finished(boss, worker, 0);
        rate(contract, boss, 1);
        rate(contract, worker, 5);
        String hide = "admin/ratings/" + only(about(worker)).get("id").asText() + "/hidden";
        api.expect(403, "PUT", hide, worker, Map.of("hidden", true));
        api.expect(401, "PUT", hide, null, Map.of("hidden", true));
        api.expect(400, "PUT", hide, admin, Map.of());
        api.refuse(404, "RATING_NOT_FOUND", "PUT", "admin/ratings/" + UUID.randomUUID() + "/hidden", admin, Map.of("hidden", true));
        api.expect(204, "PUT", hide, admin, Map.of("hidden", true));
        for (var row : List.of(only(about(worker)), only(api.get("me/ratings/received", worker)), only(api.get("me/ratings/sent", boss)))) {
            assertTrue(row.get("hidden").asBoolean());
            assertTrue(row.get("comment").isNull());
        }
        assertEquals("1x1.0", score(worker, "WORKER")); // điểm thấp không xóa được bằng cách ẩn
        api.expect(204, "PUT", hide, admin, Map.of("hidden", false));
        assertEquals(OK, only(about(worker)).get("comment").asText());

        // Quản trị viên là một bên của hợp đồng thì không tự ẩn được, dù là người viết hay người bị nhận xét.
        assertEquals(1, api.db.queryForObject("SELECT tb.test_set_role(?,'ADMIN')", Integer.class, worker.email()));
        try {
            var promoted = api.login(worker.email(), TestApi.PASSWORD);
            String own = "admin/ratings/" + only(about(boss)).get("id").asText() + "/hidden";
            api.refuse(404, "RATING_NOT_FOUND", "PUT", hide, promoted, Map.of("hidden", true));
            api.refuse(404, "RATING_NOT_FOUND", "PUT", own, promoted, Map.of("hidden", true));
        } finally {
            api.db.queryForObject("SELECT tb.test_set_role(?,'USER')", Integer.class, worker.email());
        }
    }

    @Test void closedAccount_hasNoPublicRatings() throws Exception {
        var boss = api.register("f07");
        var worker = api.register("f07");
        String contract = finished(boss, worker, 0);
        rate(contract, boss, 5);
        rate(contract, worker, 5);
        api.expect(204, "POST", "account/close", worker, null);
        assertEquals("", score(worker, "WORKER"));
        assertEquals(0, about(worker).size());
        assertEquals("1x5.0", score(boss, "EMPLOYER")); // phiếu của người đã nghỉ vẫn tính cho đối tác
        assertEquals(1, api.get("me/ratings/sent", boss).size());
    }

    @Test void lists_showTwentyAndTellIfThereIsMore() throws Exception {
        var boss = api.register("f07");
        var worker = api.register("f07");
        for (int i = 0; i < 23; i++) {
            String contract = finished(boss, worker, 0);
            rate(contract, boss, 5);
            rate(contract, worker, 5);
        }
        for (String list : List.of("me/ratings/received", "members/" + worker.id() + "/ratings", "me/ratings/sent")) {
            var ids = new HashSet<String>();
            var first = api.get(list, worker);
            var second = api.get(list + "?page=1", worker);
            assertEquals(21, first.size(), list);
            assertEquals(3, second.size(), list);
            for (int i = 0; i < 20; i++) ids.add(first.get(i).get("id").asText());
            for (var row : second) ids.add(row.get("id").asText());
            assertEquals(23, ids.size(), list);
            assertEquals(first.get(20), second.get(0), list);
            assertEquals(0, api.get(list + "?page=1000", worker).size());
            for (String bad : List.of("-1", "1001", "abc", "99999999999")) api.expect(400, "GET", list + "?page=" + bad, worker, null);
        }
    }
}
