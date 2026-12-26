package vn.edu.timebank.bugs;

import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.edu.timebank.support.TestApi;
import vn.edu.timebank.support.TestApi.User;

import static org.junit.jupiter.api.Assertions.*;

/** Phần cần PostgreSQL của KnownBugsTest. Xem ghi chú ở lớp đó. */
@EnabledIfSystemProperty(named = "timebank.test.bugs", matches = "true")
@EnabledIfSystemProperty(named = "timebank.test.identity", matches = "true")
class KnownBugsHttpTest {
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

    /** B02. Chủ tin tự đóng tin thì đơn thành REJECTED, nhưng hủy tài khoản thì đơn kẹt ở SUBMITTED và không rút được. */
    @Test void b02_pendingApplication_afterTheOwnerClosesTheAccount_isDecided() throws Exception {
        var owner = api.register("bug-owner");
        var worker = api.register("bug-worker");
        apply(worker, job(owner));
        api.expect(204, "POST", "account/close", owner, null);
        assertEquals("REJECTED", api.get("me/job-applications", worker).at("/items/0/status").asText());
    }

    /** B03. Nhận một người đã hủy tài khoản: tin khóa ở FILLED, người còn lại bị từ chối, không ai làm việc. */
    @Test void b03_accept_applicantWhoClosedTheAccount_isRefused() throws Exception {
        var owner = api.register("bug-boss");
        var gone = api.register("bug-gone");
        String job = job(owner), letter = apply(gone, job);
        api.expect(204, "POST", "account/close", gone, null);
        int status = api.call("POST", letter + "/accept", owner, null).statusCode();
        assertTrue(status >= 400 && status < 500, "Chủ tin vẫn nhận được người đã hủy tài khoản: " + status);
        assertEquals("OPEN", api.get(job, owner).get("state").asText());
    }
}
