package vn.edu.timebank.scheduling;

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
import static org.junit.jupiter.api.Assertions.*;

/** Chỉ chạy với DB tạm của tools/identity.ps1, migration V15 và quyền tb_backend. */
@EnabledIfSystemProperty(named="timebank.test.identity",matches="true")
class SchedulingHttpTest {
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
        var body=Map.of("email","f04-"+UUID.randomUUID()+"@example.test","password","TimeBank123!");
        String id=expect(201,"POST","auth/register",null,body).get("memberId").asText();
        String jwt=expect(200,"POST","auth/login",null,body).get("accessToken").asText();
        User user = new User(id,jwt);
        expect(200,"POST","profile/me/skills",user,Map.of("skillCode","java","level",3));
        return user;
    }

    private static Map<String,Object> availability(Instant from,Instant to,boolean busy) {
        return Map.of("startsAt",from.toString(),"endsAt",to.toString(),"busy",busy);
    }
    private static Map<String,Object> proposal(User peer,Instant from,Instant to) {
        return Map.of("peerId",peer.id(),"title","Hẹn học Java","skillCode","java","mode","ONLINE","note","","startsAt",from.toString(),"endsAt",to.toString());
    }

    @Test void authSmartSlotsAndConcurrentAcceptance() throws Exception {
        User a=register(),b=register(),c=register();
        Instant start=Instant.ofEpochSecond((Instant.now().getEpochSecond()/900+96)*900);
        Instant end=start.plusSeconds(7200),begin=start.plusSeconds(1800),finish=begin.plusSeconds(3600);
        String window="?from="+start+"&to="+end;
        expect(401,"GET","scheduling/bookings"+window,null,null);
        expect(400,"POST","scheduling/bookings",a,proposal(a,begin,finish));
        expect(400,"POST","scheduling/bookings",a,proposal(b,finish,begin));
        String availabilityId=null;
        for(User user:List.of(a,b,c)){
            String id=expect(201,"POST","scheduling/availability",user,availability(start,end,false)).get("id").asText();
            if(user.equals(a))availabilityId=id;
        }
        expect(404,"DELETE","scheduling/availability/"+availabilityId,b,null);
        expect(201,"POST","scheduling/availability",b,availability(start,begin,true));
        var slots=expect(200,"GET","scheduling/suggestions"+window+"&peerId="+b.id()+"&durationMinutes=60",a,null);
        assertFalse(slots.isEmpty());
        assertEquals(begin,Instant.parse(slots.get(0).get("startsAt").asText()));
        expect(409,"POST","scheduling/bookings",a,proposal(b,start,start.plusSeconds(3600)));
        String p=expect(201,"POST","scheduling/bookings",a,proposal(b,begin,finish)).get("id").asText();
        String q=expect(201,"POST","scheduling/bookings",c,proposal(b,begin,finish)).get("id").asText();
        expect(404,"GET","scheduling/bookings/"+p,c,null);
        expect(403,"PATCH","scheduling/bookings/"+p,a,Map.of("decision","ACCEPT","version",0));
        expect(404,"PATCH","scheduling/bookings/"+p,c,Map.of("decision","CANCEL","version",1));
        expect(409,"POST","scheduling/bookings",b,proposal(a,begin,finish));
        try(var pool=Executors.newFixedThreadPool(2)){
            var barrier = new java.util.concurrent.CyclicBarrier(2);
            var one=pool.submit(()->{
                barrier.await(10,TimeUnit.SECONDS);
                return call("PATCH","scheduling/bookings/"+p,b,Map.of("decision","ACCEPT","version",0));
            });
            var two=pool.submit(()->{
                barrier.await(10,TimeUnit.SECONDS);
                return call("PATCH","scheduling/bookings/"+q,b,Map.of("decision","ACCEPT","version",0));
            });
            int x=one.get(30,TimeUnit.SECONDS).statusCode(),y=two.get(30,TimeUnit.SECONDS).statusCode();
            assertEquals(List.of(200,409),List.of(x,y).stream().sorted().toList());
            String winner=x==200?p:q,loser=x==200?q:p;
            String uri = "scheduling/bookings/"+winner;
            User sender = x==200 ? a : c;
            var newStart = begin.plusSeconds(900);
            var pending = expect(200,"POST",uri+"/reschedule",sender,
                    Map.of("startsAt",newStart.toString(),"endsAt",finish.plusSeconds(900).toString(),"version",1));
            assertEquals("RESCHEDULE_PENDING",pending.get("status").asText());
            assertEquals(begin,Instant.parse(pending.get("startsAt").asText()));
            expect(403,"PATCH",uri,sender,Map.of("decision","ACCEPT_CHANGE","version",2));
            expect(409,"PATCH",uri,b,Map.of("decision","ACCEPT_CHANGE","version",1));
            expect(409,"PATCH","scheduling/bookings/"+loser,b,Map.of("decision","ACCEPT","version",0));
            var moved=expect(200,"PATCH",uri,b,Map.of("decision","ACCEPT_CHANGE","version",2));
            assertEquals(newStart,Instant.parse(moved.get("startsAt").asText()));
            expect(200,"PATCH",uri,b,Map.of("decision","CANCEL","version",3));
            expect(200,"PATCH","scheduling/bookings/"+loser,b,Map.of("decision","ACCEPT","version",0));
        }
        var bookings=expect(200,"GET","scheduling/bookings"+window,b,null);
        assertEquals(2,bookings.size());
        assertEquals(1,java.util.stream.StreamSupport.stream(bookings.spliterator(),false)
                .filter(r->r.get("status").asText().equals("CONFIRMED")).count());
    }
}
