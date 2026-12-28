package vn.edu.timebank.negotiation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.timebank.TimeBankApplication;
import vn.edu.timebank.support.TestApi;
import static org.junit.jupiter.api.Assertions.*;

/** Chỉ chạy với DB tạm của tools/identity.ps1, migration V27 và quyền tb_backend. */
@EnabledIfSystemProperty(named="timebank.test.identity",matches="true")
class ChatHttpTest {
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
        var body=Map.of("email","f03-"+UUID.randomUUID()+"@example.test","password","TimeBank123!");
        String id=expect(201,"POST","auth/register",null,body).get("memberId").asText();
        String jwt=expect(200,"POST","auth/login",null,body).get("accessToken").asText();
        TestApi.welcome(app,id); // có 50 coin để đăng tin
        return new User(id,jwt);
    }

    private static JsonNode get(User user,String path) throws Exception { return expect(200,"GET",path,user,null); }

    /** A đăng tin, B ứng tuyển. Mã đơn chính là mã phòng chat. */
    private static String room(User a,User b) throws Exception {
        String job=expect(201,"POST","jobs",a,Map.of("title","Ôn Java OOP","description","Hướng dẫn bài tập",
                "skillCode","java","workMode","ONLINE","requiredLevel",0,"price",30,"maxApplicants",2,
                "deadline",Instant.now().plusSeconds(86400).toString())).get("id").asText();
        return expect(201,"POST","jobs/"+job+"/applications",b,Map.of("revision",0,"message","Tôi làm được")).get("id").asText();
    }
    private static final String START=Instant.now().plusSeconds(86400).toString();
    private static Map<String,Object> offer(int hours,int price) { return Map.of("hours",hours,"price",price,"startsAt",START); }

    @Test void chatCounterOfferAndAgreement() throws Exception {
        var a=register(); var b=register();
        String id=room(a,b),room="negotiations/"+id;
        assertEquals(id,get(a,"negotiations").at("/0/id").asText());
        assertTrue(get(a,"negotiations").at("/0/employer").asBoolean());
        assertFalse(get(b,"negotiations").at("/0/employer").asBoolean());

        assertTrue(get(a,"negotiations").at("/0/canOffer").asBoolean());
        expect(204,"POST",room+"/messages",a,Map.of("text"," Giá này được không? <b> "));
        expect(204,"POST",room+"/offers",a,offer(2,30));
        String first=get(b,room+"/messages").at("/1/id").asText();
        expect(403,"POST",room+"/offers/"+first+"/accept",a,null);
        expect(204,"POST",room+"/offers",b,offer(3,45));
        expect(409,"POST",room+"/offers/"+first+"/accept",b,null);
        var history=get(a,room+"/messages");
        assertEquals("Giá này được không? <b>",history.at("/0/text").asText());
        assertTrue(history.at("/0/status").isNull());
        assertTrue(history.at("/0/startsAt").isNull());
        assertEquals(Instant.parse(START).toEpochMilli(),Instant.parse(history.at("/1/startsAt").asText()).toEpochMilli());
        assertEquals("COUNTERED",history.at("/1/status").asText());
        String second=history.at("/2/id").asText();
        expect(204,"POST",room+"/offers/"+second+"/accept",a,null);
        assertEquals("ACCEPTED",get(b,room+"/messages").at("/2/status").asText());
        // Chưa ký quỹ thì chốt lại được, phải có cả hai bên. Thỏa thuận cũ giữ hiệu lực tới lúc đó.
        expect(204,"POST",room+"/offers",b,offer(4,50));
        assertEquals(45,get(a,"negotiations").at("/0/agreedPrice").asLong());
        String third=get(a,room+"/messages").at("/3/id").asText();
        expect(204,"POST",room+"/offers/"+third+"/accept",a,null);
        assertEquals("COUNTERED",get(b,room+"/messages").at("/2/status").asText());
        // Phòng luôn trả về giá đã chốt, kể cả khi đề xuất đó nằm ngoài 200 tin gần nhất.
        app.getBean("businessJdbc",JdbcTemplate.class).update(
                "INSERT INTO tb.negotiation_message(room_id,sender_id,body) SELECT ?::uuid,?::uuid,'Cảm ơn' FROM generate_series(1,201)",id,b.id());
        assertEquals(200,get(a,room+"/messages").size());
        assertEquals(50,get(a,"negotiations").at("/0/agreedPrice").asLong());
        assertEquals(4,get(a,"negotiations").at("/0/agreedHours").asInt());
        assertFalse(get(a,"negotiations").at("/0/agreedStartsAt").isNull());
        assertTrue(get(a,"negotiations").at("/0/canOffer").asBoolean());
    }

    @Test void privacyValidationAndClosedRoom() throws Exception {
        var a=register(); var b=register(); var stranger=register();
        String id=room(a,b),room="negotiations/"+id;
        expect(401,"GET","negotiations",null,null);
        assertEquals(0,get(stranger,"negotiations").size());
        expect(403,"GET",room+"/messages",stranger,null);
        expect(403,"POST",room+"/messages",stranger,Map.of("text","hi"));
        expect(403,"POST",room+"/offers",stranger,offer(1,1));
        expect(404,"GET","negotiations/"+UUID.randomUUID()+"/messages",a,null);
        expect(400,"POST",room+"/messages",a,Map.of("text","  "));
        expect(400,"POST",room+"/messages",a,Map.of("text","x".repeat(1001)));
        expect(400,"POST",room+"/messages",a,Map.of("text","\u200B\u00A0"));
        expect(400,"POST",room+"/offers",a,offer(0,1));
        expect(400,"POST",room+"/offers",a,offer(1,0));
        expect(400,"POST",room+"/offers",a,Map.of("hours",1,"price",1));
        expect(400,"POST",room+"/offers",a,Map.of("hours",1,"price",1,"startsAt","2020-01-01T00:00:00Z"));
        expect(400,"POST",room+"/messages",a,Map.of("text","hi","senderId",b.id()));
        // Đề xuất của phòng khác không dùng được ở phòng này.
        String other="negotiations/"+room(a,stranger);
        expect(204,"POST",other+"/offers",stranger,offer(1,1));
        String foreign=get(a,other+"/messages").at("/0/id").asText();
        expect(404,"POST",room+"/offers/"+foreign+"/accept",a,null);
        expect(200,"POST","job-applications/"+id+"/withdraw",b,null);
        expect(409,"POST",room+"/messages",a,Map.of("text","còn đó không"));
        assertEquals(0,get(b,room+"/messages").size());
    }

    /** 30 yêu cầu cùng lúc: khóa phòng xếp chúng thành hàng nên đúng 20 tin được nhận. */
    @Test void spamStopsAtTwentyEvenInParallel() throws Exception {
        var a=register(); var b=register();
        String room="negotiations/"+room(a,b);
        try (var pool=Executors.newFixedThreadPool(8)) {
            var sent=IntStream.range(0,30).mapToObj(i->pool.submit(()->call("POST",room+"/messages",a,Map.of("text","tin "+i)))).toList();
            int ok=0;
            for (var one:sent) {
                if (one.get().statusCode()==204) { ok++; continue; }
                assertEquals(429,one.get().statusCode());
                assertEquals("CHAT_LIMIT",JSON.readTree(one.get().body()).get("code").asText());
            }
            assertEquals(20,ok);
        }
        expect(204,"POST",room+"/messages",b,Map.of("text","Tôi vẫn nhắn được"));
        assertEquals(21,get(b,room+"/messages").size());
    }

    @Test void counteredOfferIsNeverAccepted() throws Exception {
        for (int i=0;i<4;i++) {
            var a=register(); var b=register();
            String room="negotiations/"+room(a,b);
            expect(204,"POST",room+"/offers",a,offer(2,30));
            String id=get(b,room+"/messages").at("/0/id").asText();
            try (var pool=Executors.newFixedThreadPool(2)) {
                var accept=pool.submit(()->call("POST",room+"/offers/"+id+"/accept",b,null).statusCode());
                var counter=pool.submit(()->call("POST",room+"/offers",a,offer(2,50)).statusCode());
                assertEquals(204,counter.get());
                // Chấp nhận trước thì đã chốt, đề xuất trước thì 409. Trạng thái phải khớp với câu trả lời.
                assertEquals(accept.get()==204?"ACCEPTED":"COUNTERED",get(b,room+"/messages").at("/0/status").asText());
            }
        }
    }
}
