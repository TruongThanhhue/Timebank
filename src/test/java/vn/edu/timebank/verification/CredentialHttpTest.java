package vn.edu.timebank.verification;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataAccessException;
import vn.edu.timebank.verification.application.port.in.VerifiedJobs;
import vn.edu.timebank.TimeBankApplication;

import static java.net.http.HttpRequest.BodyPublishers.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "timebank.test.identity", matches = "true")
class CredentialHttpTest {
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final ObjectMapper JSON = new ObjectMapper();
    private static ServletWebServerApplicationContext app;
    private static JdbcTemplate db;
    private static String base, owner, other, admin;

    @BeforeAll static void start() throws Exception {
        assertEquals("tb_app_test", System.getenv("BUSINESS_DB_USER"));
        assertTrue(System.getenv("BUSINESS_DB_URL").startsWith("jdbc:postgresql://127.0.0.1:"));
        app = (ServletWebServerApplicationContext) new SpringApplicationBuilder(TimeBankApplication.class)
                .run("--server.port=0", "--logging.level.root=WARN", "--spring.main.banner-mode=off");
        base = "http://127.0.0.1:" + app.getWebServer().getPort() + "/api/v1/";
        db = app.getBean("businessJdbc", JdbcTemplate.class);
        owner = account("files-a@example.test", true);
        other = account("files-b@example.test", true);
        admin = account("admin1@example.test", false);
    }

    @AfterAll static void stop() { if (app != null) app.close(); }

    private static String account(String email, boolean create) throws Exception {
        String json = JSON.writeValueAsString(Map.of("email", email, "password", "TrangThai123"));
        if (create) send(request("auth/register", null).header("Content-Type","application/json").POST(ofString(json)), 201);
        return JSON.readTree(send(request("auth/login", null).header("Content-Type","application/json")
                .POST(ofString(json)), 200).body()).get("accessToken").asText();
    }

    private static HttpRequest.Builder request(String path, String jwt) {
        var builder = HttpRequest.newBuilder(URI.create(base + path)).timeout(java.time.Duration.ofSeconds(25));
        return jwt == null ? builder : builder.header("Authorization", "Bearer " + jwt);
    }

    private static HttpResponse<byte[]> send(HttpRequest.Builder builder, int expected) throws Exception {
        var result = HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(expected, result.statusCode(), result.uri().getPath());
        return result;
    }

    private static JsonNode get(String path, String jwt) throws Exception {
        return JSON.readTree(send(request(path, jwt), 200).body());
    }

    private static String field(String key, String value) {
        return "--TbForm\r\nContent-Disposition: form-data; name=\"" + key + "\"\r\n\r\n" + value + "\r\n";
    }

    private static HttpRequest.Builder upload(String path, String jwt, byte[] file, String filename, String type,
                                              String skill, int level) {
        return upload(path, jwt, file, filename, type, skill, level, "Chứng chỉ thử");
    }

    private static HttpRequest.Builder upload(String path, String jwt, byte[] file, String filename, String type,
                                              String skill, int level, String title) {
        String fields = field("title", title) + field("skillCode", skill) + field("level", ""+level)
                + field("ownerId", UUID.randomUUID().toString())
                + "--TbForm\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + filename
                + "\"\r\nContent-Type: " + type + "\r\n\r\n";
        return request(path, jwt).header("Content-Type", "multipart/form-data; boundary=TbForm")
                .POST(concat(ofString(fields), ofByteArray(file), ofString("\r\n--TbForm--\r\n")));
    }

    private static JsonNode post(String path, String jwt, String payload, int expected) throws Exception {
        return JSON.readTree(send(request(path, jwt).header("Content-Type", "application/json")
                .POST(ofString(payload)), expected).body());
    }

    @Test void reviewRequiresOwnerConfirmationAndAnotherAdmin() throws Exception {
        byte[] pdf = FileProtectionTest.pdf(2);
        var item = JSON.readTree(send(upload("credentials", owner, pdf, "review.pdf",
                "application/pdf", "java", 2, "Hồ sơ hai trang"), 201).body());
        String path = "credentials/" + item.get("id").asText() + "/review";
        assertEquals("NEW", get(path,owner).get("state").asText());
        send(request(path,null),401);
        send(request(path,other),404);
        send(request(path+"/hints?page=1",admin),403);
        String draft = """
                {"revision":0,"pages":[[{"x":0,"y":0,"right":40,"bottom":40}],[]]}
                """;
        post(path+"/draft", other, draft,404);
        post(path+"/draft", admin, draft,403);
        post(path+"/draft", owner, draft.replace(",[]",""),400);
        post(path+"/draft", owner, draft.replace("],[]", "],[{\"x\":-1,\"y\":0,\"right\":40,\"bottom\":40}]"),400);
        assertEquals(0, get(path,owner).get("revision").asInt());
        assertEquals("DRAFT",post(path+"/draft",owner,draft,200).get("state").asText());
        post(path+"/draft",owner,draft,409);
        String page = path+"/1/pages/";
        var rendered = send(request(page+1,owner),200);
        var image = ImageIO.read(new java.io.ByteArrayInputStream(rendered.body()));
        assertEquals(java.awt.Color.BLACK.getRGB(), image.getRGB(10,10));
        assertEquals(java.awt.Color.WHITE.getRGB(), image.getRGB(41,41));
        post(path+"/submit",owner,"{\"revision\":1,\"allPagesChecked\":true}",400);
        send(request(page+2,owner),200);
        send(request(page+3,owner),400);
        send(request(page+1,admin),403);
        send(request(page+1,other),404);
        String confirm = "{\"revision\":1,\"allPagesChecked\":true}";
        post(path+"/submit",owner,confirm.replace("true","false"),400);
        post(path+"/submit",admin,confirm,403);
        assertEquals("PENDING",post(path+"/submit",owner,confirm,200).get("state").asText());
        post(path+"/submit",owner,confirm,409);
        assertArrayEquals(rendered.body(), send(request(page+1,admin),200).body());
        assertTrue(get(path,admin).get("canReview").asBoolean());
        String decision = """
                {"revision":1,"evidenceOk":true,"imageOk":false,"issuer":"Demo",
                 "validUntil":"2099-12-31","feedback":"Che mã số"}
                """;
        post(path+"/decision",owner,decision,403);
        post(path+"/decision",admin,decision.replace("Che mã số",""),400);
        post(path+"/decision",admin,decision.replace("2099","2001"),400);
        post(path+"/decision",admin,decision,400);
        for (int i=1; i<=2; i++) {
            send(request(page+i,admin),200);
            send(request(page+i+"?original=true",admin),200);
        }
        assertEquals("RETURNED",post(path+"/decision",admin,decision,200).get("state").asText());
        assertEquals("Che mã số",get(path,owner).at("/decision/feedback").asText());
        assertTrue(get("me/notifications",owner).toString().contains("cần chỉnh sửa"));
        post(path+"/draft",owner,draft.replace(":0,",":1,"),200);
        send(request(page+1,owner),409);
        post(path+"/submit",owner,confirm.replace(":1,",":2,"),400);
        send(request(path+"/2/pages/1",owner),200);
        send(request(path+"/2/pages/2",owner),200);
        post(path+"/submit",owner,confirm.replace(":1,",":2,"),200);
        post(path+"/decision",admin,decision,409);
        String accept = decision.replace("false","true").replace(":1,",":2,").replace("Che mã số","");
        post(path+"/decision",admin,accept,400);
        for (int i=1; i<=2; i++) {
            send(request(path+"/2/pages/"+i,admin),200);
            send(request(path+"/2/pages/"+i+"?original=true",admin),200);
        }
        assertEquals("APPROVED",post(path+"/decision",admin,accept,200).get("state").asText());
        assertTrue(get("me/notifications",owner).toString().contains("đã được duyệt"));
        post(path+"/decision",admin,accept,409);
        String doc = "credentials/"+item.get("id").asText();
        assertEquals("PRIVATE",get(doc,owner).get("status").asText());
        var proof = post(doc+"/proof",admin,proofCommand(0,"ISSUE","").replace("\"revision\":1","\"revision\":2"),200);
        publish(doc,owner,proof,1,0,409);
        publish(doc,owner,proof,2,0,200);
        String list = "profiles/"+item.get("ownerId").asText()+"/credentials";
        var card = get(list,other).at("/items/0");
        String publicPage = list+"/"+card.get("shareId").asText()+"/pages/";
        assertEquals(2,card.get("pages").asInt());
        for (int i=1;i<=2;i++) {
            var bytes = send(request(publicPage+i,other),200);
            assertArrayEquals(send(request(path+"/2/pages/"+i,owner),200).body(),bytes.body());
            assertEquals("image/png",bytes.headers().firstValue("Content-Type").orElseThrow());
            assertTrue(bytes.headers().firstValue("Cache-Control").orElseThrow().contains("no-store"));
        }
        send(request(publicPage+3,other),404);
        send(request(path+"/2/pages/1?original=true",other),404);
        send(request(doc+"/original",other),404);
        send(request(doc+"/sharing",owner).DELETE(),200);
        send(request(publicPage+1,other),404);
        post(doc+"/proof",admin,proofCommand(proof.get("sequence").asLong(),"REVOKE","Kết thúc thử")
                .replace("\"revision\":1","\"revision\":2"),200);
    }

    private static String proofCommand(long seq, String action, String reason) throws Exception {
        return JSON.writeValueAsString(Map.of("revision",1,"expectedSequence",seq,"action",action,"reason",reason));
    }

    private static String approved(String name) throws Exception {
        var item = JSON.readTree(send(upload("credentials",owner,FileProtectionTest.pdf(1),
                "sign.pdf","application/pdf","java",2,name),201).body());
        String path = "credentials/"+item.get("id").asText();
        post(path+"/proof",admin,proofCommand(0,"ISSUE",""),409);
        post(path+"/review/draft",owner,"{\"revision\":0,\"pages\":[[]]}",200);
        send(request(path+"/review/1/pages/1",owner),200);
        post(path+"/review/submit",owner,"{\"revision\":1,\"allPagesChecked\":true}",200);
        send(request(path+"/review/1/pages/1",admin),200);
        send(request(path+"/review/1/pages/1?original=true",admin),200);
        post(path+"/review/decision",admin,"""
                {"revision":1,"evidenceOk":true,"imageOk":true,"issuer":"Học viện | Demo",
                 "validUntil":"2099-12-31","feedback":""}
                """,200);
        return path+"/proof";
    }

    private static JsonNode publish(String doc, String actor, JsonNode proof, int revision,
                                    long change, int expected) throws Exception {
        var payload = JSON.writeValueAsString(Map.of("credentialId",proof.get("credentialId").asText(),
                "revision",revision,"expectedSequence",proof.get("sequence").asLong(),"expectedChange",change));
        var response = send(request(doc+"/sharing",actor).header("Content-Type","application/json")
                .PUT(ofString(payload)),expected);
        return JSON.readTree(response.body());
    }

    @Test void onlyOwnerCanPublishAndOldLinksNeverReopen() throws Exception {
        String path = approved("Tiêu đề riêng tư"), doc = path.replace("/proof","");
        var member = get("profile/me",owner).get("memberId").asText();
        var profile = "profiles/"+member+"/credentials";
        var issued = post(path,admin,proofCommand(0,"ISSUE",""),200);
        send(request(profile,null),401);
        send(request(profile+"?page=-1",other),400);
        assertTrue(get(profile,other).get("items").isEmpty());
        assertFalse(get(doc+"/sharing",owner).get("enabled").asBoolean());
        send(request(doc+"/sharing",admin),404);
        publish(doc,other,issued,1,0,404);
        publish(doc,admin,issued,1,0,404);
        assertTrue(publish(doc,owner,issued,1,0,200).get("enabled").asBoolean());
        publish(doc,owner,issued,1,0,409);
        var card = get(profile,other).at("/items/0");
        assertEquals(7,card.size());
        assertEquals("java",card.get("skillCode").asText());
        assertEquals("2099-12-31",card.get("validUntil").asText());
        assertFalse(card.toString().contains("Tiêu đề riêng tư"));
        String suffix = "/"+card.get("shareId").asText()+"/pages/1";
        send(request(profile+suffix,null),401);
        send(request(profile+suffix,other),200);
        send(request("profiles/"+UUID.randomUUID()+"/credentials"+suffix,other),404);
        send(request(doc+"/sharing",other).DELETE(),404);
        send(request(doc+"/sharing",admin).DELETE(),404);
        send(request(doc+"/sharing",owner).DELETE(),200);
        send(request(doc+"/sharing",owner).DELETE(),200);
        assertTrue(get(profile,other).get("items").isEmpty());
        assertEquals("ACTIVE",get(path,owner).get("state").asText());
        assertEquals("PRIVATE",get(doc,owner).get("status").asText());
        publish(doc,owner,issued,1,0,409);
        publish(doc,owner,issued,1,2,200);
        send(request(profile+suffix,other),404);
        String second = profile+"/"+get(profile,other).at("/items/0/shareId").asText()+"/pages/1";
        var suspended = post(path,admin,proofCommand(issued.get("sequence").asLong(),"SUSPEND","Xem lại"),200);
        send(request(second,other),404);
        assertTrue(get(profile,other).get("items").isEmpty());
        publish(doc,owner,suspended,1,3,409);
        var resumed = post(path,admin,proofCommand(suspended.get("sequence").asLong(),"RESUME","Đủ điều kiện"),200);
        send(request(second,other),404);
        publish(doc,owner,issued,1,3,409);
        publish(doc,owner,resumed,1,3,200);
        String third = profile+"/"+get(profile,other).at("/items/0/shareId").asText()+"/pages/1";
        send(request(third,other),200);
        post(path,admin,proofCommand(resumed.get("sequence").asLong(),"REVOKE","Thu hồi"),200);
        send(request(third,other),404);
        assertTrue(get(profile,other).get("items").isEmpty());
    }

    @Test void ownerCanWithdrawEvenIfProofVerificationIsUnavailable() throws Exception {
        String path = approved("Dừng chia sẻ"), doc = path.replace("/proof","");
        var issued = post(path,admin,proofCommand(0,"ISSUE",""),200);
        publish(doc,owner,issued,1,0,200);
        var profile = "profiles/"+get("profile/me",owner).get("memberId").asText()+"/credentials";
        var image = profile+"/"+get(profile,other).at("/items/0/shareId").asText()+"/pages/1";
        var dir = java.nio.file.Path.of(System.getenv("PROOF_CHECKPOINT_DIR"));
        var extra = java.nio.file.Files.createTempFile(dir,"sharing-",".head");
        try {
            send(request(profile,other),503);
            send(request(image,other),503);
            send(request(doc+"/sharing",owner).DELETE(),200);
            publish(doc,owner,issued,1,2,503);
        } finally {
            java.nio.file.Files.deleteIfExists(extra);
        }
        send(request(image,other),404);
        post(path,admin,proofCommand(issued.get("sequence").asLong(),"REVOKE","Kết thúc thử"),200);
    }

    private static void denied(org.junit.jupiter.api.function.Executable attempt) {
        var error = assertThrows(DataAccessException.class,attempt);
        assertTrue(error.getMostSpecificCause().getMessage().contains("SKILL_NOT_VERIFIED"), error::getMessage);
    }

    @Test void signedProofGatesBothApplicationAndHold() throws Exception {
        var jobs = app.getBean(VerifiedJobs.class);
        var worker = UUID.fromString(get("profile/me",owner).get("memberId").asText());
        var buyer = UUID.fromString("aaaaaaaa-0000-4000-8000-000000000001");
        var job = UUID.fromString("bbbbbbbb-1111-4000-8000-000000000002");
        var advanced = UUID.fromString("bbbbbbbb-1111-4000-8000-000000000003");
        var key = UUID.randomUUID();
        db.update("INSERT INTO tb.member_skill VALUES(?,'java',5)",worker);
        String path = approved("Hồ sơ ký A");
        assertEquals("UNISSUED",get(path,owner).get("state").asText());
        denied(() -> jobs.apply(worker,job));
        send(request(path,null),401);
        send(request(path,other),404);
        var issue = proofCommand(0,"ISSUE","");
        post(path,owner,issue,403);
        post(path,admin,issue.replace("\"revision\":1","\"revision\":2"),409);
        var issued = post(path,admin,issue,200);
        post(path,admin,issue,409);
        assertEquals("ACTIVE",issued.get("state").asText());
        assertEquals("2099-12-31T17:00:00Z",issued.get("expiresAt").asText());
        assertEquals(64,issued.get("eventHash").asText().length());
        assertFalse(get(path,owner).get("canManage").asBoolean());
        assertEquals(issued.get("eventHash"),get(path,owner).get("eventHash"));
        denied(() -> jobs.apply(worker,advanced));
        denied(() -> db.queryForObject("SELECT tb.apply_for_job(?,?)",Object.class,worker,job));
        jobs.apply(worker,job);
        // F12 must be able to commit an actual specialist application through the V13 signer.
        vn.edu.timebank.support.TestApi.welcome(app,get("profile/me",admin).get("memberId").asText()); // có 50 coin để đăng tin
        var specialist = post("jobs",admin,"""
                {"title":"Java F12","description":"Ôn Java","skillCode":"java","workMode":"ONLINE",
                 "requiredLevel":2,"price":30,"maxApplicants":1,"deadline":"2099-06-01T00:00:00Z"}
                """,201);
        var listing = "jobs/"+specialist.get("id").asText();
        var submission = UUID.fromString(post(listing+"/applications",owner,"""
                {"revision":0,"message":"Chứng thực còn hiệu lực"}
                """,201).get("id").asText());
        assertEquals("FULL",get(listing,admin).get("state").asText());
        post("job-applications/"+submission+"/accept",admin,"{}",200);
        // F13 phải đi qua cổng F11 với việc chuyên môn. Hai bên chốt giờ trong chat F03 trước.
        String room = "negotiations/"+submission;
        send(request(room+"/offers",owner).header("Content-Type","application/json").POST(ofString("""
                {"hours":2,"price":30,"startsAt":"%s"}
                """.formatted(java.time.Instant.now().plusSeconds(86400)))),204);
        send(request(room+"/offers/"+get(room+"/messages",admin).at("/0/id").asText()+"/accept",admin)
                .POST(HttpRequest.BodyPublishers.noBody()),204);
        var escrows = app.getBean(vn.edu.timebank.escrow.application.port.in.EscrowUseCase.class);
        var employer = UUID.fromString("aaaaaaaa-0000-4000-8000-000000000001");
        var terms = escrows.list(employer,null,null).stream().filter(e -> e.submissionId().equals(submission)).findFirst().orElseThrow().termsHash();
        long seq = issued.get("sequence").asLong();
        post(path,admin,proofCommand(seq,"SUSPEND",""),400);
        var suspended = post(path,admin,proofCommand(seq,"SUSPEND","Đối chiếu"),200);
        assertEquals("SUSPENDED",suspended.get("state").asText());
        denied(() -> jobs.hold(key,buyer,job,worker,null));
        assertEquals("SKILL_NOT_VERIFIED",assertThrows(vn.edu.timebank.shared.domain.DomainException.class,
                () -> escrows.hold(UUID.randomUUID(),employer,submission,terms)).code());
        post(path,admin,proofCommand(seq,"REVOKE","Cũ"),409);
        var active = post(path,admin,proofCommand(suspended.get("sequence").asLong(),"RESUME","Đã kiểm tra"),200);
        assertEquals("ACTIVE",active.get("state").asText());
        var revoked = post(path,admin,proofCommand(active.get("sequence").asLong(),"REVOKE","Hủy cấp"),200);
        assertEquals("REVOKED",revoked.get("state").asText());
        post(path,admin,proofCommand(revoked.get("sequence").asLong(),"RESUME","Đã kiểm tra"),409);
        denied(() -> jobs.hold(key,buyer,job,worker,null));
        var backup = approved("Hồ sơ ký B");
        var replacement = post(backup,admin,issue,200);
        db.queryForList("SELECT tb.confirm_email(?)",buyer); // 50 coin chào mừng
        var contract = jobs.hold(key,buyer,job,worker,null);
        assertNotNull(contract);
        assertEquals(contract,jobs.hold(key,buyer,job,worker,null));
        // Phiên bản điều khoản cũng được kiểm tra trên kết nối ký riêng của F11, sai thì không giữ tiền.
        assertEquals("TERMS_CHANGED",assertThrows(vn.edu.timebank.shared.domain.DomainException.class,
                () -> escrows.hold(UUID.randomUUID(),employer,submission,"phiên bản cũ")).code());
        assertEquals("READY",escrows.list(employer,null,null).stream().filter(e -> e.submissionId().equals(submission)).findFirst().orElseThrow().state());
        assertNotNull(escrows.hold(UUID.randomUUID(),employer,submission,terms));
        post(backup,admin,proofCommand(replacement.get("sequence").asLong(),"REVOKE","Hủy cấp"),200);
        assertEquals(5,db.queryForObject(
                "SELECT self_declared_level FROM tb.member_skill WHERE member_id=? AND skill_code='java'",Integer.class,worker));
    }

    @Test void concurrentIssueAndAlternativeProof() throws Exception {
        var path = approved("Hồ sơ cấp đồng thời");
        var issue = proofCommand(0,"ISSUE","");
        var command = request(path,admin).header("Content-Type","application/json").POST(ofString(issue)).build();
        var a = HTTP.sendAsync(command,HttpResponse.BodyHandlers.discarding());
        var b = HTTP.sendAsync(command,HttpResponse.BodyHandlers.discarding());
        assertEquals(java.util.List.of(200,409),java.util.stream.Stream.of(a.join(),b.join())
                .map(HttpResponse::statusCode).sorted().toList());
        var status = get(path,owner);
        var second = approved("Hồ sơ thay thế");
        var otherProof = post(second,admin,issue,200);
        var jobs = app.getBean(VerifiedJobs.class);
        var worker = UUID.fromString(get("profile/me",owner).get("memberId").asText());
        var buyer = UUID.fromString("aaaaaaaa-0000-4000-8000-000000000002");
        var job = UUID.fromString("bbbbbbbb-1111-4000-8000-000000000001");
        jobs.apply(worker,job);
        post(path,admin,proofCommand(status.get("sequence").asLong(),"REVOKE","Hủy hồ sơ đầu"),200);
        db.queryForList("SELECT tb.confirm_email(?)",buyer);
        assertNotNull(jobs.hold(UUID.randomUUID(),buyer,job,worker,null));
        post(second,admin,proofCommand(otherProof.get("sequence").asLong(),"REVOKE","Đã kết thúc"),200);
    }

    @Test void inconsistentCheckpointStopsReadsWritesAndEligibility() throws Exception {
        String path = approved("Chờ kiểm tra lại mốc");
        var jobs = app.getBean(VerifiedJobs.class);
        var worker = UUID.fromString(get("profile/me",owner).get("memberId").asText());
        var job = UUID.fromString("bbbbbbbb-1111-4000-8000-000000000003");
        var directory = java.nio.file.Path.of(System.getenv("PROOF_CHECKPOINT_DIR"));
        var extra = java.nio.file.Files.createTempFile(directory,"fixture-",".head");
        try {
            send(request(path,owner),503);
            post(path,admin,proofCommand(0,"ISSUE",""),503);
            var ex = assertThrows(vn.edu.timebank.shared.domain.DomainException.class,() -> jobs.apply(worker,job));
            assertEquals("PROOF_INTEGRITY",ex.code());
        } finally {
            java.nio.file.Files.deleteIfExists(extra);
        }
        assertEquals("UNISSUED",get(path,owner).get("state").asText());
    }

    @Test void adminCannotApproveOwnEvidence() throws Exception {
        var item = JSON.readTree(send(upload("credentials", admin, FileProtectionTest.pdf(1),
                "admin.pdf","application/pdf","java",1,"Hồ sơ quản trị"),201).body());
        String path = "credentials/" + item.get("id").asText() + "/review";
        post(path+"/draft",admin,"{\"revision\":0,\"pages\":[[]]}",200);
        send(request(path+"/1/pages/1",admin),200);
        post(path+"/submit",admin,"{\"revision\":1,\"allPagesChecked\":true}",200);
        assertFalse(get(path,admin).get("canReview").asBoolean());
        post("credentials/"+item.get("id").asText()+"/proof",admin,proofCommand(0,"ISSUE",""),403);
        post(path+"/decision",admin,"""
                {"revision":1,"evidenceOk":true,"imageOk":true,"issuer":"Demo",
                 "validUntil":"2099-12-31","feedback":""}
                """,403);
    }

    @Test void onlyOwnerAndAdminSeeTheDocument() throws Exception {
        var pdf = FileProtectionTest.pdf(2);
        var item = JSON.readTree(send(upload("credentials", owner, pdf, "private.pdf","application/pdf","java",2), 201).body());
        assertEquals("PRIVATE", item.get("status").asText());
        assertEquals("Chứng chỉ thử", item.get("title").asText());
        assertEquals(2, item.get("pages").asInt());
        assertEquals(get("profile/me", owner).get("memberId"), item.get("ownerId"));
        assertFalse(item.toString().contains("private.pdf"));
        assertFalse(item.has("sha256"));
        String id = item.get("id").asText();
        String url = "credentials/" + id;
        assertNotEquals(0, get("credentials/me",owner).get("items").size());
        assertEquals(0, get("credentials/me",other).get("items").size());
        assertTrue(get("admin/credentials",admin).toString().contains(id));
        send(request("admin/credentials", owner), 403);
        send(request("admin/credentials", null), 401);
        for (String suffix : new String[]{"", "/original", "/preview"}) {
            send(request(url + suffix, other), 404);
            send(request(url + suffix, null), 401);
        }
        for (String actor : new String[]{owner, admin}) {
            assertEquals(item, get(url, actor));
            var response = send(request(url + "/original", actor), 200);
            assertArrayEquals(pdf, response.body());
            assertTrue(response.headers().firstValue("Cache-Control").orElseThrow().contains("no-store"));
            assertTrue(response.headers().firstValue("Content-Disposition").orElseThrow().startsWith("attachment"));
            assertEquals("image/png", send(request(url + "/preview?page=2", actor), 200)
                    .headers().firstValue("Content-Type").orElseThrow());
        }
        send(request(url + "/preview?page=3", owner), 400);
        assertTrue(db.queryForObject("""
                SELECT ciphertext <> ? AND sha256 = sha256(?) FROM tb.credential_file WHERE document_id=?
                """, Boolean.class, pdf, pdf, UUID.fromString(id)));
        assertFalse(get("profiles/" + item.get("ownerId").asText(), other).toString().contains(id));
    }

    @Test void jpegPreviewDoesNotPersistAndPaginationIsStable() throws Exception {
        var buffer = new ByteArrayOutputStream();
        try (var out = new MemoryCacheImageOutputStream(buffer)) {
            ImageIO.write(new BufferedImage(40, 20, BufferedImage.TYPE_INT_RGB), "jpg", out);
        }
        var jpeg = buffer.toByteArray();
        var before = get("credentials/me", owner);
        send(upload("credentials/preview", owner, jpeg, "a.jpeg","image/jpeg","java",1), 200);
        assertEquals(before, get("credentials/me", owner));
        for (int i = 0; i < 2; i++) {
            send(upload("credentials", owner, jpeg, "a.jpg","image/jpeg","java",1), 201);
        }
        var first = get("credentials/me?size=1",owner);
        assertTrue(first.get("hasNext").asBoolean());
        assertNotEquals(first.at("/items/0/id"), get("credentials/me?page=1&size=1",owner).at("/items/0/id"));
        send(request("credentials/me?page=2147483647&size=50", owner), 400);
    }

    @Test void auditFailureRollsBackDocumentAndFile() throws Exception {
        Integer count = db.queryForObject("SELECT count(*) FROM tb.credential_file", Integer.class);
        var response = send(upload("credentials", owner, FileProtectionTest.pdf(1), "test.pdf",
                "application/pdf", "java", 2, "TEST_AUDIT_ROLLBACK"), 500);
        assertEquals("INTERNAL_ERROR", JSON.readTree(response.body()).get("code").asText());
        assertEquals(count, db.queryForObject("SELECT count(*) FROM tb.credential_file", Integer.class));
        assertEquals(0, db.queryForObject("SELECT count(*) FROM tb.credential_document WHERE title='TEST_AUDIT_ROLLBACK'",
                Integer.class));
    }

    @Test void invalidUploadsLeaveNoDocument() throws Exception {
        var pdf = FileProtectionTest.pdf(1);
        var before = get("credentials/me", owner);
        send(upload("credentials", null, pdf, "test.pdf","application/pdf","java",1), 401);
        send(upload("credentials", owner, pdf, "test.png","image/png","java",1), 400);
        send(upload("credentials", owner, pdf, "test.pdf","application/pdf","java",4), 400);
        send(upload("credentials", owner, pdf, "test.pdf","application/pdf","unknown-skill",1), 400);
        send(upload("credentials", owner, new byte[5242881], "test.pdf","application/pdf","java",1), 413);
        assertEquals(before, get("credentials/me", owner));
    }
}
