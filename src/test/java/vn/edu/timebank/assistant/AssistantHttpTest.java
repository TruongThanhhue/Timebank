package vn.edu.timebank.assistant;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.timebank.TimeBankApplication;
import vn.edu.timebank.assistant.adapter.out.ai.HttpMeaning;
import vn.edu.timebank.assistant.adapter.out.jdbc.JdbcData;
import static org.junit.jupiter.api.Assertions.*;

/** F10 qua HTTP thật với PostgreSQL thật, chỉ có AI là giả. Chỉ chạy với DB tạm của tools/identity.ps1. */
@EnabledIfSystemProperty(named = "timebank.test.identity", matches = "true")
class AssistantHttpTest {
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static FakeAiServer ai;
    private static ServletWebServerApplicationContext app;
    private static String base;
    private static JdbcTemplate db;
    private record User(String id, String jwt) {}

    @BeforeAll static void start() throws Exception {
        assertEquals("tb_app_test", System.getenv("BUSINESS_DB_USER"));
        assertTrue(System.getenv("BUSINESS_DB_URL").startsWith("jdbc:postgresql://127.0.0.1:"));
        ai = new FakeAiServer();
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(TimeBankApplication.class).run("--server.port=0",
                "--logging.level.root=ERROR", "--spring.main.banner-mode=off", "--timebank.ai.url=" + ai.url(), "--timebank.ai.enabled=true", "--timebank.ai.key=thu");
        base = "http://127.0.0.1:" + app.getWebServer().getPort() + "/api/v1/";
        db = app.getBean("businessJdbc", JdbcTemplate.class);
    }
    @AfterAll static void stop() { if (app != null) app.close(); if (ai != null) ai.close(); }
    @BeforeEach void clean() { ai.requests.clear(); ai.replies.clear(); }

    private static JsonNode expect(int status, String method, String route, User user, Object body) throws Exception {
        var req = HttpRequest.newBuilder(URI.create(base + route)).timeout(Duration.ofSeconds(20)).header("Content-Type", "application/json");
        if (user != null) req.header("Authorization", "Bearer " + user.jwt());
        var data = body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body instanceof String s ? s : FakeAiServer.JSON.writeValueAsString(body));
        var res = HTTP.send(req.method(method, data).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(status, res.statusCode(), method + " " + route + " " + res.body());
        return res.body().isEmpty() ? null : FakeAiServer.JSON.readTree(res.body());
    }
    /** Thành viên mới đã xác minh email nên có 50 coin. */
    private static User member() throws Exception {
        var login = Map.of("email", "f10-" + UUID.randomUUID() + "@example.test", "password", "TimeBank123!");
        String id = expect(201, "POST", "auth/register", null, login).get("memberId").asText();
        db.queryForList("SELECT tb.confirm_email(?::uuid)", id);
        return new User(id, expect(200, "POST", "auth/login", null, login).get("accessToken").asText());
    }
    private static JsonNode ask(User user, String question) throws Exception {
        var body = new HashMap<String, Object>(Map.of("question", question));
        return expect(200, "POST", "assistant", user, body);
    }
    private static List<String> titles(JsonNode reply) { return reply.get("cards").findValuesAsText("title"); }

    @Test void privateMarkerStaysOutOfAiAndHistory() throws Exception {
        var user = member();
        String marker = "qamarker";
        ai.calls("none", Map.of());
        var body = FakeAiServer.JSON.writeValueAsString(Map.of("question", "Bearer " + marker));
        var req = HttpRequest.newBuilder(URI.create(base + "assistant"))
            .timeout(Duration.ofSeconds(20)).header("Content-Type", "application/json")
            .header("Authorization", "Bearer " + user.jwt())
            .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        var res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
        assertTrue(Set.of(200, 400, 422).contains(res.statusCode()), "HTTP " + res.statusCode());
        assertFalse(ai.requests.stream().anyMatch(r -> r.toString().contains(marker)),
                "Nội dung được coi là riêng tư vẫn tới dịch vụ AI giả.");
        var threads = expect(200, "GET", "assistant/threads", user, null);
        for (var item : threads) {
            var h = expect(200, "GET", "assistant/threads/" + item.path("id").asText(), user, null);
            assertFalse(h.toString().contains(marker), "Lưu nội dung riêng tư vào lịch sử.");
        }
    }

    @Test void july24IsADateWhenAYearIsSpecified() throws Exception {
        var user = member();
        int year = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).getYear() + 1;
        var expected = "24/07/" + year;
        var padded = ask(user, "Tìm việc Java vào ngày 24/07/" + year);
        var shortMonth = ask(user, "Tìm việc Java vào ngày 24/7/" + year);
        assertTrue(padded.path("filters").toString().contains(expected), "Mất bộ lọc 24/07.");
        assertTrue(shortMonth.path("filters").toString().contains(expected), "Mất bộ lọc 24/7.");
        assertEquals(padded.path("filters"), shortMonth.path("filters"));
    }

    @Test void onlyMembersMayAsk() throws Exception {
        expect(401, "POST", "assistant", null, "{\"question\":\"ký quỹ là gì\"}");
        var user = member();
        for (String bad : List.of("{\"question\":\"a\",\"previous\":null}", "{\"question\":\"a\",\"member\":1}", "{"))
            assertEquals("INVALID_JSON", expect(400, "POST", "assistant", user, bad).get("code").asText());
        assertEquals("INVALID_QUESTION", expect(400, "POST", "assistant", user, "{\"question\":\"  \"}").get("code").asText());
        assertEquals(0, ai.requests.size());                                    // câu hỏng thì không tốn tiền gọi AI
    }

    @Test void privateLookupsStayLocal() throws Exception {
        var me=member();
        ai.calls("wallet", Map.of()).says("Ví của bạn có 9999 coin.");
        var reply=ask(me,"Ví của tôi");
        assertTrue(reply.get("answer").asText().startsWith("Ví của bạn có 50 coin, đang ký quỹ 0 coin"),reply.toString());
        assertFalse(reply.get("ai").asBoolean());
        assertEquals(0,ai.requests.size());
        String route="assistant/threads/"+reply.get("threadId").asText();
        var other=member();
        expect(404,"GET",route,other,null);
        expect(404,"DELETE",route,other,null);
        assertFalse(expect(200,"GET",route,me,null).toString().contains("50 coin"));
        expect(204,"DELETE",route,me,null);
        expect(404,"GET",route,me,null);
    }

    @Test void rulesStayVerbatimAndNeverExposeTheWallet() throws Exception {
        var user=member();
        ai.calls("wallet",Map.of()).says("Đăng tin và ứng tuyển mất phí 4%.");
        var reply=ask(user,"TimeBank thu phí bao nhiêu?");
        assertTrue(reply.path("answer").asText().contains("không mất phí"),reply.toString());
        assertFalse(reply.toString().contains("Ví của bạn có"));
        assertEquals("HELP",reply.at("/cards/0/kind").asText());
        assertTrue(ask(user,"phạthủykèo bnhiu").get("answer").asText().contains("10%"));
    }

    @Test void theAiChoosesWhichPublishedAnswerIsShown() throws Exception {
        var user=member();
        var topics=db.queryForList("SELECT title FROM tb.help_doc ORDER BY title",String.class);
        int right=topics.indexOf("Quên mật khẩu hoặc bị khóa đăng nhập thì làm sao?")+1;
        ai.calls("help",Map.of("topic",right));
        var reply=ask(user,"Trời ơi, mà nhập sai nhiều thế này?");
        assertEquals("Quên mật khẩu hoặc bị khóa đăng nhập thì làm sao?|true",titles(reply).get(0)+"|"+reply.get("ai").asBoolean());
        assertEquals(1,ai.requests.size());
        assertTrue(ai.requests.get(0).at("/messages/0/content").asText().contains(right+". Quên mật khẩu hoặc bị khóa đăng nhập thì làm sao?"));
        ai.calls("help",Map.of("topic",999));                                   // số bịa thì giữ kết quả của máy
        assertFalse(ask(user,"Trời ơi, mà nhập sai nhiều thế này?").get("ai").asBoolean());
    }

    @Test void helpWorksWhenTheAiIsDown() throws Exception {
        var user = member();
        var reply = ask(user, "phạthủykèo bnhiu");                              // máy chủ giả trả lỗi 500
        assertEquals("Phạt hủy kèo bao nhiêu?", titles(reply).get(0));
        assertTrue(reply.get("answer").asText().contains("10%"));
        assertFalse(reply.get("ai").asBoolean());
        assertTrue(ask(user, "thời tiết Hà Nội").get("answer").asText().startsWith("Mình chưa có dữ liệu"));
        assertEquals("Bạn chưa có hợp đồng nào đang mở.", ask(user, "hợp đồng của tôi").get("answer").asText());
        assertEquals("GIFTS", ask(user, "có quà gì đổi được").at("/cards/0/kind").asText());
    }

    @Test void onlyJobsICanApplyForAreSuggested() throws Exception {
        var owner = member(); var worker = member();
        var body = Map.of("title", "Phiên dịch tiếng Phần Lan <b>", "description", "Dịch thư mời", "skillCode", "english", "workMode", "ONLINE",
                "requiredLevel", 0, "price", 37, "maxApplicants", 5, "deadline", Instant.now().plusSeconds(86400).toString());
        String id = expect(201, "POST", "jobs", owner, body).get("id").asText();
        String question = "tìm việc dịch phần lan online";
        var card = ask(worker, question).at("/cards/0");
        assertEquals("JOBS|" + id + "|Phiên dịch tiếng Phần Lan <b>", card.get("kind").asText() + "|" + card.get("id").asText() + "|" + card.get("title").asText());
        assertTrue(card.get("note").asText().contains("Trực tuyến • 37 coin"), card.toString());
        assertFalse(titles(ask(worker, question + " dưới 30 coin")).contains("Phiên dịch tiếng Phần Lan <b>"));
        assertFalse(titles(ask(worker, "tìm việc dịch phần lan offline")).contains("Phiên dịch tiếng Phần Lan <b>"));
        assertFalse(titles(ask(owner, question)).contains("Phiên dịch tiếng Phần Lan <b>"));    // tin của chính mình
        expect(200, "POST", "jobs/" + id + "/close?revision=0", owner, null);
        assertFalse(titles(ask(worker, question)).contains("Phiên dịch tiếng Phần Lan <b>"));   // tin đã đóng
    }

    @Test void onlyAnOwnerCanSetAShiftAndTheWorkerMustBeFreeForTheEntireShift() throws Exception {
        var owner=member(); var worker=member();
        var start=LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(2).atTime(19,0).toInstant(ZoneOffset.ofHours(7));
        var job=Map.of("title","Ca Java tối","description","Ôn bài","skillCode","java","workMode","ONLINE",
            "requiredLevel",0,"price",45,"maxApplicants",5,"deadline",start.minusSeconds(3600).toString());
        String id=expect(201,"POST","jobs",owner,job).get("id").asText();
        String slot="assistant/jobs/"+id+"/slot";
        var when=Map.of("start",start.toString(),"end",start.plusSeconds(3600).toString());
        expect(400,"PUT",slot,worker,when);
        assertTrue(expect(200,"GET",slot,owner,null).get("start").isNull());
        expect(204,"PUT",slot,owner,when);
        assertEquals(start,Instant.parse(expect(200,"GET",slot,owner,null).get("start").asText()));
        assertTrue(expect(200,"GET",slot,worker,null).get("start").isNull());    // chỉ chủ tin xem lại được ca đã đặt
        String question="Tìm việc Java theo lịch rảnh từ 19h đến 20h";
        assertEquals("NO_CALENDAR",ask(worker,question).path("status").asText());
        expect(201,"POST","scheduling/availability",worker,Map.of("startsAt",start.toString(),
                "endsAt",start.plusSeconds(3600).toString(),"busy",false));
        var first=ask(worker,question);
        assertEquals(id,first.at("/cards/0/id").asText(),first.toString());
        var next=Map.of("question","Ký quỹ là gì?","threadId",first.get("threadId").asText(),"revision",1);
        assertEquals("HELP",expect(200,"POST","assistant",worker,next).at("/cards/0/kind").asText());
        expect(409,"POST","assistant",worker,next);
        expect(404,"POST","assistant",owner,next);
        var cheaper=expect(200,"POST","assistant",worker,Map.of("question","Dưới 45 coin","threadId",next.get("threadId"),"revision",2));
        assertEquals("NO_MATCH",cheaper.path("status").asText());
        assertTrue(cheaper.get("filters").toString().contains("19:00"));
        expect(201,"POST","scheduling/availability",worker,Map.of("startsAt",start.plusSeconds(1800).toString(),
                "endsAt",start.plusSeconds(2700).toString(),"busy",true));
        assertEquals("NO_MATCH",ask(worker,question).path("status").asText());
        expect(204,"DELETE",slot,owner,null);
        assertFalse(titles(ask(worker,"Tìm việc Java từ 19h đến 20h")).contains("Ca Java tối"));
    }

    @Test void teacherVisibilityIsExplicitAndCanBeWithdrawn() throws Exception {
        var teacher=member(); var student=member();
        var offer=new HashMap<String,Object>(Map.of("skill","java","title","Học Java","mode","ONLINE",
            "price",32,"published",true,"teaching",false));
        String path="assistant/offers", question="Tìm người dạy Java";
        expect(400,"PUT",path,teacher,offer);
        expect(200,"POST","profile/me/skills",teacher,Map.of("skillCode","java","level",1));
        expect(204,"PUT",path,teacher,offer);
        assertTrue(titles(ask(student,question)).isEmpty());
        offer.put("teaching",true);
        expect(204,"PUT",path,teacher,offer);
        assertEquals(1,expect(200,"GET",path,teacher,null).size());
        assertEquals(teacher.id(),ask(student,question).at("/cards/0/id").asText());
        assertTrue(titles(ask(student,question+" Junior")).isEmpty());
        String easy=UUID.randomUUID().toString();                                // F10-10: "việc Java Senior" không ra tin không yêu cầu cấp
        expect(201,"POST","jobs",teacher,Map.of("title","Kèm Java Zulu "+easy,"description","Ôn bài","skillCode","java","workMode","ONLINE",
            "requiredLevel",0,"price",30,"maxApplicants",5,"deadline",Instant.now().plusSeconds(86400).toString()));
        assertTrue(titles(ask(student,"Tìm việc Java Zulu")).contains("Kèm Java Zulu "+easy));
        assertEquals("NO_MATCH",ask(student,"Tìm việc Java Zulu Senior").get("status").asText());
        assertTrue(titles(ask(teacher,question)).isEmpty());
        offer.put("published",false);
        expect(204,"PUT",path,teacher,offer);
        assertTrue(titles(ask(student,question)).isEmpty());
    }

    @Test void countsAllOpenSubmissionsAndWarnsWhenTheDailyQuotaIsUsed() throws Exception {
        var owner=member(); var first=member(); var second=member();
        for(int i=0;i<8;i++) {
            var job=Map.of("title","Luyện Python "+i,"description","Bài tập cơ bản","skillCode","python",
                "workMode","ONLINE","requiredLevel",0,"price",20,"maxApplicants",5,
                "deadline",Instant.now().plusSeconds(86400).toString());
            String path="jobs/"+expect(201,"POST","jobs",owner,job).get("id").asText();
            if (i==7) {
                var reply=ask(first,"Tìm việc Python");
                assertTrue(reply.get("answer").asText().contains("hết lượt ứng tuyển"),reply.toString());
                assertTrue(titles(reply).contains("Luyện Python 7"));
                expect(200,"POST",path+"/close?revision=0",owner,null);
            } else {
                var worker=i<5?first:second;
                String request=expect(201,"POST",path+"/applications",worker,Map.of("revision",0,"message","Mình có thể hỗ trợ.")).get("id").asText();
                expect(200,"POST","job-applications/"+request+"/accept",owner,null);
            }
        }
        var result=ask(owner,"Hợp đồng của tôi");
        assertTrue(result.get("answer").asText().contains("7 hồ sơ"),result.toString());
        assertEquals(6,result.get("cards").size());
    }

    @Test void everyReadIsAReadOnlyTransaction() {
        assertTrue(JdbcData.class.getAnnotation(Transactional.class).readOnly());
        var tx = new TransactionTemplate(app.getBean("businessTx", PlatformTransactionManager.class));
        tx.executeWithoutResult(t -> { t.setRollbackOnly(); db.update("UPDATE tb.member_profile SET open_to_work=open_to_work"); });
        tx.setReadOnly(true);                                                   // cùng lệnh đó, giao dịch chỉ đọc thì PostgreSQL từ chối
        var error = assertThrows(DataAccessException.class, () -> tx.executeWithoutResult(t -> db.update("UPDATE tb.member_profile SET open_to_work=open_to_work")));
        assertTrue(error.getMessage().contains("read-only transaction"), error.getMessage());
    }

    @Test void questionsAreLimitedPerMember() throws Exception {
        var user = member();
        int refused = 0;
        for (int i = 0; i < 21; i++) {                                          // 21 câu trải trên nhiều nhất 2 phút: luôn có câu bị chặn
            var req = HttpRequest.newBuilder(URI.create(base + "assistant")).header("Content-Type", "application/json").header("Authorization", "Bearer " + user.jwt())
                    .POST(HttpRequest.BodyPublishers.ofString("{\"question\":\"phí\"}")).build();
            var res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() == 429) { refused++; assertTrue(res.body().contains("ASSISTANT_LIMIT")); } else assertEquals(200, res.statusCode());
        }
        assertTrue(refused >= 1, "không bị chặn");
        ask(member(), "phí");                                                   // người khác vẫn hỏi được
    }

    @Timeout(60) @Test void textsAreTurnedIntoVectorsOnce() throws Exception {
        try (var server = new FakeAiServer()) {
            server.vectors = true;
            var meaning = new HttpMeaning(server.url(), "thu-f10", "", db);
            meaning.index();
            assertEquals(0, db.queryForObject("SELECT count(*) FROM tb.embedding_queue WHERE model IS DISTINCT FROM 'thu-f10'", Integer.class));
            int batches = server.requests.size();
            assertTrue(batches > 1 && server.requests.stream().allMatch(r -> r.get("input").size() <= 16));
            meaning.index();                                                    // đã có vector thì không làm lại
            assertEquals(batches, server.requests.size());
            server.vectors = false;                                             // máy chủ embedding hỏng: dừng, không lặp vô hạn
            new HttpMeaning(server.url(), "khac-f10", "", db).index();
            assertEquals(batches + 1, server.requests.size());
        }
    }
}
