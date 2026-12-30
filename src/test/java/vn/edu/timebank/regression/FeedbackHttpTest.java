package vn.edu.timebank.regression;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.edu.timebank.support.TestApi;
import vn.edu.timebank.support.TestApi.User;

import static org.junit.jupiter.api.Assertions.*;

/** Các góp ý về giao diện ngày 28/12/2026 (V49), thử qua HTTP với PostgreSQL thật. */
@EnabledIfSystemProperty(named = "timebank.test.identity", matches = "true")
class FeedbackHttpTest {
    private static TestApi api;
    private static User admin;

    @BeforeAll static void start() throws Exception { api = new TestApi(); admin = api.login("admin1@example.test", TestApi.PASSWORD); }
    @AfterAll static void stop() { if (api != null) api.close(); }

    private static Map<String,Object> post(String mode, Object latitude, Object longitude) {
        var post = new HashMap<String,Object>(Map.of("title", "Việc V49", "description", "Mô tả", "skillCode", "java", "workMode", mode,
                "requiredLevel", 0, "price", 20, "maxApplicants", 3, "deadline", Instant.now().plusSeconds(86400).toString()));
        post.put("latitude", latitude);
        post.put("longitude", longitude);
        return post;
    }
    private static String job(User owner) throws Exception {
        return api.expect(201, "POST", "jobs", owner, post("ONLINE", null, null)).get("id").asText();
    }
    private static String room(User owner, User worker) throws Exception {
        return "negotiations/" + api.expect(201, "POST", "jobs/" + job(owner) + "/applications", worker,
                Map.of("revision", 0, "message", "Tôi nhận")).get("id").asText();
    }
    /** Người làm đề xuất, trả về đường dẫn để người thuê đồng ý. */
    private static String offer(User owner, User worker, String room, Instant start) throws Exception {
        api.expect(204, "POST", room + "/offers", worker, Map.of("hours", 1, "price", 20, "startsAt", start.toString()));
        var list = api.get(room + "/messages", owner);
        return room + "/offers/" + list.get(list.size() - 1).get("id").asText() + "/accept";
    }
    private static long coins(User user) throws Exception { return api.get("me/wallet", user).get("balance").asLong(); }
    private static JsonNode account(String email) throws Exception {
        for (int page = 0; ; page++) {
            var list = api.get("admin/accounts?size=100&page=" + page, admin);
            for (var row : list) if (row.get("email").asText().equals(email)) return row;
            assertFalse(list.isEmpty(), "không thấy " + email);
        }
    }

    /** 1. Tin trực tiếp có vị trí, khoảng cách tính từ chỗ người xem. */
    @Test void nearbyJobs_useTheRealDistance() throws Exception {
        var owner = api.welcomed("near-boss"); var me = api.register("near-me");
        double east = new java.util.Random().nextInt(-1700, 1700) / 10.0; // mỗi lần chạy một chỗ, không lẫn tin cũ
        String close = api.expect(201, "POST", "jobs", owner, post("OFFLINE", -30.01239, east)).get("id").asText();
        String far = api.expect(201, "POST", "jobs", owner, post("OFFLINE", -30.1, east)).get("id").asText();
        String none = api.expect(201, "POST", "jobs", owner, post("OFFLINE", null, null)).get("id").asText();
        assertEquals(-30.012, api.get("jobs/" + close, me).at("/terms/latitude").asDouble(), "làm tròn, không lưu đúng số nhà");
        String url = "jobs/nearby?latitude=-30&longitude=" + east + "&radius=";
        var found = api.get(url + 5, me);
        assertEquals(1, found.size());
        assertEquals(close, found.at("/0/job/id").asText());
        assertEquals(1.33, found.at("/0/km").asDouble(), 0.01);
        found = api.get(url + 50, me);
        assertEquals(far, found.at("/1/job/id").asText());
        assertFalse(found.toString().contains(none));
        assertEquals(0, api.get(url + 50, owner).size(), "không gợi ý tin của chính mình");
        for (String bad : new String[]{url + 0, url + 51, "jobs/nearby?latitude=91&longitude=0&radius=5", "jobs/nearby?latitude=NaN&longitude=0&radius=5"})
            api.expect(400, "GET", bad, me, null);
        assertTrue(api.expect(201, "POST", "jobs", owner, post("ONLINE", -30, east)).at("/terms/latitude").isNull(), "việc trực tuyến không giữ vị trí");
        api.expect(400, "POST", "jobs", owner, post("OFFLINE", 21.0, null));
        api.expect(401, "GET", url + 5, null, null);
    }

    /** 2. Từ trang chủ vào thẳng phòng thương lượng của mình, người khác không thấy mã phòng. */
    @Test void aJobTellsMeMyOwnRoom() throws Exception {
        var owner = api.welcomed("room-boss"); var worker = api.register("room-me");
        String room = room(owner, worker);
        var job = api.get("jobs?mine=true&state=ALL", owner).at("/items/0");
        assertTrue(job.get("myRoom").isNull());
        assertEquals(room, "negotiations/" + api.get("jobs/" + job.get("id").asText(), worker).get("myRoom").asText());
        assertEquals("Tôi nhận", api.get("negotiations", worker).at("/0/letter").asText());
    }

    /** 3. Đổi email chỉ xong khi nhập OTP từ hộp thư mới, đổi mật khẩu thì phiên cũ hết hiệu lực. */
    @Test void emailAndPasswordCanBeChanged() throws Exception {
        var me = api.register("old"); String mail = "new-" + UUID.randomUUID() + "@example.test";
        api.expect(400, "POST", "account/email", me, Map.of("password", "SaiMatKhau1", "newEmail", mail));
        api.expect(409, "POST", "account/email", me, Map.of("password", TestApi.PASSWORD, "newEmail", admin.email()));
        api.expect(204, "POST", "account/email", me, Map.of("password", TestApi.PASSWORD, "newEmail", mail));
        assertEquals(mail, api.get("account", me).get("newEmail").asText());
        assertEquals(me.email(), api.get("account", me).get("email").asText(), "chưa xác nhận thì email cũ còn nguyên");
        assertEquals(0, coins(me));
        var change = Map.of("otp", TestApi.VERIFY.get(mail));
        api.expect(204, "POST", "account/email/confirm", me, change);
        api.expect(400, "POST", "account/email/confirm", api.login(mail, TestApi.PASSWORD), change);
        api.expect(401, "POST", "auth/login", null, Map.of("email", me.email(), "password", TestApi.PASSWORD));
        me = api.login(mail, TestApi.PASSWORD);
        assertTrue(api.get("account", me).get("emailVerified").asBoolean());
        assertEquals(50, coins(me));
        api.expect(400, "POST", "account/password", me, Map.of("oldPassword", "SaiMatKhau1", "newPassword", "MatKhauMoi9"));
        api.expect(204, "POST", "account/password", me, Map.of("oldPassword", TestApi.PASSWORD, "newPassword", "MatKhauMoi9"));
        api.expect(401, "GET", "account", me, null);
        api.login(mail, "MatKhauMoi9");
    }

    /** 5. Chốt giờ là cả hai tự bận, không chốt chồng giờ được, chốt lại giờ khác thì giờ cũ trống. */
    @Test void agreeingBlocksBothCalendars() throws Exception {
        var owner = api.welcomed("cal-boss"); var other = api.welcomed("cal-other"); var worker = api.register("cal-me");
        var start = Instant.now().plusSeconds(3 * 86400).truncatedTo(ChronoUnit.HOURS);
        String room = room(owner, worker), rival = room(other, worker);
        assertEquals(0, api.get("scheduling/work", worker).size());
        api.expect(204, "POST", offer(owner, worker, room, start), owner, null);
        for (User side : new User[]{owner, worker}) {
            var busy = api.get("scheduling/work", side).get(0);
            assertEquals(start.toString(), Instant.parse(busy.get("startsAt").asText()).toString());
            assertFalse(busy.get("held").asBoolean());
        }
        api.refuse(409, "SLOT_TAKEN", "POST", offer(other, worker, rival, start.plusSeconds(1800)), other, null);
        assertEquals(0, api.get("scheduling/work", other).size());
        api.expect(204, "POST", offer(owner, worker, room, start.plusSeconds(7200)), owner, null);
        api.expect(204, "POST", offer(other, worker, rival, start.plusSeconds(1800)), other, null);
        assertEquals(2, api.get("scheduling/work", worker).size());
        api.expect(401, "GET", "scheduling/work", null, null);
    }

    /** 8. Chấp nhận đơn tố cáo kèm phạt: đủ hoặc không gì cả. */
    @Test void acceptedReport_finesTheTargetForTheReporter() throws Exception {
        var victim = api.welcomed("fine-from"); var target = api.welcomed("fine-to");
        String id = api.expect(201, "POST", "disputes", victim, Map.of("targetId", target.id(), "category", "NO_SHOW",
                "reason", "Hẹn dạy nhưng không tới, không báo trước.")).get("id").asText(), url = "admin/disputes/" + id;
        api.expect(204, "POST", url + "/CLAIM", admin, Map.of("revision", 0));
        String note = "Đã đối chiếu tin nhắn và lịch hẹn.";
        for (var fine : new Object[]{fine(51, 0), fine(101, 0), fine(-1, 0), fine(0, 5), fine(0, 0.3)})
            assertTrue(Set.of(400, 409).contains(api.call("POST", url + "/RESOLVE", admin, step(note, fine)).statusCode()), fine.toString());
        api.expect(403, "POST", url + "/RESOLVE", target, step(note, fine(10, 0)));
        assertEquals("UNDER_REVIEW", api.get("disputes/" + id, victim).at("/report/status").asText());
        assertEquals(50, coins(target));
        api.expect(204, "POST", url + "/RESOLVE", admin, step(note, fine(20, 0.5)));
        assertEquals(30, coins(target));
        assertEquals(70, coins(victim));
        assertTrue(api.get("me/notifications", target).toString().contains("trừ 20 TimeCoin, trừ 0,5 sao uy tín"));
        api.expect(409, "POST", url + "/RESOLVE", admin, step(note, fine(20, 0.5)));
        assertEquals(30, coins(target), "bấm hai lần không phạt hai lần");
    }
    private static Map<String,Object> fine(long coins, double stars) { return Map.of("coins", coins, "stars", stars, "lock", false); }
    private static Map<String,Object> step(String note, Object fine) { return Map.of("revision", 1, "note", note, "fine", fine); }

    /** 9, 10. Xử lý một tài khoản gian lận: khóa thì phiên cũ hết ngay, mở khóa thì dùng lại được. */
    @Test void handledAlert_locksAndUnlocks() throws Exception {
        String name = "clone-" + UUID.randomUUID();
        for (String mail : new String[]{name, name + "+2"})
            api.expect(201, "POST", "auth/register", null, Map.of("email", mail + "@example.test", "password", TestApi.PASSWORD));
        var bad = api.login(name + "@example.test", TestApi.PASSWORD);
        api.expect(204, "POST", "account/presence", bad, Map.of("online", true));
        assertTrue(account(name + "@example.test").get("online").asBoolean());
        assertFalse(account(name + "+2@example.test").get("online").asBoolean(), "chưa mở trang thì không phải đang trực tuyến");
        api.expect(204, "POST", "account/presence", bad, Map.of("online", false));
        assertFalse(account(name + "@example.test").get("online").asBoolean());

        api.expect(204, "POST", "admin/alerts/scan", admin, null);
        JsonNode alert = null;
        for (var a : api.get("admin/alerts", admin)) if (a.path("mailbox").asText().startsWith(name)) alert = a;
        assertNotNull(alert);
        String url = "admin/alerts/" + alert.get("id").asText() + "/penalties";
        var punish = Map.of("member", bad.id(), "coins", 0, "stars", 0, "lock", true, "reason", "Lập nhiều tài khoản để nhận quà.");
        api.expect(403, "POST", url, bad, punish);
        api.expect(204, "POST", url, admin, punish);
        api.expect(409, "POST", url, admin, punish);
        api.expect(401, "GET", "account", bad, null);
        var login = Map.of("email", name + "@example.test", "password", TestApi.PASSWORD);
        api.refuse(401, "ACCOUNT_LOCKED", "POST", "auth/login", null, login);
        assertNotEquals("ACCOUNT_LOCKED", api.expect(401, "POST", "auth/login", null, Map.of("email", name + "@example.test", "password", "SaiMatKhau1"))
                .get("code").asText(), "sai mật khẩu thì không được biết tài khoản bị khóa");
        String unlock = "admin/accounts/" + bad.id() + "/unlock";
        api.expect(204, "POST", unlock, admin, null);
        api.expect(409, "POST", unlock, admin, null);
        api.login(name + "@example.test", TestApi.PASSWORD);
    }

    /** 4, 12. Người mới: 0 coin, 0 giờ, chưa có đánh giá, chưa đăng tin được. Xác minh email thì có 50 coin. */
    @Test void aNewMemberStartsFromZero() throws Exception {
        var me = api.register("zero");
        var summary = api.get("me/summary", me);
        assertEquals(0, summary.get("hours").asDouble());
        assertEquals(0, summary.get("earned").asLong());
        assertEquals(0, coins(me));
        api.refuse(409, "NOT_ENOUGH_COINS", "POST", "jobs", me, post("ONLINE", null, null));
        api.expect(204, "POST", "account/verification", me, null);
        api.expect(204, "POST", "auth/email/verify", null, Map.of("email", me.email(), "otp", TestApi.VERIFY.get(me.email())));
        assertEquals(50, coins(me));
        String job = job(me);
        var dear = post("ONLINE", null, null);
        dear.put("price", 51);
        api.refuse(409, "NOT_ENOUGH_COINS", "PATCH", "jobs/" + job + "?revision=0", me, dear);
        api.refuse(409, "NOT_ENOUGH_COINS", "POST", "jobs", me, dear);
    }
}
