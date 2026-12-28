package vn.edu.timebank.notification;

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
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import vn.edu.timebank.TimeBankApplication;
import vn.edu.timebank.support.TestApi;
import static org.junit.jupiter.api.Assertions.*;

/** Chỉ chạy với DB tạm của tools/identity.ps1, migration F15 và quyền tb_backend. */
@EnabledIfSystemProperty(named="timebank.test.identity",matches="true")
class InboxHttpTest {
    private static final HttpClient HTTP=HttpClient.newHttpClient();
    private static final ObjectMapper JSON=new ObjectMapper();
    private static ServletWebServerApplicationContext app;
    private static String base;
    private record User(String id,String jwt) {}

    @BeforeAll static void start() {
        assertEquals("tb_app_test",System.getenv("BUSINESS_DB_USER"));
        assertTrue(System.getenv("BUSINESS_DB_URL").startsWith("jdbc:postgresql://127.0.0.1:"));
        app=(ServletWebServerApplicationContext)new SpringApplicationBuilder(TimeBankApplication.class)
                .run("--server.port=0","--logging.level.root=WARN","--spring.main.banner-mode=off");
        base="http://127.0.0.1:"+app.getWebServer().getPort()+"/api/v1/";
    }
    @AfterAll static void stop(){if(app!=null)app.close();}

    private static HttpResponse<String> call(String method,String route,User user,Object value) throws Exception {
        var req=HttpRequest.newBuilder(URI.create(base+route)).timeout(Duration.ofSeconds(20));
        if(user!=null)req.header("Authorization","Bearer "+user.jwt());
        if(value!=null)req.header("Content-Type","application/json");
        return HTTP.send(req.method(method,value==null?HttpRequest.BodyPublishers.noBody():
                HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(value))).build(),HttpResponse.BodyHandlers.ofString());
    }

    private static JsonNode expect(int status,String method,String route,User user,Object value) throws Exception {
        var response=call(method,route,user,value);
        assertEquals(status,response.statusCode(),method+" "+route+" "+response.body());
        return response.body().isEmpty()?null:JSON.readTree(response.body());
    }

    private static User register() throws Exception {
        return register("n-"+UUID.randomUUID()+"@example.test");
    }
    private static User register(String email) throws Exception {
        var body=Map.of("email",email,"password","TimeBank123!");
        String id=expect(201,"POST","auth/register",null,body).get("memberId").asText();
        String jwt=expect(200,"POST","auth/login",null,body).get("accessToken").asText();
        return new User(id,jwt);
    }

    private static JsonNode get(User user,String path) throws Exception { return expect(200,"GET",path,user,null); }

    /** A đăng tin, B ứng tuyển. Mã đơn chính là mã phòng chat. */
    private static String room(User a,User b) throws Exception {
        TestApi.welcome(app,a.id()); // 50 coin để đăng tin, kèm một thông báo cộng ví
        String job=expect(201,"POST","jobs",a,Map.of("title","Ôn Java OOP","description","Hướng dẫn bài tập",
                "skillCode","java","workMode","ONLINE","requiredLevel",0,"price",30,"maxApplicants",2,
                "deadline",Instant.now().plusSeconds(86400).toString())).get("id").asText();
        return expect(201,"POST","jobs/"+job+"/applications",b,Map.of("revision",0,"message","Tôi làm được")).get("id").asText();
    }
    private static final String START=Instant.now().plusSeconds(86400).toString();
    private static Map<String,Object> offer(int hours,int price) { return Map.of("hours",hours,"price",price,"startsAt",START); }


    private static final String INBOX="me/notifications";

    @Test void readIsIdempotentPrivateAndBoundedByTheLastSeenId() throws Exception {
        var owner=register(); var worker=register(); var outsider=register();
        var path="negotiations/"+room(owner,worker);
        assertEquals(2,get(owner,INBOX+"/status").path("unread").asInt()); // quà 50 coin và đơn ứng tuyển
        expect(204,"POST",path+"/messages",worker,Map.of("text","private message"));
        var rows=get(owner,INBOX+"?size=1");
        assertEquals(1,rows.size());
        assertEquals("CHAT",rows.at("/0/category").asText());
        assertFalse(rows.toString().contains("private message"));
        String head=rows.at("/0/id").asText();
        String url=INBOX+"/"+head+"/read";
        assertEquals("JOBS",get(owner,INBOX+"?before="+head).at("/0/category").asText());
        assertTrue(get(outsider,INBOX+"?memberId="+owner.id()).isEmpty());
        expect(404,"PUT",url,outsider,null);
        expect(401,"PUT",url,null,null);
        expect(204,"PUT",url,owner,null);
        var first=get(owner,INBOX).at("/0/readAt");
        assertTrue(first.isTextual());
        expect(204,"PUT",url,owner,null);
        assertEquals(first,get(owner,INBOX).at("/0/readAt"));
        expect(204,"POST",path+"/offers",worker,offer(1,20));
        String through=INBOX+"/read-all?through="+head;
        assertEquals(0,expect(200,"PUT",through,outsider,null).get("changed").asInt());
        assertEquals(2,expect(200,"PUT",through,owner,null).get("changed").asInt());
        assertEquals(0,expect(200,"PUT",through,owner,null).get("changed").asInt());
        assertEquals(1,get(owner,INBOX+"?unread=true").size());
        assertTrue(get(owner,INBOX+"?unread=true").toString().contains("đề xuất mới"));
        expect(400,"GET",INBOX+"?size=51",owner,null);
        expect(400,"GET",INBOX+"?before=0",owner,null);
        expect(400,"PUT",INBOX+"/read-all?through=-1",owner,null);
    }

    @Test void onlyAdminsCanSeeSignals() throws Exception {
        String prefix="duplicate-"+UUID.randomUUID();
        var u=register(prefix+"@example.test");
        var v=register(prefix+"+two@example.test");
        var body=Map.of("email","admin1@example.test","password","TrangThai123");
        var admin=new User("",expect(200,"POST","auth/login",null,body).get("accessToken").asText());
        for(String endpoint:List.of("admin/suspects","admin/clones","admin/alerts")) {
            expect(401,"GET",endpoint,null,null);
            expect(403,"GET",endpoint,u,null);
            assertTrue(get(admin,endpoint).isArray());
        }
        var hints=get(admin,"admin/clones").toString();
        assertTrue(hints.contains(prefix+"@example.test") && hints.contains(u.id()) && hints.contains(v.id()));
        assertTrue(get(u,INBOX).isEmpty());
    }

    @Test void adminReviewsAnAlertOnceWithAReason() throws Exception {
        String prefix="alert-"+UUID.randomUUID();
        var u=register(prefix+"@example.test");
        var v=register(prefix+"+two@example.test");
        var body=Map.of("email","admin1@example.test","password","TrangThai123");
        var admin=new User("",expect(200,"POST","auth/login",null,body).get("accessToken").asText());
        expect(403,"POST","admin/alerts/scan",u,null);
        expect(204,"POST","admin/alerts/scan",admin,null);
        var alert=find(admin,prefix);
        assertEquals("CLONE",alert.get("kind").asText());
        assertEquals("NEW",alert.get("state").asText());
        assertTrue(alert.get("members").toString().contains(u.id()) && alert.get("members").toString().contains(v.id()));
        String url="admin/alerts/"+alert.get("id").asText();
        expect(403,"PUT",url,u,Map.of("state","DISMISSED","reason","Tự bỏ qua cảnh báo"));
        expect(400,"PUT",url,admin,Map.of("state","DISMISSED","reason","ngắn"));
        expect(400,"PUT",url,admin,Map.of("state","NEW","reason","Đưa về trạng thái mới"));
        expect(204,"PUT",url,admin,Map.of("state","DISMISSED","reason","Hai tài khoản thử của một bạn"));
        expect(409,"PUT",url,admin,Map.of("state","DISMISSED","reason","Bỏ qua thêm một lần nữa"));
        expect(204,"POST","admin/alerts/scan",admin,null);
        assertEquals("DISMISSED",find(admin,prefix).get("state").asText());
        register(prefix+"+three@example.test"); // thêm người thì mở lại, giữ lý do lần trước
        expect(204,"POST","admin/alerts/scan",admin,null);
        assertEquals("NEW",find(admin,prefix).get("state").asText());
        assertEquals("Hai tài khoản thử của một bạn",find(admin,prefix).get("reason").asText());
        assertTrue(get(admin,INBOX+"?unread=true").toString().contains("dấu hiệu gian lận mới"));
    }
    private static JsonNode find(User admin,String mail) throws Exception {
        for(var alert:get(admin,"admin/alerts")) if(alert.get("mailbox").asText().startsWith(mail)) return alert;
        throw new AssertionError("Không có cảnh báo "+mail);
    }

    @Test void aCommittedOfferWakesTheStreamWithoutPushingAnyPrivateFields() throws Exception {
        var a=register(); var b=register();
        String path="negotiations/"+room(a,b);
        var request=HttpRequest.newBuilder(URI.create(base+INBOX+"/events"))
                .timeout(Duration.ofSeconds(12)).header("Authorization","Bearer "+b.jwt())
                .header("Accept","text/event-stream").build();
        var response=HTTP.send(request,HttpResponse.BodyHandlers.ofLines());
        assertEquals(200,response.statusCode());
        try (var lines=response.body(); var pool=Executors.newSingleThreadExecutor()) {
            var events=lines.filter(l->l.startsWith("data:")).iterator();
            assertEquals("data:refresh",events.next());
            expect(204,"POST",path+"/offers",a,offer(2,30));
            var next=pool.submit(()->events.next());
            try { assertEquals("data:refresh",next.get(8,TimeUnit.SECONDS)); }
            finally { lines.close(); }
        }
        assertTrue(get(b,INBOX).toString().contains("đề xuất mới"));
    }
}
