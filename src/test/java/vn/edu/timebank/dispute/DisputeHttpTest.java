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
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.timebank.TimeBankApplication;
import static org.junit.jupiter.api.Assertions.*;

/** Chỉ chạy với DB tạm của tools/identity.ps1, migration F08 và quyền tb_backend. */
@EnabledIfSystemProperty(named="timebank.test.identity",matches="true")
class DisputeHttpTest {
    private static final HttpClient HTTP=HttpClient.newHttpClient();
    private static final ObjectMapper JSON=new ObjectMapper();
    private static ServletWebServerApplicationContext app;
    private static String base;
    private static JdbcTemplate db;
    private record User(String id,String jwt) {}

    @BeforeAll static void start() {
        assertEquals("tb_app_test",System.getenv("BUSINESS_DB_USER"));
        assertTrue(System.getenv("BUSINESS_DB_URL").startsWith("jdbc:postgresql://127.0.0.1:"));
        app=(ServletWebServerApplicationContext)new SpringApplicationBuilder(TimeBankApplication.class)
                .run("--server.port=0","--logging.level.root=WARN","--spring.main.banner-mode=off");
        base="http://127.0.0.1:"+app.getWebServer().getPort()+"/api/v1/";
        db=app.getBean("businessJdbc",JdbcTemplate.class);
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
                +"Content-Type: image/"+(file[0]==(byte)0xFF?"jpeg":"png")+"\r\n\r\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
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

    /** Hợp đồng 50 TimeCoin đã nộp bài, dựng bằng hàm thử trong tests/identity.sql. */
    private static String submitted(User employer,User worker) {
        return db.queryForObject("SELECT tb.test_submitted(?::uuid,?::uuid)",String.class,employer.id(),worker.id());
    }
    private static byte[] jpeg(int width,int height,boolean manyScans) throws Exception {
        var image=new java.awt.image.BufferedImage(width,height,java.awt.image.BufferedImage.TYPE_INT_RGB);
        var random=new java.util.Random(20);
        for(int y=0;y<height;y++) for(int x=0;x<width;x++) image.setRGB(x,y,random.nextInt());
        var writer=javax.imageio.ImageIO.getImageWritersByFormatName("jpeg").next();
        var options=writer.getDefaultWriteParam();
        options.setProgressiveMode(javax.imageio.ImageWriteParam.MODE_DEFAULT);
        var bytes=new java.io.ByteArrayOutputStream();
        try(var output=new javax.imageio.stream.MemoryCacheImageOutputStream(bytes)) {
            writer.setOutput(output);
            writer.write(null,new javax.imageio.IIOImage(image,null,null),options);
        } finally { writer.dispose(); }
        if(!manyScans) return bytes.toByteArray();
        // Chép lại lượt quét cuối cùng 200 lần, tệp vẫn là JPEG hợp lệ.
        byte[] file=bytes.toByteArray();
        int last=file.length-2;
        while(file[last]!=(byte)0xFF || file[last+1]!=(byte)0xDA) last--;
        var result=new java.io.ByteArrayOutputStream();
        result.write(file,0,file.length-2);
        for(int i=0;i<200;i++) result.write(file,last,file.length-2-last);
        result.write(file,file.length-2,2);
        return result.toByteArray();
    }

    /** Từng kẹt vĩnh viễn: ADMIN yêu cầu bổ sung mà người gửi im lặng thì không ai kết luận được, tiền ký quỹ không ra khỏi hợp đồng. */
    @Test void silentReporterCannotFreezeTheMoney() throws Exception {
        var employer=register(); var worker=register(); var first=admin(1); var second=admin(2);
        String contract=submitted(employer,worker);
        db.queryForList("SELECT tb.open_dispute(gen_random_uuid(),?::uuid,?::uuid,'Bài làm sai yêu cầu.')",employer.id(),contract);
        String id=expect(200,"GET","me/disputes",employer,null).get(0).get("id").asText(), queue="admin/disputes/"+id+"/";
        expect(204,"POST",queue+"CLAIM",first,Map.of("revision",0));
        expect(204,"POST",queue+"REQUEST_INFO",first,Map.of("revision",1,"note","Cho biết bài sai ở đâu."));
        expect(403,"POST",queue+"CLAIM",second,Map.of("revision",2)); // người giữ đơn vẫn đang làm
        assertTrue(expect(200,"GET","admin/reports",second,null).toString().contains(contract));
        expect(204,"POST",queue+"RESOLVE",first,Map.of("revision",2,"award",20,"note","Người gửi không bổ sung."));
        assertEquals(20,expect(200,"GET","me/wallet",worker,null).get("balance").asInt());
        // Cả hai bên đều được báo kết quả, và đơn đã xong không còn trong danh sách chờ cũ.
        for(var side:List.of(employer,worker))
            assertTrue(expect(200,"GET","me/notifications",side,null).toString().contains("Người làm nhận 20 TimeCoin"));
        assertFalse(expect(200,"GET","admin/reports",second,null).toString().contains(contract));
        // Người gửi không thấy ai xử lý. ADMIN thì thấy.
        assertFalse(expect(200,"GET","disputes/"+id,employer,null).toString().contains(first.id()));
        assertTrue(expect(200,"GET","disputes/"+id,second,null).toString().contains(first.id()));
    }
    private static String dispute(User opener,String contract) throws Exception {
        db.queryForList("SELECT tb.open_dispute(gen_random_uuid(),?::uuid,?::uuid,'Bài làm sai yêu cầu.')",opener.id(),contract);
        return expect(200,"GET","me/disputes",opener,null).get(0).get("id").asText();
    }
    private static String room(String contract) {
        return db.queryForObject("SELECT s.id FROM tb.contract c JOIN tb.job_submission s USING(job_id,worker_id) WHERE c.id=?::uuid",
                String.class,contract);
    }
    private static void chat(User sender,String room,String text) {
        db.update("INSERT INTO tb.negotiation_message(room_id,sender_id,body) VALUES(?::uuid,?::uuid,?)",room,sender.id(),text);
    }
    @Test void adminReadsTheChatAndTheFileOfADispute() throws Exception {
        var employer=register(); var worker=register(); var reviewer=admin(1);
        String contract=submitted(employer,worker), room=room(contract);
        chat(worker,room,"Mai tôi nộp bài.");
        chat(worker,room(submitted(worker,employer)),"Hợp đồng khác của cùng hai người.");
        String id=dispute(employer,contract), path="admin/disputes/"+id;
        expect(204,"POST","negotiations/"+room+"/messages",worker,Map.of("text","Tôi đã làm đúng mô tả."));
        var proofs=expect(200,"GET",path+"/evidence",reviewer,null);
        assertTrue(proofs.at("/contract/terms").asText().contains("Việc của F08"));
        assertEquals(4,proofs.at("/contract/file_size").asInt());
        assertFalse(proofs.at("/contract/submitted_at").isNull());
        assertEquals(2,proofs.get("messages").size()); // không lẫn chat của hợp đồng khác
        assertEquals("Mai tôi nộp bài.",proofs.at("/messages/0/body").asText()); // tin cũ trước
        assertFalse(proofs.at("/messages/0/by_employer").asBoolean());
        assertEquals("Tôi đã làm đúng mô tả.",proofs.at("/messages/1/body").asText()); // nhắn sau khi mở tranh chấp vẫn thấy
        var file=call("GET",path+"/file",reviewer,null);
        assertEquals("xong",file.body());
        assertTrue(file.headers().firstValue("Content-Disposition").orElse("").startsWith("attachment"));
        // Hai bên và khách không vào được đường của ADMIN.
        for(String route:List.of("/evidence","/file")) {
            expect(401,"GET",path+route,null,null);
            for(var side:List.of(employer,worker)) expect(403,"GET",path+route,side,null);
        }
        // Chat dài không bị cắt: 101 hàng ở trang đầu nghĩa là còn trang sau.
        for(int i=3;i<=101;i++) chat(employer,room,"Tin "+i);
        assertEquals(101,expect(200,"GET",path+"/evidence",reviewer,null).get("messages").size());
        var last=expect(200,"GET",path+"/evidence?page=1",reviewer,null).get("messages");
        assertEquals("Tin 101",last.at("/0/body").asText());
        assertEquals(1,last.size());
        expect(400,"GET",path+"/evidence?page=-1",reviewer,null);
        // Phân xử xong vẫn xem lại được, kể cả ADMIN khác.
        expect(204,"POST",path+"/CLAIM",reviewer,Map.of("revision",0));
        expect(204,"POST",path+"/RESOLVE",reviewer,Map.of("revision",1,"award",50,"note","Bài làm đúng mô tả."));
        assertEquals(101,expect(200,"GET",path+"/evidence",admin(2),null).get("messages").size());
    }
    /** Tố cáo thường không phải là lý do để mở chat riêng, và ADMIN không được xem bằng chứng vụ của chính mình. */
    @Test void evidenceIsOnlyForIndependentAdminsAndRealDisputes() throws Exception {
        var employer=register(); var party=admin(1); var other=admin(2);
        String contract=submitted(employer,party);
        String report=expect(201,"POST","disputes",employer,Map.of("contractId",contract,"category","OTHER",
                "reason","Người làm nói lời khó nghe.")).get("id").asText();
        String id=dispute(employer,contract);
        for(String route:List.of("/evidence","/file")) {
            expect(404,"GET","admin/disputes/"+report+route,other,null);
            expect(404,"GET","admin/disputes/"+UUID.randomUUID()+route,other,null);
            expect(404,"GET","admin/disputes/"+id+route,party,null);
            assertEquals(200,call("GET","admin/disputes/"+id+route,other,null).statusCode());
        }
        expect(404,"GET","disputes/"+report,party,null); // người bị tố cáo vẫn không biết có đơn
        assertFalse(expect(200,"GET","me/disputes",party,null).toString().contains(report));
        expect(204,"POST","admin/disputes/"+id+"/CLAIM",other,Map.of("revision",0));
        expect(204,"POST","admin/disputes/"+id+"/RESOLVE",other,Map.of("revision",1,"award",0,"note","Bài làm sai mô tả."));
    }
    @Test void theOtherSideReadsTheReasonButCannotAct() throws Exception {
        var employer=register(); var worker=register(); var outsider=register(); var reviewer=admin(1);
        String id=dispute(employer,submitted(employer,worker)), path="disputes/"+id;
        assertEquals(id,expect(200,"GET","me/disputes",worker,null).at("/0/id").asText());
        assertEquals("Bài làm sai yêu cầu.",expect(200,"GET",path,worker,null).at("/events/0/note").asText());
        expect(404,"GET",path,outsider,null);
        assertEquals(0,expect(200,"GET","me/disputes",outsider,null).size());
        expect(204,"POST","admin/"+path+"/CLAIM",reviewer,Map.of("revision",0));
        expect(204,"POST","admin/"+path+"/REQUEST_INFO",reviewer,Map.of("revision",1,"note","Cho biết bài sai ở đâu."));
        var image=new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(4,4,1),"png",image);
        assertEquals(204,upload(employer,path+"/supplement",Map.of("revision",2,"note","Bài thiếu phần cuối."),image.toByteArray()).statusCode());
        expect(404,"POST",path+"/supplement",worker,Map.of("revision",3,"note","Người khác bổ sung hộ."));
        expect(404,"POST",path+"/withdraw",worker,Map.of("revision",3));
        assertEquals(200,call("GET",path+"/images/3",employer,null).statusCode());
        assertEquals(404,call("GET",path+"/images/3",worker,null).statusCode()); // ảnh gửi riêng cho ADMIN
        expect(204,"POST","admin/"+path+"/RESOLVE",reviewer,Map.of("revision",3,"award",20,"note","Bài thiếu một phần."));
        var seen=expect(200,"GET",path,worker,null);
        assertEquals("Bài thiếu một phần.",seen.at("/events/4/note").asText());
        assertEquals(20,seen.at("/report/award").asInt());
        assertFalse(seen.toString().contains(reviewer.id())); // không lộ ai xử lý
    }
    /** "Được lưu lại" dựa vào quyền database: ứng dụng chỉ thêm và đọc, không sửa nội dung, không xóa. */
    @Test void theAppCannotRewriteTheEvidence() {
        for(String sql:List.of("DELETE FROM tb.negotiation_message","UPDATE tb.negotiation_message SET body='sửa'",
                "UPDATE tb.negotiation_message SET sent_at=now()","DELETE FROM tb.evidence_file","UPDATE tb.evidence_file SET data='x'")) {
            var refused=assertThrows(org.springframework.dao.DataAccessException.class,()->db.update(sql+" WHERE false"),sql);
            assertTrue(refused.getMostSpecificCause().getMessage().contains("permission denied"),sql);
        }
    }
    /** Từng bị chặn mãi mãi sau khi rút. API cũ từng báo 400 "Dữ liệu không hợp lệ" khi hết lượt gửi. */
    @Test void contractCanBeReportedAgainAndTheOldRouteExplainsTheQuota() throws Exception {
        var employer=register(); var worker=register();
        var entry=Map.of("contractId",submitted(employer,worker),"category","OTHER","reason","Người thuê đòi làm thêm việc.");
        for(int i=0;i<5;i++) {
            String id=expect(201,"POST","disputes",worker,entry).get("id").asText();
            if(i==0) expect(409,"POST","disputes",worker,entry); // đơn đầu còn đang mở
            expect(204,"POST","disputes/"+id+"/withdraw",worker,Map.of("revision",0));
        }
        var refused=expect(429,"POST","contracts/"+entry.get("contractId")+"/report",worker,Map.of("reason","Người thuê đòi làm thêm việc."));
        assertEquals("REPORT_LIMIT",refused.get("code").asText());
    }
    /** Từng chỉ tìm được khi gõ đúng hoa thường và đủ dấu. */
    @Test void searchIgnoresCaseAndVietnameseMarks() throws Exception {
        String code=UUID.randomUUID().toString().substring(0,8);
        var owner=register();
        db.queryForList("SELECT tb.confirm_email(?::uuid)",owner.id()); // có 50 coin để đăng tin
        String id=expect(201,"POST","jobs",owner,Map.of("title","HỌC ĐẠI SỐ "+code,"description","Bài tập","skillCode","java",
                "workMode","ONLINE","requiredLevel",0,"price",10,"maxApplicants",2,
                "deadline",java.time.Instant.now().plusSeconds(86400).toString())).get("id").asText();
        var reader=register();
        for(String text:List.of("học đại số","hoc dai so","HỌC ĐẠI SỐ")) {
            String q=java.net.URLEncoder.encode(text+" "+code,java.nio.charset.StandardCharsets.UTF_8);
            assertEquals(id,expect(200,"GET","disputes/subjects?type=jobId&q="+q,reader,null).at("/0/id").asText(),text);
        }
    }
    @Test void jpegWithTooManyScansIsRefused() throws Exception {
        assertEquals(415,upload(register(),register(),jpeg(64,64,true)).statusCode());
    }
    /** Ảnh chụp 3 MB từng bị 413 vì bản PNG nặng hơn 5 MB. */
    @Test void photoIsShrunkUntilThePngFits() throws Exception {
        var owner=register();
        var response=upload(owner,register(),jpeg(2592,1944,false));
        assertEquals(201,response.statusCode(),response.body());
        var saved=HTTP.send(HttpRequest.newBuilder(URI.create(base+"disputes/"+JSON.readTree(response.body()).get("id").asText()+"/images/0"))
                .header("Authorization","Bearer "+owner.jwt()).build(),HttpResponse.BodyHandlers.ofByteArray());
        var image=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(saved.body()));
        assertTrue(saved.body().length<=5*1024*1024 && image.getWidth()>1000,image.getWidth()+" px");
    }
    /** Gõ %64isputes thay cho disputes từng lọt qua giới hạn hai tệp cùng lúc của mỗi người. */
    @Test void encodedAddressHasTheSameUploadLimit() throws Exception {
        var owner=register(); var target=register();
        var hanging=new java.util.ArrayList<java.net.Socket>(); // khai báo 1000 byte nhưng chưa gửi byte nào
        try {
            for(int i=0;i<2;i++) {
                var socket=new java.net.Socket("127.0.0.1",app.getWebServer().getPort());
                hanging.add(socket);
                socket.getOutputStream().write(("POST /api/v1/%64isputes HTTP/1.1\r\nHost: localhost\r\nAuthorization: Bearer "
                        +owner.jwt()+"\r\nContent-Type: multipart/form-data; boundary=x\r\nContent-Length: 1000\r\n\r\n").getBytes());
            }
            Thread.sleep(500);
            assertEquals(429,upload(owner,"%64isputes",report(target.id()),new byte[]{1}).statusCode());
        } finally { for(var socket:hanging) socket.close(); }
    }
}
