package vn.edu.timebank.reward;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

/** F05 qua HTTP thật và PostgreSQL tạm của tools/identity.ps1. Mỗi bài tự tạo quà và người dùng riêng. */
@EnabledIfSystemProperty(named = "timebank.test.identity", matches = "true")
class RewardHttpTest {
    private static TestApi api;
    private static User admin;

    @BeforeAll static void start() throws Exception {
        api = new TestApi();
        admin = api.login("admin1@example.test", TestApi.PASSWORD);
    }
    @AfterAll static void stop() { if (api != null) api.close(); }

    /** Thành viên đã làm xong một việc, có 48 TimeCoin kiếm được và chưa có TimeCoin chào mừng. */
    private static User worker() throws Exception {
        var user = api.register("f05");
        api.db.queryForList("SELECT tb.test_earn(?::uuid)", user.id());
        return user;
    }
    private static Map<String, Object> body(int cost, int stock, int perMember) {
        var body = new HashMap<String, Object>(Map.of("name", "Quà QA " + UUID.randomUUID(), "description", "Nhận tại quầy",
                "cost", cost, "stock", stock, "perMember", perMember));
        body.put("expiresAt", null);
        return body;
    }
    private static String gift(int cost, int stock, int perMember) throws Exception {
        return api.expect(201, "POST", "admin/rewards", admin, body(cost, stock, perMember)).get("id").asText();
    }
    private static String redeem(String gift) { return "rewards/" + gift + "/redeem"; }
    private static void refuse(String code, String gift, User user) throws Exception {
        assertEquals(code, api.post(409, UUID.randomUUID(), redeem(gift), user, null).get("code").asText());
    }
    private static long balance(User user) throws Exception { return api.get("me/wallet", user).get("balance").asLong(); }
    private static long coins(User user) throws Exception { return api.get("rewards", user).get("coins").asLong(); }
    private static JsonNode item(User user, String path, String gift) throws Exception {
        var list = api.get(path, user);
        for (var item : list.isArray() ? list : list.get("items")) if (item.get("id").asText().equals(gift)) return item;
        return null;
    }
    /** Gọi mọi việc cùng lúc, trả về mã HTTP theo thứ tự. */
    private static List<Integer> together(List<Callable<Integer>> work) throws Exception {
        try (var pool = Executors.newFixedThreadPool(work.size())) {
            var result = new ArrayList<Integer>();
            for (var done : pool.invokeAll(work)) result.add(done.get());
            return result;
        }
    }
    private static long count(List<Integer> list, int status) { return list.stream().filter(s -> s == status).count(); }

    @Test void redeem_withEarnedCoins_givesAVoucherAndMovesTheMoneyOnce() throws Exception {
        var me = worker();
        String gift = gift(20, 5, 2);
        assertEquals(48, coins(me));
        assertEquals(0, item(me, "rewards", gift).get("mine").asInt());
        var key = UUID.randomUUID();
        var voucher = api.post(201, key, redeem(gift), me, null);
        assertEquals(voucher, api.post(201, key, redeem(gift), me, null)); // mất mạng, bấm lại: đúng phiếu cũ
        assertTrue(voucher.get("code").asText().matches("[0-9A-F]{10}"));
        assertEquals("ISSUED", voucher.get("status").asText());
        assertEquals(28, balance(me));
        assertEquals(28, coins(me));
        assertEquals(1, item(me, "rewards", gift).get("mine").asInt());
        assertEquals(4, item(me, "rewards", gift).get("stock").asInt());
        assertEquals("REDEEM", api.get("me/statement", me).at("/entries/0/reason").asText());
        assertEquals(List.of(voucher), List.of(api.get("rewards/mine", me).get(0)));

        var other = worker();
        assertEquals("IDEMPOTENCY_CONFLICT", api.post(409, key, redeem(gift), other, null).get("code").asText());
        assertEquals(48, balance(other));
        assertEquals(0, api.get("rewards/mine", other).size()); // không thấy phiếu của người khác
    }

    @Test void redeem_withWelcomeCoinsOnly_isRefused() throws Exception {
        var me = api.register("f05");
        api.db.queryForList("SELECT tb.confirm_email(?::uuid)", me.id());
        assertEquals(50, balance(me));
        assertEquals(0, coins(me));
        refuse("NOT_ENOUGH_COINS", gift(1, 5, 1), me);
        assertEquals(50, balance(me));
    }

    @Test void redeem_hiddenExpiredOrUnknownReward_isRefused() throws Exception {
        var me = worker();
        String gift = gift(5, 5, 1);
        api.expect(204, "PUT", "admin/rewards/" + gift + "/active", admin, Map.of("active", false));
        assertNull(item(me, "rewards", gift));
        assertFalse(item(admin, "admin/rewards", gift).get("active").asBoolean());
        api.post(404, UUID.randomUUID(), redeem(gift), me, null); // màn hình cũ vẫn còn nút
        api.post(404, UUID.randomUUID(), redeem(UUID.randomUUID().toString()), me, null);

        var soon = body(5, 5, 1);
        soon.put("expiresAt", Instant.now().plusSeconds(2).toString());
        String brief = api.expect(201, "POST", "admin/rewards", admin, soon).get("id").asText();
        assertNotNull(item(me, "rewards", brief));
        Thread.sleep(2200);
        assertNull(item(me, "rewards", brief));
        refuse("REWARD_EXPIRED", brief, me);
        assertEquals(48, balance(me));
    }

    @Test void redeem_lastItemByEightMembersAtOnce_hasOneWinner() throws Exception {
        String gift = gift(10, 1, 1);
        var members = new ArrayList<User>();
        var work = new ArrayList<Callable<Integer>>();
        for (int i = 0; i < 8; i++) {
            var me = worker();
            members.add(me);
            work.add(() -> api.call(UUID.randomUUID(), "POST", redeem(gift), me, null).statusCode());
        }
        var result = together(work);
        assertEquals(1, count(result, 201), result.toString());
        assertEquals(7, count(result, 409), result.toString());
        for (int i = 0; i < 8; i++) assertEquals(result.get(i) == 201 ? 38 : 48, balance(members.get(i)));
        assertEquals(0, item(admin, "admin/rewards", gift).get("stock").asInt());
    }

    @Test void redeem_manyClicksAtOnce_neverSpendMoreThanEarned() throws Exception {
        var me = worker();
        var clicks = new ArrayList<Callable<Integer>>();
        for (int i = 0; i < 8; i++) {
            String gift = gift(20, 1, 1); // tám món khác nhau, nên chỉ có khóa ví giữ cho tiền không bị tiêu quá
            clicks.add(() -> api.call(UUID.randomUUID(), "POST", redeem(gift), me, null).statusCode());
        }
        assertEquals(2, count(together(clicks), 201)); // 48 chỉ đủ hai lần 20
        assertEquals(8, balance(me));

        clicks.clear();
        String once = gift(1, 50, 1);
        for (int i = 0; i < 8; i++) clicks.add(() -> api.call(UUID.randomUUID(), "POST", redeem(once), me, null).statusCode());
        assertEquals(1, count(together(clicks), 201)); // mỗi người một lần
        assertEquals(7, balance(me));

        clicks.clear();
        var key = UUID.randomUUID();
        String again = gift(1, 50, 50);
        for (int i = 0; i < 8; i++) clicks.add(() -> api.call(key, "POST", redeem(again), me, null).statusCode());
        assertEquals(8, count(together(clicks), 201)); // cùng một khóa: ai cũng nhận câu trả lời, chỉ trừ một lần
        assertEquals(6, balance(me));
    }

    @Test void cancel_unusedVoucher_refundsCoinsAndStockOnce() throws Exception {
        var me = worker();
        String gift = gift(20, 1, 1);
        var voucher = api.post(201, UUID.randomUUID(), redeem(gift), me, null);
        String path = "admin/redemptions/" + voucher.get("id").asText();
        String typed = voucher.get("code").asText().toLowerCase().replaceFirst("(.{5})", "$1-");
        assertEquals(voucher.get("id"), api.get("admin/redemptions?code=" + typed, admin).at("/0/id"));
        var reason = Map.of("reason", "Quà bị hỏng khi vận chuyển");
        api.post(400, UUID.randomUUID(), path + "/cancel", admin, Map.of("reason", "Hỏng"));
        var key = UUID.randomUUID();
        for (int i = 0; i < 2; i++) api.post(204, key, path + "/cancel", admin, reason);
        assertEquals("ALREADY_REVERSED", api.post(409, UUID.randomUUID(), path + "/cancel", admin, reason).get("code").asText());
        assertEquals("VOUCHER_CLOSED", api.expect(409, "POST", path + "/use", admin, null).get("code").asText());
        assertEquals(48, balance(me));
        assertEquals(48, coins(me));
        assertEquals("CANCELLED", api.get("rewards/mine", me).at("/0/status").asText());
        assertEquals("Quà bị hỏng khi vận chuyển", api.get("rewards/mine", me).at("/0/reason").asText());
        api.post(201, UUID.randomUUID(), redeem(gift), me, null); // kho đã trả lại, lượt đổi cũng vậy
        // cùng một khóa cho hai phiếu: báo lỗi rõ ràng, không phải lỗi hệ thống
        String second = api.get("rewards/mine", me).at("/0/id").asText();
        assertEquals("IDEMPOTENCY_CONFLICT", api.post(409, key, "admin/redemptions/" + second + "/cancel", admin, reason).get("code").asText());
    }

    @Test void cancel_usedOrOldOrOwnVoucher_isRefused() throws Exception {
        var me = worker();
        String gift = gift(5, 9, 9);
        var reason = Map.of("reason", "Quà bị hỏng khi vận chuyển");
        String used = api.post(201, UUID.randomUUID(), redeem(gift), me, null).get("id").asText();
        api.expect(204, "POST", "admin/redemptions/" + used + "/use", admin, null);
        assertEquals("USED", api.get("rewards/mine", me).at("/0/status").asText());
        assertEquals("VOUCHER_USED", api.post(409, UUID.randomUUID(), "admin/redemptions/" + used + "/cancel", admin, reason).get("code").asText());
        assertEquals(43, balance(me));

        api.db.queryForList("SELECT tb.test_earn(?::uuid)", admin.id());
        String own = api.post(201, UUID.randomUUID(), redeem(gift), admin, null).get("id").asText();
        assertEquals("FORBIDDEN", api.post(409, UUID.randomUUID(), "admin/redemptions/" + own + "/cancel", admin, reason).get("code").asText());
        assertEquals("NOT_REVERSIBLE", api.post(409, UUID.randomUUID(), "admin/redemptions/" + UUID.randomUUID() + "/cancel", admin, reason).get("code").asText());
    }

    @Test void useAndCancelAtOnce_haveOneWinner() throws Exception {
        var me = worker();
        String gift = gift(1, 9, 9);
        for (int i = 0; i < 6; i++) {
            long before = balance(me);
            String path = "admin/redemptions/" + api.post(201, UUID.randomUUID(), redeem(gift), me, null).get("id").asText();
            var result = together(List.of(() -> api.call("POST", path + "/use", admin, null).statusCode(),
                    () -> api.call(UUID.randomUUID(), "POST", path + "/cancel", admin, Map.of("reason", "Quà bị hỏng khi vận chuyển")).statusCode()));
            assertEquals(1, count(result, 204), result.toString());
            assertEquals(1, count(result, 409), result.toString());
            assertEquals(result.get(1) == 204 ? before : before - 1, balance(me)); // hoàn tiền thì không trao quà nữa
        }
    }

    @Test void addStock_whileOthersRedeem_losesNothing() throws Exception {
        String gift = gift(1, 20, 20), path = "admin/rewards/" + gift + "/stock";
        var me = worker();
        var work = new ArrayList<Callable<Integer>>();
        for (int i = 0; i < 6; i++) {
            work.add(() -> api.call(UUID.randomUUID(), "POST", redeem(gift), me, null).statusCode());
            work.add(() -> api.call("POST", path, admin, Map.of("add", 3)).statusCode());
        }
        var result = together(work);
        assertEquals(6, count(result, 201), result.toString());
        assertEquals(20 - 6 + 18, item(admin, "admin/rewards", gift).get("stock").asInt());
        api.refuse(400, "INVALID_STOCK", "POST", path, admin, Map.of("add", -5));
        api.refuse(409, "STOCK_REJECTED", "POST", path, admin, Map.of("add", 1_000_000));
    }

    @Test void newReward_withBadJson_isRefusedAsTheCallersMistake() throws Exception {
        for (var bad : List.of(Map.of("cost", 1.5), Map.of("cost", "nhiều"), Map.of("stock", 3_000_000_000L), Map.of("active", true),
                Map.of("expiresAt", "ngày mai"), Map.of("name", "Quà \0 lạ"))) {
            var body = body(5, 5, 1);
            body.putAll(bad);
            api.expect(400, "POST", "admin/rewards", admin, body);
        }
        api.refuse(400, "INVALID_JSON", "POST", "admin/rewards", admin, "{}");
        api.expect(400, "POST", redeem(UUID.randomUUID().toString()), admin, null); // thiếu Idempotency-Key
    }
}
