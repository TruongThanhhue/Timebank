package vn.edu.timebank.regression;

import com.zaxxer.hikari.HikariDataSource;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.edu.timebank.support.TestApi;
import vn.edu.timebank.support.TestApi.User;

import static org.junit.jupiter.api.Assertions.*;

/** Phần cần PostgreSQL của RegressionTest. */
@EnabledIfSystemProperty(named = "timebank.test.identity", matches = "true")
class RegressionHttpTest {
    private static TestApi api;

    @BeforeAll static void start() { api = new TestApi(); }
    @AfterAll static void stop() { if (api != null) api.close(); }

    private static String job(User owner) throws Exception {
        return "jobs/" + api.expect(201, "POST", "jobs", owner, Map.of("title", "Ôn Java", "description", "Cần người dạy",
                "skillCode", "java", "workMode", "ONLINE", "requiredLevel", 0, "price", 10, "maxApplicants", 2,
                "deadline", Instant.now().plusSeconds(86400).toString())).get("id").asText();
    }
    private static String apply(User worker, String job) throws Exception {
        return "job-applications/" + api.expect(201, "POST", job + "/applications", worker,
                Map.of("revision", 0, "message", "Tôi nhận")).get("id").asText();
    }

    /** B02. Trước đây chủ tin hủy tài khoản thì đơn kẹt ở SUBMITTED và không rút được. */
    @Test void b02_pendingApplication_afterTheOwnerClosesTheAccount_isDecided() throws Exception {
        var owner = api.register("bug-owner");
        var worker = api.register("bug-worker");
        apply(worker, job(owner));
        api.expect(204, "POST", "account/close", owner, null);
        assertEquals("REJECTED", api.get("me/job-applications", worker).at("/items/0/status").asText());
    }

    /** B03. Nhận một người đã hủy tài khoản: tin khóa ở FILLED, người còn lại bị từ chối, không ai làm việc.
     *  Từ V42, hủy tài khoản thì đơn của mình tự rút. */
    @Test void b03_accept_applicantWhoClosedTheAccount_isRefused() throws Exception {
        var owner = api.register("bug-boss");
        var gone = api.register("bug-gone");
        String job = job(owner), letter = apply(gone, job);
        api.expect(204, "POST", "account/close", gone, null);
        api.refuse(409, "ALREADY_DECIDED", "POST", letter + "/accept", owner, null);
        assertEquals("OPEN", api.get(job, owner).get("state").asText());
    }

    /** R15. Request quá lớn từng được đọc hết vào bộ nhớ, kể cả khi chưa đăng nhập. Nay bị từ chối theo độ dài khai báo. */
    @Test void r15_hugeBody_withoutLogin_isRefusedBeforeItIsRead() throws Exception {
        String size = "\r\nContent-Length: 1000000000";
        for (String head : List.of("POST /api/v1/auth/login HTTP/1.1" + size,
                "PUT /api/v1/profile/me HTTP/1.1\r\nContent-Type: application/x-www-form-urlencoded" + size,
                "POST /api/v1/contracts/1/file HTTP/1.1" + size, "POST /api/v1/credentials HTTP/1.1" + size,
                "POST /api/v1/auth/login HTTP/1.1\r\nTransfer-Encoding: chunked"))
            try (var socket = new Socket("127.0.0.1", api.app.getWebServer().getPort())) {
                socket.setSoTimeout(5000); // chỉ gửi phần đầu, máy chủ nào chờ đọc thân thì hết giờ ở đây
                socket.getOutputStream().write((head + "\r\nHost: localhost\r\n\r\n").getBytes());
                assertEquals("HTTP/1.1 413", new String(socket.getInputStream().readNBytes(12)), head);
            }
    }

    /** R15. Người đã đăng nhập từng gửi được vài trăm tệp cùng lúc, mỗi tệp chiếm 5 MB bộ nhớ. Nay mỗi người 2 tệp. */
    @Test void r15_thirdUploadAtOnce_isRefusedOnlyForThatMember() throws Exception {
        var busy = api.register("bug-busy");
        byte[] pdf = RegressionTest.heavyPdf(1);
        var hanging = new ArrayList<Socket>(); // khai báo 1000 byte nhưng chưa gửi byte nào
        try {
            for (int i = 0; i < 2; i++) {
                var socket = new Socket("127.0.0.1", api.app.getWebServer().getPort());
                socket.getOutputStream().write(("POST /api/v1/credentials/preview HTTP/1.1\r\nHost: localhost\r\nAuthorization: Bearer "
                        + busy.jwt() + "\r\nContent-Type: multipart/form-data; boundary=x\r\nContent-Length: 1000\r\n\r\n").getBytes());
                hanging.add(socket);
            }
            Thread.sleep(500);
            assertEquals("UPLOAD_BUSY", api.upload(429, busy, pdf, "a.pdf", "application/pdf").get("code").asText());
            api.upload(201, api.register("bug-calm"), pdf, "a.pdf", "application/pdf");
        } finally {
            for (var socket : hanging) socket.close();
        }
        Thread.sleep(500);
        api.upload(201, busy, pdf, "a.pdf", "application/pdf");
    }

    /** R10. Mỗi ngày lưu được 20 chứng chỉ. Hai tệp gửi cùng lúc ở lượt thứ 20 thì chỉ một tệp được lưu. */
    @Test void r10_certificateNumberTwentyOneInADay_isRefused() throws Exception {
        var owner = api.register("bug-quota");
        byte[] pdf = RegressionTest.heavyPdf(1);
        for (int i = 0; i < 19; i++) api.upload(201, owner, pdf, "a.pdf", "application/pdf");
        var saved = new ArrayList<CompletableFuture<Boolean>>();
        for (int i = 0; i < 2; i++) saved.add(CompletableFuture.supplyAsync(() -> {
            try { api.upload(201, owner, pdf, "a.pdf", "application/pdf"); return true; }
            catch (AssertionError refused) { return false; }
            catch (Exception e) { throw new IllegalStateException(e); }
        }));
        assertNotEquals(saved.get(0).join(), saved.get(1).join());
        assertEquals("TOO_MANY_UPLOADS", api.upload(429, owner, pdf, "a.pdf", "application/pdf").get("code").asText());
        assertEquals(20, api.get("credentials/me?size=50", owner).get("items").size());
    }

    /** U01. Lỗi do Spring bắt từng trả JSON khác dạng, giao diện không đọc được mã lỗi. */
    @Test void u01_errorsFoundBySpring_haveACodeAndAMessage() throws Exception {
        var user = api.register("bug-errors");
        api.refuse(400, "BAD_REQUEST", "GET", "credentials/" + user.id() + "/review/hints", user, null); // thiếu page
        api.refuse(400, "INVALID_PARAMETER", "GET", "credentials/khong-phai-uuid", user, null);
        api.refuse(400, "INVALID_JSON", "POST", "jobs", user, "{");
        api.refuse(404, "NOT_FOUND", "GET", "khong-co-duong-nay", user, null);
        api.refuse(405, "METHOD_NOT_ALLOWED", "DELETE", "jobs", user, null);
        api.refuse(415, "UNSUPPORTED_MEDIA_TYPE", "POST", "credentials", user, Map.of());
        assertEquals("INVALID_FILE", api.upload(400, user, RegressionTest.heavyPdf(1), "a.png", "application/pdf").get("code").asText());
        assertEquals("FILE_TOO_LARGE", api.upload(413, user, new byte[5 * 1024 * 1024 + 1], "a.pdf", "application/pdf").get("code").asText());
    }

    /** R16. Byte 0 trong tham số từng làm PostgreSQL báo lỗi và API trả 500. */
    @Test void r16_nulByteInAParameter_isTheCallersMistake() throws Exception {
        api.refuse(400, "INVALID_TEXT", "GET", "escrows?state=%00", api.register("bug-nul"), null);
    }

    /** R03. Trong lúc dựng một PDF nặng, ứng dụng không được giữ kết nối database nào. */
    @Test void r03_renderingAHeavyPdf_holdsNoDatabaseConnection() throws Exception {
        var owner = api.register("bug-heavy");
        byte[] heavy = RegressionTest.heavyPdf(500_000);
        String path = "credentials/" + api.upload(201, owner, heavy, "nang.pdf", "application/pdf").get("id").asText();
        var pool = api.app.getBean("businessPool", HikariDataSource.class).getHikariPoolMXBean();
        var routes = Map.of("GET " + path + "/preview", "", "GET " + path + "/review/hints?page=1", "",
                "POST " + path + "/review/draft", Map.of("revision", 0, "pages", List.of(List.of())));
        for (var route : routes.entrySet()) {
            String[] part = route.getKey().split(" ", 2);
            var body = route.getValue() instanceof String ? null : route.getValue();
            var call = CompletableFuture.supplyAsync(() -> {
                try { return api.call(part[0], part[1], owner, body).statusCode(); }
                catch (Exception e) { throw new IllegalStateException(e); }
            });
            Thread.sleep(2000); // dựng ảnh kéo dài 5 giây rồi bị dừng
            assertFalse(call.isDone(), route.getKey());
            assertEquals(0, pool.getActiveConnections(), route.getKey());
            assertEquals(400, call.get(), route.getKey());
        }
    }

    /** R04. Xem chia sẻ và kiểm tra chứng thực cùng lúc từng làm hai nhóm kết nối chờ nhau, trả 500 sau 5 giây. */
    @Test void r04_sharedProfileAndProofChecksTogether_allSucceed() throws Exception {
        var admin = api.login("admin1@example.test", TestApi.PASSWORD);
        var owner = api.register("bug-pools");
        String path = shared(owner, admin);
        var calls = new ArrayList<CompletableFuture<Integer>>();
        try (var threads = Executors.newFixedThreadPool(60)) {
            for (int i = 0; i < 60; i++) {
                String route = i % 2 == 0 ? "profiles/" + owner.id() + "/credentials" : path + "/proof";
                calls.add(CompletableFuture.supplyAsync(() -> {
                    try { return api.call("GET", route, owner, null).statusCode(); }
                    catch (Exception e) { throw new IllegalStateException(e); }
                }, threads));
            }
        }
        assertEquals(List.of(200), calls.stream().map(CompletableFuture::join).distinct().toList());
        long sequence = api.get(path + "/proof", owner).get("sequence").asLong();
        api.expect(200, "POST", path + "/proof", admin, TestApi.proof(sequence, "REVOKE", "Kết thúc thử"));
    }

    /** Chứng chỉ đã ký và đang chia sẻ trên hồ sơ công khai. Trả về "credentials/{id}". */
    private static String shared(User owner, User admin) throws Exception {
        String path = api.approved(owner, admin, RegressionTest.heavyPdf(1));
        var issued = api.expect(200, "POST", path + "/proof", admin, TestApi.proof(0, "ISSUE", ""));
        api.expect(200, "PUT", path + "/sharing", owner, Map.of("credentialId", issued.get("credentialId").asText(),
                "revision", 1, "expectedSequence", issued.get("sequence").asLong(), "expectedChange", 0));
        return path;
    }

    /** S07. Thành viên có từ V7 chưa có tài khoản nên không đăng nhập được. ops/link-member.sql nối họ với email. */
    @Test void s07_memberFromV7_linkedToAnEmail_setsTheirOwnPassword() throws Exception {
        String id = UUID.randomUUID().toString(), email = "tu-v7-" + id + "@example.test";
        api.db.update("insert into tb.member(id) values (?::uuid)", id);
        api.db.execute(Files.readString(Path.of("ops/link-member.sql"))
                .replace(":'member'", "'" + id + "'").replace(":'email'", "'" + email.toUpperCase() + "'"));
        api.refuse(401, "INVALID_CREDENTIALS", "POST", "auth/login", null, Map.of("email", email, "password", "!"));
        api.expect(202, "POST", "auth/password/forgot", null, Map.of("email", email));
        api.expect(204, "POST", "auth/password/reset", null, Map.of("token", TestApi.resetMail(email), "password", TestApi.PASSWORD));
        assertEquals(id, api.login(email, TestApi.PASSWORD).id());
    }

    /** S02. Mở lại tài khoản thì chứng chỉ từng tự hiện lại trên hồ sơ công khai mà chủ không hề bật. */
    @Test void s02_reopenedAccount_doesNotShareCertificatesByItself() throws Exception {
        var admin = api.login("admin1@example.test", TestApi.PASSWORD);
        var owner = api.register("bug-share");
        String path = shared(owner, admin), publicList = "profiles/" + owner.id() + "/credentials";
        assertEquals(1, api.get(publicList, admin).get("items").size());
        api.expect(204, "POST", "account/close", owner, null);
        api.expect(202, "POST", "auth/password/forgot", null, Map.of("email", owner.email()));
        api.expect(204, "POST", "auth/password/reset", null, Map.of("token", TestApi.resetMail(owner.email()), "password", TestApi.PASSWORD));
        owner = api.login(owner.email(), TestApi.PASSWORD);
        assertEquals(0, api.get(publicList, admin).get("items").size());
        var setting = api.get(path + "/sharing", owner);
        assertFalse(setting.get("enabled").asBoolean());
        assertEquals(2, setting.get("change").asInt()); // lịch sử chia sẻ còn nguyên, thêm một dòng tắt
    }
}
