package vn.edu.timebank.dispute;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import vn.edu.timebank.TimeBankApplication;
import static org.junit.jupiter.api.Assertions.*;

/** Chỉ chạy với DB tạm của tools/identity.ps1, migration F08 và quyền tb_backend. */
@EnabledIfSystemProperty(named="timebank.test.identity",matches="true")
class DisputeHttpTest {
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
        var body=Map.of("email","f08-"+UUID.randomUUID()+"@example.test","password","TimeBank123!");
        String id=expect(201,"POST","auth/register",null,body).get("memberId").asText();
        String jwt=expect(200,"POST","auth/login",null,body).get("accessToken").asText();
        User user = new User(id,jwt);
        return user;
    }

    private static User admin(int n) throws Exception {
        var credentials=Map.of("email","admin"+n+"@example.test","password","TrangThai123");
        return new User("aaaaaaaa-0000-4000-8000-00000000000"+n,
                expect(200,"POST","auth/login",null,credentials).get("accessToken").asText());
    }
    private static Map<String,Object> report(String target) {
        return Map.of("category","FRAUD","targetId",target,"reason","Cung cấp thông tin sai sự thật.");
    }
    @Test void reviewAndAccess() throws Exception {
        var owner=register(); var target=register(); var reviewer=admin(1); var other=admin(2);
        expect(401,"GET","me/disputes",null,null);
        expect(403,"GET","admin/disputes",owner,null);
        expect(400,"POST","disputes",owner,report(owner.id()));
        expect(404,"POST","disputes",owner,report(UUID.randomUUID().toString()));
        expect(400,"POST","disputes",owner,Map.of("targetId",target.id(),"category","FRAUD","reason","ngắn"));
        var data=new java.util.HashMap<>(report(target.id()));
        data.put("reporterId",target.id());
        expect(400,"POST","disputes",owner,data);
        data.remove("reporterId");
        String id=expect(201,"POST","disputes",owner,data).get("id").asText();
        String path="disputes/"+id,queue="admin/"+path+"/";
        expect(409,"POST","disputes",owner,data);
        expect(404,"GET",path,target,null);
        expect(404,"POST",path+"/withdraw",target,Map.of("revision",0));
        expect(403,"POST",queue+"CLAIM",target,Map.of("revision",0));
        assertEquals(id,expect(200,"GET","me/disputes",owner,null).get(0).get("id").asText());
        assertTrue(expect(200,"GET","admin/disputes?status=SUBMITTED&kind=REPORT",reviewer,null).toString().contains(id));
        expect(409,"POST",queue+"RESOLVE",reviewer,Map.of("revision",0,"note","Chưa nhận đơn."));
        expect(204,"POST",queue+"CLAIM",reviewer,Map.of("revision",0));
        expect(409,"POST",path+"/withdraw",owner,Map.of("revision",1));
        expect(403,"POST",queue+"REJECT",other,Map.of("revision",1,"note","Từ chối trái quyền."));
        expect(400,"POST",queue+"REQUEST_INFO",reviewer,Map.of("revision",1));
        expect(204,"POST",queue+"REQUEST_INFO",reviewer,Map.of("revision",1,"note","Bổ sung mốc thời gian."));
        expect(204,"POST",path+"/supplement",owner,Map.of("revision",2,"note","Lúc 8 giờ sáng hôm qua."));
        expect(409,"POST",queue+"RESOLVE",reviewer,Map.of("revision",1,"note","Sử dụng phiên bản cũ."));
        expect(400,"POST",queue+"RESOLVE",reviewer,Map.of("revision",3,"award",1,"note","Không được đổi tiền."));
        expect(204,"POST",queue+"RESOLVE",reviewer,Map.of("revision",3,"note","Đã kiểm tra thông tin."));
        var detail=expect(200,"GET",path,owner,null);
        assertEquals("RESOLVED",detail.at("/report/status").asText());
        assertEquals(owner.id(),detail.at("/events/0/actor_id").asText());
        assertEquals(5,detail.get("events").size());
        assertTrue(expect(200,"GET","me/notifications",owner,null).toString().contains(id.substring(0,8)));
    }
    @Test void quotaCannotBeBypassedByWithdrawal() throws Exception {
        User owner=register(), target=register(), moderator=admin(1);
        for(int n=0;n<5;n++) {
            var id=expect(201,"POST","disputes",owner,report(target.id())).get("id").asText();
            if(n==0) {
                expect(204,"POST","admin/disputes/"+id+"/CLAIM",moderator,Map.of("revision",0));
                expect(204,"POST","admin/disputes/"+id+"/REJECT",moderator,
                        Map.of("revision",1,"note","Chưa đủ căn cứ xác nhận."));
            } else expect(204,"POST","disputes/"+id+"/withdraw",owner,Map.of("revision",0));
        }
        expect(429,"POST","disputes",owner,report(target.id()));
    }
    @Test void adminCannotReviewReportAgainstSelf() throws Exception {
        var owner=register(); var target=admin(1);
        var id=expect(201,"POST","disputes",owner,report(target.id())).get("id").asText();
        expect(404,"GET","disputes/"+id,target,null);
        expect(403,"POST","admin/disputes/"+id+"/CLAIM",target,Map.of("revision",0));
        assertFalse(expect(200,"GET","admin/disputes",target,null).toString().contains(id));
    }

    private static HttpResponse<String> upload(User owner, User target,byte[] file) throws Exception {
        return upload(owner,"disputes",report(target.id()),file);
    }
    private static HttpResponse<String> upload(User owner,String route,Object entry,byte[] file) throws Exception {
        String boundary="F08"+UUID.randomUUID();
        var bytes=new java.io.ByteArrayOutputStream();
        bytes.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\"entry\"\r\n"
                +"Content-Type: application/json\r\n\r\n"+JSON.writeValueAsString(entry)
                +"\r\n--"+boundary+"\r\nContent-Disposition: form-data; name=\"image\"; filename=\"proof.png\"\r\n"
                +"Content-Type: image/png\r\n\r\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        bytes.write(file);
        bytes.write(("\r\n--"+boundary+"--\r\n").getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        var request=HttpRequest.newBuilder(URI.create(base+route)).timeout(Duration.ofSeconds(20))
                .header("Authorization","Bearer "+owner.jwt()).header("Content-Type","multipart/form-data; boundary="+boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(bytes.toByteArray())).build();
        return HTTP.send(request,HttpResponse.BodyHandlers.ofString());
    }
    @Test void privateImageAndInvalidFiles() throws Exception {
        var owner=register(); var target=register(); var outsider=register();
        assertEquals(415,upload(owner,target,new byte[]{1,2,3}).statusCode());
        assertEquals(413,upload(owner,target,new byte[5242881]).statusCode());
        var bytes=new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(4,4,1),"png",bytes);
        var response=upload(owner,target,bytes.toByteArray());
        assertEquals(201,response.statusCode(),response.body());
        var path="disputes/"+JSON.readTree(response.body()).get("id").asText()+"/images/0";
        assertEquals(200,call("GET",path,owner,null).statusCode());
        assertEquals(200,call("GET",path,admin(1),null).statusCode());
        assertEquals(404,call("GET",path,target,null).statusCode());
        assertEquals(404,call("GET",path,outsider,null).statusCode());
        assertEquals(401,call("GET",path,null,null).statusCode());
    }
    @Test void evidenceMayExceedJsonLimitOnBothUploadRoutes() throws Exception {
        var owner=register(); var target=register(); var reviewer=admin(1);
        var image=new java.awt.image.BufferedImage(384,384,java.awt.image.BufferedImage.TYPE_INT_RGB);
        var random=new java.util.Random(8);
        for(int y=0;y<image.getHeight();y++)
            for(int x=0;x<image.getWidth();x++) image.setRGB(x,y,random.nextInt());
        var bytes=new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(image,"png",bytes);
        assertTrue(bytes.size()>256*1024);
        var response=upload(owner,target,bytes.toByteArray());
        assertEquals(201,response.statusCode(),response.body());
        String path="disputes/"+JSON.readTree(response.body()).get("id").asText();
        expect(204,"POST","admin/"+path+"/CLAIM",reviewer,Map.of("revision",0));
        expect(204,"POST","admin/"+path+"/REQUEST_INFO",reviewer,
                Map.of("revision",1,"note","Cần thêm ảnh minh chứng."));
        var reply=upload(owner,path+"/supplement",Map.of("revision",2,"note","Bổ sung ảnh minh chứng."),bytes.toByteArray());
        assertEquals(204,reply.statusCode(),reply.body());
        assertEquals(200,call("GET",path+"/images/3",reviewer,null).statusCode());
        assertEquals(413,call("POST","disputes",owner,Map.of("reason","a".repeat(270000))).statusCode());
    }
    @Test void onlyOneAdminCanClaim() throws Exception {
        var owner=register(); var target=register(); var first=admin(1); var second=admin(2);
        var id=expect(201,"POST","disputes",owner,report(target.id())).get("id").asText();
        var route="admin/disputes/"+id+"/CLAIM";
        try(var pool=java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var a=pool.submit(()->call("POST",route,first,Map.of("revision",0)).statusCode());
            var b=pool.submit(()->call("POST",route,second,Map.of("revision",0)).statusCode());
            assertEquals(java.util.Set.of(204,403),java.util.Set.of(a.get(),b.get()));
        }
        assertEquals(2,expect(200,"GET","disputes/"+id,owner,null).get("events").size());
        for(String type:List.of("bookingId","contractId","jobId"))
            expect(200,"GET","disputes/subjects?type="+type,owner,null);
    }
}
