package vn.edu.timebank.contract;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.timebank.TimeBankApplication;

import static org.junit.jupiter.api.Assertions.*;

/** Kiểm thử tích hợp HTTP cho F14 (chạy trên cụm PostgreSQL tạm của tools/identity.ps1). */
@EnabledIfSystemProperty(named = "timebank.test.identity", matches = "true")
class ContractHttpTest {
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final AtomicInteger SLOTS = new AtomicInteger();
    private static ServletWebServerApplicationContext app;
    private static String base;
    private static JdbcTemplate db;

    private record User(String id, String jwt) {}

    @BeforeAll
    static void start() {
        assertEquals("tb_app_test", System.getenv("BUSINESS_DB_USER"));
        assertTrue(System.getenv("BUSINESS_DB_URL").startsWith("jdbc:postgresql://127.0.0.1:"));
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(TimeBankApplication.class)
                .run("--server.port=0", "--logging.level.root=WARN",
                        "--spring.main.banner-mode=off", "--timebank.scheduling.enabled=false");
        base = "http://127.0.0.1:" + app.getWebServer().getPort() + "/api/v1/";
        db = app.getBean("businessJdbc", JdbcTemplate.class);
    }

    @AfterAll
    static void stop() {
        if (app != null) app.close();
    }

    private static HttpResponse<String> call(UUID key, String method, String route, User user, Object value) throws Exception {
        var req = HttpRequest.newBuilder(URI.create(base + route)).timeout(Duration.ofSeconds(20));
        if (key != null) req.header("Idempotency-Key", key.toString());
        if (user != null) req.header("Authorization", "Bearer " + user.jwt());
        if (value != null) req.header("Content-Type", "application/json");
        return HTTP.send(req.method(method, value == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(value))).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static JsonNode expect(int status, UUID key, String method, String route, User user, Object value) throws Exception {
        var res = call(key, method, route, user, value);
        assertEquals(status, res.statusCode(), method + " " + route + " -> " + res.body());
        return res.body().isEmpty() ? null : JSON.readTree(res.body());
    }

    private static User register(boolean welcome) throws Exception {
        var body = Map.of("email", "f14-" + UUID.randomUUID() + "@example.test", "password", "TimeBank123!");
        String id = expect(201, null, "POST", "auth/register", null, body).get("memberId").asText();
        if (welcome) db.queryForList("SELECT tb.confirm_email(?::uuid)", id);
        String jwt = expect(200, null, "POST", "auth/login", null, body).get("accessToken").asText();
        return new User(id, jwt);
    }

    private static String createHeldContract(User employer, User worker) throws Exception {
        return createHeldContract(employer, worker, "ONLINE");
    }

    private static String createHeldContract(User employer, User worker, String mode) throws Exception {
        String job = expect(201, null, "POST", "jobs", employer, Map.of(
                "title", "Kiểm thử F14", "description", "Mô tả chi tiết",
                "skillCode", "java", "workMode", mode, "requiredLevel", 0,
                "price", 20, "maxApplicants", 2, "deadline", Instant.now().plusSeconds(86400).toString()
        )).get("id").asText();
        String room = expect(201, null, "POST", "jobs/" + job + "/applications", worker,
                Map.of("revision", 0, "message", "Nhận việc F14")).get("id").asText();
        expect(200, null, "POST", "job-applications/" + room + "/accept", employer, null);

        Instant start = Instant.now().plusSeconds(10800L + SLOTS.incrementAndGet() * 7200L);
        expect(204, null, "POST", "negotiations/" + room + "/offers", worker,
                Map.of("hours", 2, "price", 20, "startsAt", start.toString()));
        var messages = expect(200, null, "GET", "negotiations/" + room + "/messages", employer, null);
        String offerId = messages.get(messages.size() - 1).get("id").asText();
        expect(204, null, "POST", "negotiations/" + room + "/offers/" + offerId + "/accept", employer, null);

        var escrows = expect(200, null, "GET", "escrows", employer, null);
        String termsHash = null;
        for (var e : escrows) {
            if (room.equals(e.get("submissionId").asText())) termsHash = e.get("termsHash").asText();
        }
        assertNotNull(termsHash);
        return expect(201, UUID.randomUUID(), "POST", "escrows", employer,
                Map.of("submissionId", room, "termsHash", termsHash)).get("contractId").asText();
    }

    private static int disputeCount(String contractId) {
        Integer count = db.queryForObject(
                "SELECT count(*) FROM tb.report WHERE contract_id = ?::uuid AND kind = 'DISPUTE'",
                Integer.class, contractId);
        return count == null ? 0 : count;
    }

    private static int freezeNotifications(String memberId) {
        Integer count = db.queryForObject(
                "SELECT count(*) FROM tb.notification WHERE member_id = ?::uuid AND body LIKE '%đóng băng%'",
                Integer.class, memberId);
        return count == null ? 0 : count;
    }

    @Test
    void contractDetailEvidenceLimitsAndSecurityHeadersWorkEndToEnd() throws Exception {
        User employer = register(true);
        User worker = register(false);
        User stranger = register(false);
        String contractId = createHeldContract(employer, worker);

        // 1. Chi tiết hợp đồng: chỉ hai bên xem được, người lạ nhận 403, mã không tồn tại nhận 404
        JsonNode detail = expect(200, null, "GET", "contracts/" + contractId, employer, null);
        assertEquals(contractId, detail.get("contractId").asText());
        assertEquals("HELD", detail.get("state").asText());
        assertTrue(detail.get("employer").asBoolean());
        assertFalse(detail.get("hasEvidence").asBoolean());
        assertTrue(detail.get("submittedAt").isNull());
        assertTrue(detail.get("autoReleaseAt").isNull());
        assertFalse(detail.get("termsHash").asText().isBlank());

        JsonNode workerDetail = expect(200, null, "GET", "contracts/" + contractId, worker, null);
        assertFalse(workerDetail.get("employer").asBoolean());

        assertEquals("CONTRACT_FORBIDDEN",
                expect(403, null, "GET", "contracts/" + contractId, stranger, null).get("code").asText());
        assertEquals("CONTRACT_NOT_FOUND",
                expect(404, null, "GET", "contracts/" + UUID.randomUUID(), employer, null).get("code").asText());
        expect(401, null, "GET", "contracts/" + contractId, null, null);

        // 2. Bắt đầu và kiểm tra giới hạn file nghiệm thu (rỗng & vượt 1 MB)
        db.queryForList("SELECT tb.test_arrive(?::uuid)", contractId);
        expect(200, UUID.randomUUID(), "POST", "contracts/" + contractId + "/start", worker, null);

        var emptyRes = HTTP.send(HttpRequest.newBuilder(URI.create(base + "contracts/" + contractId + "/file"))
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .header("Authorization", "Bearer " + worker.jwt())
                .header("Content-Type", "application/octet-stream")
                .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(400, emptyRes.statusCode(), emptyRes.body());
        assertEquals("EMPTY_FILE", JSON.readTree(emptyRes.body()).get("code").asText());

        var bigRes = HTTP.send(HttpRequest.newBuilder(URI.create(base + "contracts/" + contractId + "/file"))
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .header("Authorization", "Bearer " + worker.jwt())
                .header("Content-Type", "application/octet-stream")
                .POST(HttpRequest.BodyPublishers.ofByteArray(new byte[1_048_577])).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(400, bigRes.statusCode(), bigRes.body());
        assertEquals("FILE_TOO_LARGE", JSON.readTree(bigRes.body()).get("code").asText());

        // 3. Nộp tệp hợp lệ, kiểm tra header an toàn khi tải xuống và chi tiết cập nhật SUBMITTED
        var okUpload = HTTP.send(HttpRequest.newBuilder(URI.create(base + "contracts/" + contractId + "/file"))
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .header("Authorization", "Bearer " + worker.jwt())
                .header("Content-Type", "application/octet-stream")
                .POST(HttpRequest.BodyPublishers.ofString("ket qua f14")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, okUpload.statusCode(), okUpload.body());

        var download = call(null, "GET", "contracts/" + contractId + "/file", employer, null);
        assertEquals(200, download.statusCode());
        assertEquals("ket qua f14", download.body());
        assertEquals("nosniff", download.headers().firstValue("X-Content-Type-Options").orElse(""));
        assertTrue(download.headers().firstValue("Content-Disposition").orElse("").contains("attachment"));
        assertTrue(download.headers().firstValue("Cache-Control").orElse("").contains("no-store"));

        // Người lạ tải tệp nhận 404
        assertEquals(404, call(null, "GET", "contracts/" + contractId + "/file", stranger, null).statusCode());

        JsonNode submittedDetail = expect(200, null, "GET", "contracts/" + contractId, employer, null);
        assertEquals("SUBMITTED", submittedDetail.get("state").asText());
        assertTrue(submittedDetail.get("hasEvidence").asBoolean());
        assertFalse(submittedDetail.get("submittedAt").isNull());
        assertFalse(submittedDetail.get("autoReleaseAt").isNull());

        // 4. Tranh chấp chỉ chứa ký tự ẩn bị chặn 400; hợp đồng không tồn tại báo 404
        assertEquals("INVALID_REASON", expect(400, UUID.randomUUID(), "POST", "contracts/" + contractId + "/dispute",
                employer, Map.of("reason", "\u200B".repeat(20))).get("code").asText());
        assertEquals("CONTRACT_NOT_FOUND", expect(404, UUID.randomUUID(), "POST",
                "contracts/" + UUID.randomUUID() + "/dispute",
                employer, Map.of("reason", "Hợp đồng này không tồn tại trong hệ thống")).get("code").asText());
    }

    /** P1 & H10 & H12: khoảng trắng Unicode, U+0085, U+FE0F và 5 emoji không được đóng băng tiền hay tạo đơn. */
    @Test
    void blankUnicodeReasonDoesNotFreezeEscrow() throws Exception {
        User employer = register(true);
        User worker = register(false);
        String contractId = createHeldContract(employer, worker);
        String otherContractId = createHeldContract(employer, worker);

        int reportsBefore = disputeCount(contractId);
        int employerNotesBefore = freezeNotifications(employer.id());
        int workerNotesBefore = freezeNotifications(worker.id());
        int statementBefore = expect(200, null, "GET", "me/statement", employer, null).get("entries").size();
        long balanceBefore = expect(200, null, "GET", "me/wallet", employer, null).get("balance").asLong();
        assertEquals(0, reportsBefore);

        List<String> invalidReasons = List.of(
                "",
                "\u00A0".repeat(12),
                "\u202F".repeat(12),
                "\u0085".repeat(10),                  // H10
                "\uFE0F".repeat(10),                  // H10
                "\u200B\u3164\uFEFF".repeat(5),
                "  \u00A0123456789\u202F  ",          // 9 code points
                "😀".repeat(5),                       // H12: 5 emoji phải trả 400 INVALID_REASON, không phải 409
                "a" + "😀".repeat(8),                 // H12: 9 code points (17 UTF-16)
                "a".repeat(1001),
                "😀".repeat(500) + "a".repeat(501)    // H12: 1001 code points
        );
        for (String reason : invalidReasons) {
            JsonNode err = expect(400, UUID.randomUUID(), "POST", "contracts/" + contractId + "/dispute",
                    employer, Map.of("reason", reason));
            assertEquals("INVALID_REASON", err.get("code").asText());
            assertEquals("HELD", expect(200, null, "GET", "contracts/" + contractId, employer, null)
                    .get("state").asText());
        }
        assertEquals(0, disputeCount(contractId));
        assertEquals(employerNotesBefore, freezeNotifications(employer.id()));
        assertEquals(workerNotesBefore, freezeNotifications(worker.id()));
        assertEquals(statementBefore, expect(200, null, "GET", "me/statement", employer, null).get("entries").size());
        assertEquals(balanceBefore, expect(200, null, "GET", "me/wallet", employer, null).get("balance").asLong());

        // Lý do hợp lệ 10 ký tự (bọc bởi khoảng trắng/điều khiển): đóng băng đúng hợp đồng, không ảnh hưởng hợp đồng khác
        UUID disputeKey = UUID.randomUUID();
        String validTen = "\u00A0\u0085Tiếng Việt\u202F\uFE0F";
        expect(200, disputeKey, "POST", "contracts/" + contractId + "/dispute", employer, Map.of("reason", validTen));
        expect(200, disputeKey, "POST", "contracts/" + contractId + "/dispute", employer, Map.of("reason", validTen));
        assertEquals("FROZEN", expect(200, null, "GET", "contracts/" + contractId, employer, null).get("state").asText());
        assertEquals("HELD", expect(200, null, "GET", "contracts/" + otherContractId, employer, null).get("state").asText());
        assertEquals(1, disputeCount(contractId));
        assertEquals(0, disputeCount(otherContractId));
        assertEquals(employerNotesBefore + 1, freezeNotifications(employer.id()));
        assertEquals(workerNotesBefore + 1, freezeNotifications(worker.id()));

        // Đổi nội dung với cùng Idempotency-Key trả 409
        JsonNode conflict = expect(409, disputeKey, "POST", "contracts/" + contractId + "/dispute",
                employer, Map.of("reason", "Lý do khác hẳn với nội dung ban đầu"));
        assertEquals("IDEMPOTENCY_CONFLICT", conflict.get("code").asText());

        // Lý do hợp lệ đúng 1.000 điểm mã Unicode (gồm cả emoji) trên hợp đồng thứ hai được chấp nhận
        expect(200, UUID.randomUUID(), "POST", "contracts/" + otherContractId + "/dispute",
                employer, Map.of("reason", "😀".repeat(500) + "b".repeat(500)));
        assertEquals("FROZEN", expect(200, null, "GET", "contracts/" + otherContractId, employer, null).get("state").asText());
        assertEquals(1, disputeCount(otherContractId));
    }

    /** P2: khi hợp đồng chuyển sang duyệt thủ công, submittedAt vẫn giữ mốc nộp T còn autoReleaseAt bằng null. */
    @Test
    void manualReviewKeepsSubmissionTime() throws Exception {
        User employer = register(true);
        User worker = register(false);
        User stranger = register(false);
        String contractId = createHeldContract(employer, worker);

        // Chưa nộp không có submittedAt
        JsonNode held = expect(200, null, "GET", "contracts/" + contractId, employer, null);
        assertTrue(held.get("submittedAt").isNull());
        assertTrue(held.get("autoReleaseAt").isNull());

        db.queryForList("SELECT tb.test_arrive(?::uuid)", contractId);
        expect(200, UUID.randomUUID(), "POST", "contracts/" + contractId + "/start", worker, null);
        var upload = HTTP.send(HttpRequest.newBuilder(URI.create(base + "contracts/" + contractId + "/file"))
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .header("Authorization", "Bearer " + worker.jwt())
                .header("Content-Type", "application/octet-stream")
                .POST(HttpRequest.BodyPublishers.ofString("ket qua duyet tay")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, upload.statusCode(), upload.body());

        JsonNode before = expect(200, null, "GET", "contracts/" + contractId, employer, null);
        assertEquals("SUBMITTED", before.get("state").asText());
        assertTrue(before.get("hasEvidence").asBoolean());
        assertFalse(before.get("submittedAt").isNull());
        assertFalse(before.get("autoReleaseAt").isNull());
        String submittedAt = before.get("submittedAt").asText();
        assertEquals(Instant.parse(submittedAt).plusSeconds(48L * 3600),
                Instant.parse(before.get("autoReleaseAt").asText()));

        // Dời giờ bắt đầu đến sau mốc nộp bằng hàm hỗ trợ test_arrive (now() - 1s > submitted_at)
        Thread.sleep(2200);
        db.queryForList("SELECT tb.test_arrive(?::uuid)", contractId);
        assertEquals(Boolean.FALSE, db.queryForObject("SELECT tb.can_auto_release(?::uuid)", Boolean.class, contractId));

        for (User party : List.of(employer, worker)) {
            JsonNode after = expect(200, null, "GET", "contracts/" + contractId, party, null);
            assertEquals("SUBMITTED", after.get("state").asText());
            assertTrue(after.get("hasEvidence").asBoolean());
            assertEquals(submittedAt, after.get("submittedAt").asText());
            assertTrue(after.get("autoReleaseAt").isNull());
        }
        assertEquals("CONTRACT_FORBIDDEN",
                expect(403, null, "GET", "contracts/" + contractId, stranger, null).get("code").asText());

        // Màn hình ký quỹ F13 cũng nhận autoReleaseAt = null và không tự giải ngân
        JsonNode escrows = expect(200, null, "GET", "escrows", employer, null);
        boolean matchedEscrow = false;
        for (var e : escrows) {
            if (contractId.equals(e.get("contractId").asText())) {
                assertTrue(e.get("autoReleaseAt").isNull());
                matchedEscrow = true;
            }
        }
        assertTrue(matchedEscrow);
        db.queryForList("SELECT tb.release_due()");
        assertEquals("SUBMITTED", expect(200, null, "GET", "contracts/" + contractId, employer, null)
                .get("state").asText());
    }

    /** Việc trực tuyến nghiệm thu bằng tệp: khóa của lần nộp tệp cũng không được tính là đã nhập đúng OTP. */
    @Test
    void fileKeyIsNotAnOtpConfirmation() throws Exception {
        User employer = register(true);
        User worker = register(false);
        String contractId = createHeldContract(employer, worker);
        String own = "contracts/" + contractId;
        db.queryForList("SELECT tb.test_arrive(?::uuid)", contractId);
        expect(200, UUID.randomUUID(), "POST", own + "/start", worker, null);

        UUID fileKey = UUID.randomUUID();
        var upload = HTTP.send(HttpRequest.newBuilder(URI.create(base + own + "/file"))
                .header("Idempotency-Key", fileKey.toString())
                .header("Authorization", "Bearer " + worker.jwt())
                .header("Content-Type", "application/octet-stream")
                .POST(HttpRequest.BodyPublishers.ofString("ket qua")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, upload.statusCode(), upload.body());

        for (UUID key : List.of(fileKey, UUID.randomUUID())) {
            assertFalse(expect(200, key, "POST", own + "/otp/verify", worker, Map.of("code", "123456"))
                    .get("accepted").asBoolean());
        }
        assertEquals("SUBMITTED", expect(200, null, "GET", own, employer, null).get("state").asText());
        assertEquals(1, db.queryForObject("SELECT count(*) FROM tb.evidence_file WHERE contract_id = ?::uuid",
                Integer.class, contractId));
    }


    private static void checkIn(String own, User employer, User worker) throws Exception {
        String route = own + "/check-in/otp";
        String code = expect(200, null, "POST", route, employer, null).get("code").asText();
        assertTrue(expect(200, UUID.randomUUID(), "POST", route + "/verify", worker, Map.of("code", code))
                .get("accepted").asBoolean());
    }

    @Test
    void offlineRequiresTwoSeparateReceipts() throws Exception {
        User boss = register(true);
        User worker = register(false);
        String id = createHeldContract(boss, worker, "OFFLINE");
        String own = "contracts/" + id;
        String in = own + "/check-in/otp";
        String out = own + "/check-out/otp";
        db.queryForList("SELECT tb.test_arrive(?::uuid)", id);
        assertEquals("CHECK_IN_REQUIRED", expect(409, UUID.randomUUID(), "POST", own + "/start", worker, null)
                .get("code").asText());
        expect(409, null, "POST", out, boss, null);
        expect(409, null, "POST", in, worker, null);
        String first = expect(200, null, "POST", in, boss, null).get("code").asText();
        assertTrue(first.matches("[0-9]{6}"));
        var body = Map.of("code", first);
        assertFalse(expect(200, UUID.randomUUID(), "POST", in + "/verify", boss, body).get("accepted").asBoolean());
        assertFalse(expect(200, UUID.randomUUID(), "POST", out + "/verify", worker, body).get("accepted").asBoolean());
        UUID key = UUID.randomUUID();
        for (int i = 0; i < 2; i++)
            assertTrue(expect(200, key, "POST", in + "/verify", worker, body).get("accepted").asBoolean());
        assertEquals("STARTED", expect(200, null, "GET", own, boss, null).get("state").asText());
        expect(409, null, "POST", in, boss, null);
        String last = expect(200, null, "POST", out, boss, null).get("code").asText();
        assertNotEquals(first, last);
        expect(409, key, "POST", out + "/verify", worker, Map.of("code", last));
        assertFalse(expect(200, UUID.randomUUID(), "POST", out + "/verify", worker, body).get("accepted").asBoolean());
        assertTrue(expect(200, UUID.randomUUID(), "POST", out + "/verify", worker, Map.of("code", last))
                .get("accepted").asBoolean());
        assertEquals("SUBMITTED", expect(200, null, "GET", own, boss, null).get("state").asText());
    }

    /** Người thuê không đưa mã Check-in: từ giờ hẹn người làm mở tranh chấp, sau đó người thuê không tự hủy để lấy lại tiền được. */
    @Test
    void workerCanDisputeWhenNoCheckInCodeIsGiven() throws Exception {
        User boss = register(true);
        User worker = register(false);
        String id = createHeldContract(boss, worker, "OFFLINE");
        String own = "contracts/" + id;
        UUID key = UUID.randomUUID();
        var body = Map.of("reason", "Tôi đã đến nơi nhưng không được đưa mã");
        int notes = freezeNotifications(boss.id()) + freezeNotifications(worker.id());
        assertEquals("TOO_EARLY", expect(409, key, "POST", own + "/dispute", worker, body).get("code").asText());
        assertEquals("HELD", expect(200, null, "GET", own, boss, null).get("state").asText()); // chưa tới giờ: không đổi gì
        assertEquals(0, disputeCount(id));
        assertEquals(notes, freezeNotifications(boss.id()) + freezeNotifications(worker.id()));

        db.queryForList("SELECT tb.test_arrive(?::uuid)", id);
        expect(200, key, "POST", own + "/dispute", worker, body); // lần bị từ chối không giữ khóa
        assertEquals("FROZEN", expect(200, null, "GET", own, boss, null).get("state").asText());
        expect(409, UUID.randomUUID(), "POST", "escrows/" + id + "/cancel", boss, Map.of("penalty", 0));
        expect(409, null, "POST", own + "/check-in/otp", boss, null);
    }

    /** Việc trực tuyến chưa bắt đầu: người làm không đóng băng được tiền, người thuê vẫn hủy và lấy lại đủ. */
    @Test
    void onlineWorkerCannotFreezeTheMoneyBeforeStarting() throws Exception {
        User boss = register(true);
        User worker = register(false);
        String id = createHeldContract(boss, worker);
        assertEquals("TOO_EARLY", expect(409, UUID.randomUUID(), "POST", "contracts/" + id + "/dispute", worker,
                Map.of("reason", "Tôi thử khóa tiền trước giờ hẹn")).get("code").asText());
        assertEquals(0, disputeCount(id));
        expect(204, UUID.randomUUID(), "POST", "escrows/" + id + "/cancel", boss, Map.of("penalty", 0));
        assertEquals(50, expect(200, null, "GET", "me/wallet", boss, null).get("balance").asLong());
    }

    /** H11: gửi lại cùng một mã OTP sai bằng cùng Idempotency-Key chỉ tính 1 lượt; đổi mã cùng khóa báo 409; 5 lượt độc lập vẫn khóa. */
    @Test
    void otpRetryWithSameKeyCountsOnceAndRejectsConflictingCode() throws Exception {
        User employer = register(true);
        User worker = register(false);
        String contractId = createHeldContract(employer, worker, "OFFLINE");
        String own = "contracts/" + contractId;

        db.queryForList("SELECT tb.test_arrive(?::uuid)", contractId);
        checkIn(own, employer, worker);
        String otp = expect(200, null, "POST", own + "/otp", employer, null).get("code").asText();
        String wrong = otp.equals("000000") ? "111111" : "000000";
        String otherWrong = otp.equals("222222") ? "333333" : "222222";

        // 1. Gửi lại cùng mã sai với cùng Idempotency-Key 5 lần: chỉ tính 1 lượt
        UUID retryKey = UUID.randomUUID();
        for (int i = 0; i < 5; i++) {
            assertFalse(expect(200, retryKey, "POST", own + "/otp/verify", worker, Map.of("code", wrong))
                    .get("accepted").asBoolean());
        }
        // Dùng lại cùng khóa với mã khác bị từ chối 409 IDEMPOTENCY_CONFLICT
        assertEquals("IDEMPOTENCY_CONFLICT",
                expect(409, retryKey, "POST", own + "/otp/verify", worker, Map.of("code", otherWrong))
                        .get("code").asText());

        // Nhập mã đúng bằng khóa mới vẫn thành công vì mới mất 1/5 lượt
        UUID okKey = UUID.randomUUID();
        assertTrue(expect(200, okKey, "POST", own + "/otp/verify", worker, Map.of("code", otp))
                .get("accepted").asBoolean());
        assertEquals("SUBMITTED", expect(200, null, "GET", own, employer, null).get("state").asText());
        // Gửi lại cùng khóa + cùng mã sau khi đã nộp vẫn trả true; đổi mã cùng khóa báo 409
        assertTrue(expect(200, okKey, "POST", own + "/otp/verify", worker, Map.of("code", otp))
                .get("accepted").asBoolean());
        assertEquals("IDEMPOTENCY_CONFLICT",
                expect(409, okKey, "POST", own + "/otp/verify", worker, Map.of("code", wrong))
                        .get("code").asText());

        // 2. Hợp đồng OFFLINE thứ hai: 5 lượt sai với 5 khóa khác nhau vẫn khóa mã; cấp lại mã mới thì xác nhận được
        String lockedId = createHeldContract(employer, worker, "OFFLINE");
        String lockedOwn = "contracts/" + lockedId;
        db.queryForList("SELECT tb.test_arrive(?::uuid)", lockedId);
        checkIn(lockedOwn, employer, worker);
        String firstOtp = expect(200, null, "POST", lockedOwn + "/otp", employer, null).get("code").asText();
        String badCode = firstOtp.equals("999999") ? "888888" : "999999";

        for (int i = 0; i < 5; i++) {
            assertFalse(expect(200, UUID.randomUUID(), "POST", lockedOwn + "/otp/verify", worker, Map.of("code", badCode))
                    .get("accepted").asBoolean());
        }
        assertFalse(expect(200, UUID.randomUUID(), "POST", lockedOwn + "/otp/verify", worker, Map.of("code", firstOtp))
                .get("accepted").asBoolean());
        assertEquals("STARTED", expect(200, null, "GET", lockedOwn, employer, null).get("state").asText());

        String secondOtp = expect(200, null, "POST", lockedOwn + "/otp", employer, null).get("code").asText();
        assertTrue(expect(200, UUID.randomUUID(), "POST", lockedOwn + "/otp/verify", worker, Map.of("code", secondOtp))
                .get("accepted").asBoolean());
        assertEquals("SUBMITTED", expect(200, null, "GET", lockedOwn, employer, null).get("state").asText());
    }
}
