package vn.edu.timebank.job;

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

/** Chỉ chạy với DB tạm của tools/identity.ps1, migration V16 và quyền tb_backend. */
@EnabledIfSystemProperty(named="timebank.test.identity",matches="true")
class JobHttpTest {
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
        var body=Map.of("email","f12-"+UUID.randomUUID()+"@example.test","password","TimeBank123!");
        String id=expect(201,"POST","auth/register",null,body).get("memberId").asText();
        String jwt=expect(200,"POST","auth/login",null,body).get("accessToken").asText();
        TestApi.welcome(app,id); // có 50 coin để đăng tin
        return new User(id,jwt);
    }

    private static Map<String,Object> post(int slots) {
        return new java.util.HashMap<>(Map.of("title","Ôn Java OOP","description","Cần người hướng dẫn bài tập",
                "skillCode","java","workMode","ONLINE","requiredLevel",0,"price",30,
                "maxApplicants",slots,"deadline",Instant.now().plusSeconds(86400).toString()));
    }
    private static String create(User u,int slots) throws Exception {
        var job=expect(201,"POST","jobs",u,post(slots));
        assertEquals("OPEN",job.path("state").asText());
        return "jobs/"+job.get("id").asText();
    }
    private static Map<String,Object> letter(int revision) {
        return Map.of("revision",revision,"message","Tôi có thể hỗ trợ <Java>.");
    }
    private static String apply(User worker,String job) throws Exception {
        return "job-applications/"+expect(201,"POST",job+"/applications",worker,letter(0)).get("id").asText();
    }
    private static JsonNode get(User user,String path) throws Exception {
        return expect(200,"GET",path,user,null);
    }
    private static int used(User user) throws Exception {
        return get(user,"me/job-quota").get("used").asInt();
    }

    @Test void validationOwnerAndRevision() throws Exception {
        var owner=register();
        var other=register();
        expect(401,"GET","jobs",null,null);
        expect(400,"GET","jobs?size=200",owner,null);
        expect(400,"POST","jobs",owner,post(0));
        expect(400,"POST","jobs",owner,post(51));
        for (var entry:Map.of("deadline","2020-01-01T00:00:00Z","skillCode","zzz","ownerId",other.id(),"title","  ").entrySet()) {
            var invalid=post(2);
            invalid.put(entry.getKey(),entry.getValue());
            expect(400,"POST","jobs",owner,invalid);
        }
        String job=create(owner,2);
        expect(403,"PATCH",job+"?revision=0",other,post(3));
        expect(403,"POST",job+"/close?revision=0",other,null);
        expect(403,"GET",job+"/applications",other,null);
        expect(400,"POST",job+"/applications",owner,letter(0));
        expect(200,"PATCH",job+"?revision=0",owner,post(3));
        expect(409,"POST",job+"/applications",other,letter(0));
        expect(409,"PATCH",job+"?revision=0",owner,post(3));
        expect(201,"POST",job+"/applications",other,letter(1));
        expect(409,"PATCH",job+"?revision=1",owner,post(1));
        assertEquals("CLOSED",expect(200,"POST",job+"/close?revision=1",owner,null).path("state").asText());
        assertEquals("REJECTED",get(other,"me/job-applications").at("/items/0/status").asText());
        expect(409,"POST",job+"/applications",register(),letter(2));
        assertEquals(0,get(owner,"jobs?mine=true").path("items").size());
        assertEquals(1,get(owner,"jobs?mine=true&state=CLOSED&skillCode=java&mode=ONLINE&keyword=on+java").path("items").size());
    }

    @Test void withdrawalRejectionSelectionAndPrivacy() throws Exception {
        var a=register(); var b=register(); var c=register(); var d=register();
        String job=create(a,1);
        String first=apply(b,job);
        assertEquals("FULL",get(a,job).get("state").asText());
        expect(409,"POST",job+"/applications",c,letter(0));
        expect(403,"POST",first+"/accept",c,null);
        expect(403,"POST",first+"/withdraw",a,null);
        expect(200,"POST",first+"/withdraw",b,null);
        expect(409,"POST",job+"/applications",b,letter(0));
        assertEquals(1,used(b));
        String second=apply(c,job);
        expect(200,"POST",second+"/reject",a,null);
        assertEquals("OPEN",get(d,job).get("state").asText());
        String third=apply(d,job);
        var page=get(a,job+"/applications?size=1");
        assertTrue(page.get("hasNext").asBoolean());
        assertEquals(d.id(),page.at("/items/0/workerId").asText());
        expect(200,"POST",third+"/accept",a,null);
        expect(409,"POST",third+"/accept",a,null);
        assertEquals("FILLED",get(d,job).get("state").asText());
        assertEquals("ACCEPTED",get(d,"me/job-applications").at("/items/0/status").asText());
        assertEquals("REJECTED",get(c,"me/job-applications").at("/items/0/status").asText());
        assertFalse(get(b,job).has("message"));
    }

    /** S05. Chọn người mà chưa ký quỹ từng khóa cả hai bên: không rút, không bỏ chọn, không đóng tin được. */
    @Test void beforeEscrowBothSidesCanChangeTheirMind() throws Exception {
        var owner=register(); var b=register(); var c=register();
        String job=create(owner,1);
        String first=apply(b,job);
        expect(200,"POST",first+"/accept",owner,null);
        assertTrue(get(b,"me/job-applications").at("/items/0/undoable").asBoolean());
        expect(403,"POST",first+"/reject",b,null);
        expect(200,"POST",first+"/withdraw",b,null);
        expect(409,"POST",first+"/withdraw",b,null);
        assertEquals("OPEN",get(owner,job).get("state").asText());
        String second=apply(c,job);
        expect(200,"POST",second+"/accept",owner,null);
        assertEquals(List.of(200,409),race(owner,second+"/reject",c,second+"/withdraw",null));
        assertEquals("OPEN",get(owner,job).get("state").asText());
        assertEquals("CLOSED",expect(200,"POST",job+"/close?revision=0",owner,null).get("state").asText());
        assertTrue(get(owner,"me/notifications").toString().contains("đã rút khỏi việc"));
    }

    private static List<Integer> race(User a,String route1,User b,String route2,Object body) throws Exception {
        try (var pool=Executors.newFixedThreadPool(2)) {
            var gate=new java.util.concurrent.CyclicBarrier(2);
            var first=pool.submit(()->{ gate.await(5,TimeUnit.SECONDS); return call("POST",route1,a,body).statusCode(); });
            var second=pool.submit(()->{ gate.await(5,TimeUnit.SECONDS); return call("POST",route2,b,body).statusCode(); });
            return List.of(first.get(30,TimeUnit.SECONDS),second.get(30,TimeUnit.SECONDS)).stream().sorted().toList();
        }
    }
    @Test void lastSlotAndSimultaneousDecisions() throws Exception {
        var owner=register(); var b=register(); var c=register();
        String job=create(owner,1);
        assertEquals(List.of(201,409),race(b,job+"/applications",c,job+"/applications",letter(0)));
        assertEquals(1,get(owner,job).get("pending").asInt());
        assertEquals(1,used(b)+used(c));
        String second=create(owner,2);
        String a1=apply(b,second),a2=apply(c,second);
        assertEquals(List.of(200,409),race(owner,a1+"/accept",owner,a2+"/accept",null));
        var statuses=get(owner,second+"/applications").path("items").findValuesAsText("status").stream().sorted().toList();
        assertEquals(List.of("ACCEPTED","REJECTED"),statuses);
    }

    @Test void sameMemberCannotRaceAcrossDifferentJobsOrRetryAfterWithdrawal() throws Exception {
        var owner=register(); var worker=register();
        for (int i=0;i<4;i++) {
            var request=apply(worker,create(owner,2));
            expect(200,"POST",request+"/withdraw",worker,null);
        }
        String one=create(owner,1),two=create(owner,1);
        assertEquals(List.of(201,429),race(worker,one+"/applications",worker,two+"/applications",letter(0)));
        assertEquals(5,used(worker));
        assertEquals(1,get(owner,one).get("pending").asInt()+get(owner,two).get("pending").asInt());
        assertTrue(get(owner,"jobs?mine=true&size=2&sort=deadline").get("hasNext").asBoolean());
    }

    @Test void simultaneousDuplicateCannotTakeTwoSlots() throws Exception {
        var owner=register(); var worker=register();
        String job=create(owner,5);
        assertEquals(List.of(201,409),race(worker,job+"/applications",worker,job+"/applications",letter(0)));
        assertEquals(1,used(worker));
        assertEquals(1,get(owner,job).get("pending").asInt());
    }
    @Test void hourlyPostingLimitSurvivesClosingAndRacing() throws Exception {
        var owner=register();
        for (int i=0;i<9;i++) expect(200,"POST",create(owner,2)+"/close?revision=0",owner,null);
        assertEquals(List.of(201,429),race(owner,"jobs",owner,"jobs",post(1)));
        assertEquals(10,get(owner,"jobs?mine=true&state=ALL").get("items").size());
    }

    @Test void skillFailureRollsBackSlotAndQuota() throws Exception {
        var owner=register(); var worker=register();
        var body=post(1);
        body.put("requiredLevel",1);
        String job="jobs/"+expect(201,"POST","jobs",owner,body).get("id").asText();
        expect(200,"POST","profile/me/skills",worker,Map.of("skillCode","java","level",5));
        assertEquals("SKILL_NOT_VERIFIED",expect(403,"POST",job+"/applications",worker,letter(0)).get("code").asText());
        assertEquals(0,used(worker));
        assertEquals(0,get(owner,job).get("total").asInt());
    }
}
