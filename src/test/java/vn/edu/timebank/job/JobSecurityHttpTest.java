package vn.edu.timebank.job;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.edu.timebank.support.TestApi;
import vn.edu.timebank.support.TestApi.User;

import static org.junit.jupiter.api.Assertions.*;

/** F12: tự ứng tuyển, nộp trùng, sửa hoặc đóng tin của người khác, giá trị biên của tin. */
@EnabledIfSystemProperty(named = "timebank.test.identity", matches = "true")
class JobSecurityHttpTest {
    private static TestApi api;

    @BeforeAll static void start() { api = new TestApi(); }
    @AfterAll static void stop() { if (api != null) api.close(); }

    private static Map<String,Object> post(String field, Object value) {
        var post = new HashMap<String,Object>(Map.of("title", "Ôn Java", "description", "Cần người hướng dẫn", "skillCode", "java",
                "workMode", "ONLINE", "requiredLevel", 0, "price", 30, "maxApplicants", 3,
                "deadline", Instant.now().plusSeconds(86400).toString()));
        if (field != null) post.put(field, value);
        return post;
    }
    private static String create(User owner) throws Exception {
        return "jobs/" + api.expect(201, "POST", "jobs", owner, post(null, null)).get("id").asText();
    }
    private static Map<String,Object> letter(String text) { return Map.of("revision", 0, "message", text); }
    private static String apply(User worker, String job, String text) throws Exception {
        return "job-applications/" + api.expect(201, "POST", job + "/applications", worker, letter(text)).get("id").asText();
    }

    @Test void apply_toOwnJobOrTwice_isRejectedAndCountedOnce() throws Exception {
        var owner = api.welcomed("job-owner");
        var worker = api.register("job-worker");
        String job = create(owner);
        api.refuse(400, "OWN_JOB", "POST", job + "/applications", owner, letter("Tự nhận"));
        String letter = apply(worker, job, "Lần một");
        api.refuse(409, "ALREADY_APPLIED", "POST", job + "/applications", worker, letter("Lần hai"));
        api.expect(200, "POST", letter + "/withdraw", worker, null);
        api.refuse(409, "ALREADY_APPLIED", "POST", job + "/applications", worker, letter("Nộp lại sau khi rút"));
        assertEquals(1, api.get(job, owner).get("total").asInt());
        assertEquals(0, api.get("me/job-quota", owner).get("used").asInt());
        assertEquals(1, api.get("me/job-quota", worker).get("used").asInt());
    }

    @Test void changeJob_byAnotherUserOrWithoutToken_isRejectedAndNothingChanges() throws Exception {
        var owner = api.welcomed("edit-owner");
        var stranger = api.register("edit-stranger");
        String job = create(owner);
        var before = api.get(job, owner);
        for (var call : List.of(List.of("PATCH", job + "?revision=0"), List.of("POST", job + "/close?revision=0"), List.of("GET", job + "/applications"))) {
            Object body = call.get(0).equals("PATCH") ? post("price", 1) : null;
            api.expect(401, call.get(0), call.get(1), null, body);
            api.refuse(403, "NOT_JOB_OWNER", call.get(0), call.get(1), stranger, body);
        }
        // API không có thao tác xóa tin: gọi DELETE cũng không được chạm tới dữ liệu.
        api.expect(405, "DELETE", job, stranger, null);
        api.expect(405, "DELETE", job, owner, null);
        assertEquals(before, api.get(job, owner));
    }

    @Test void application_isDecidedAndReadOnlyByItsTwoSides() throws Exception {
        var owner = api.welcomed("app-owner");
        var worker = api.register("app-worker");
        var rival = api.register("app-rival");
        String job = create(owner), mine = apply(worker, job, "Thư riêng của tôi");
        apply(rival, job, "Thư của đối thủ");
        for (String action : List.of("/accept", "/reject", "/withdraw")) {
            api.expect(401, "POST", mine + action, null, null);
            api.expect(403, "POST", mine + action, rival, null);
        }
        for (String action : List.of("/accept", "/reject")) api.expect(403, "POST", mine + action, worker, null);
        api.expect(403, "POST", mine + "/withdraw", owner, null);
        for (User reader : List.of(worker, rival)) api.expect(403, "GET", job + "/applications", reader, null);
        assertFalse(api.get("me/job-applications", rival).toString().contains("Thư riêng của tôi"));
        assertFalse(api.get(job, rival).toString().contains("Thư riêng của tôi"));
        assertEquals("SUBMITTED", api.get("me/job-applications", worker).at("/items/0/status").asText());
        api.expect(404, "POST", "job-applications/" + UUID.randomUUID() + "/accept", owner, null);
    }

    @Test void createJob_atAndBeyondEveryLimit_followsTheRules() throws Exception {
        var owner = api.welcomed("limit-owner");
        record Bad(String field, Object value) {}
        for (var bad : List.of(new Bad("price", 0), new Bad("price", -5), new Bad("price", 1_000_000_001L), new Bad("price", 1.5),
                new Bad("title", "x".repeat(161)), new Bad("title", "  "), new Bad("title", "a\0b"), new Bad("description", "x".repeat(3001)),
                new Bad("requiredLevel", -1), new Bad("requiredLevel", 4), new Bad("workMode", "EITHER"), new Bad("workMode", "ONSITE"),
                new Bad("maxApplicants", 0), new Bad("maxApplicants", 51), new Bad("deadline", Instant.now().minusSeconds(1).toString()),
                new Bad("deadline", "ngày mai"), new Bad("skillCode", "khong-co"), new Bad("ownerId", UUID.randomUUID().toString())))
            api.expect(400, "POST", "jobs", owner, post(bad.field(), bad.value()));
        assertEquals(0, api.get("jobs?mine=true&state=ALL", owner).get("items").size());
        for (var ok : List.of(new Bad("price", 1), new Bad("price", 50), new Bad("title", "ộ".repeat(160)),
                new Bad("description", "x".repeat(3000)), new Bad("maxApplicants", 50)))
            api.expect(201, "POST", "jobs", owner, post(ok.field(), ok.value()));
        // Ví có 50 coin, chưa được nợ. Người chưa xác minh email có 0 coin.
        for (var price : List.of(51, 1_000_000_000L))
            api.refuse(409, "NOT_ENOUGH_COINS", "POST", "jobs", owner, post("price", price));
        api.refuse(409, "NOT_ENOUGH_COINS", "POST", "jobs", api.register("no-coin"), post("price", 1));
    }

    @Test void search_withSqlOrWildcardKeyword_isTreatedAsPlainText() throws Exception {
        var owner = api.welcomed("find-owner");
        create(owner);
        for (String keyword : List.of("' OR 1=1 --", "%", "_", "\\", "'; DROP TABLE tb.job; --")) {
            var found = api.get("jobs?mine=true&keyword=" + java.net.URLEncoder.encode(keyword, "UTF-8"), owner);
            assertEquals(0, found.get("items").size(), keyword);
        }
        api.expect(400, "GET", "jobs/khong-phai-uuid", owner, null);
        api.expect(404, "GET", "jobs/" + UUID.randomUUID(), owner, null);
        assertEquals(1, api.get("jobs?mine=true&keyword=java", owner).get("items").size());
    }
}
