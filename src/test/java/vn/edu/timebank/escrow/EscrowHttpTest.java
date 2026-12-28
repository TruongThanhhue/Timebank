package vn.edu.timebank.escrow;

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
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import vn.edu.timebank.TimeBankApplication;
import static org.junit.jupiter.api.Assertions.*;

/** Luồng F12 → F03 → F13 → F14 → F06. Chỉ chạy với DB tạm của tools/identity.ps1. */
@EnabledIfSystemProperty(named="timebank.test.identity",matches="true")
class EscrowHttpTest {
    private static final HttpClient HTTP=HttpClient.newHttpClient();
    private static final ObjectMapper JSON=new ObjectMapper();
    private static ServletWebServerApplicationContext app;
    private static String base;
    private static JdbcTemplate db;
    private record User(String id,String jwt) {}
    private record Deal(User a,User b,String room) {}

    @BeforeAll static void start() {
        assertEquals("tb_app_test",System.getenv("BUSINESS_DB_USER"));
        assertTrue(System.getenv("BUSINESS_DB_URL").startsWith("jdbc:postgresql://127.0.0.1:"));
        app=(ServletWebServerApplicationContext)new SpringApplicationBuilder(TimeBankApplication.class)
                .run("--server.port=0","--logging.level.root=WARN","--spring.main.banner-mode=off");
        base="http://127.0.0.1:"+app.getWebServer().getPort()+"/api/v1/";
        db=app.getBean("businessJdbc",JdbcTemplate.class);
    }
    @AfterAll static void stop(){if(app!=null)app.close();}

    private static HttpResponse<String> call(UUID key,String method,String route,User user,Object value) throws Exception {
        var req=HttpRequest.newBuilder(URI.create(base+route)).timeout(Duration.ofSeconds(20));
        if(key!=null)req.header("Idempotency-Key",key.toString());
        if(user!=null)req.header("Authorization","Bearer "+user.jwt());
        if(value!=null)req.header("Content-Type","application/json");
        return HTTP.send(req.method(method,value==null?HttpRequest.BodyPublishers.noBody():
                HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(value))).build(),HttpResponse.BodyHandlers.ofString());
    }
    private static JsonNode expect(int status,UUID key,String method,String route,User user,Object value) throws Exception {
        var response=call(key,method,route,user,value);
        assertEquals(status,response.statusCode(),method+" "+route+" "+response.body());
        return response.body().isEmpty()?null:JSON.readTree(response.body());
    }
    private static JsonNode post(int status,String route,User user,Object value) throws Exception {
        return expect(status,UUID.randomUUID(),"POST",route,user,value);
    }
    private static JsonNode get(User user,String path) throws Exception { return expect(200,null,"GET",path,user,null); }
    private static String code(JsonNode error) { return error.get("code").asText(); }

    private static User register() throws Exception {
        var body=Map.of("email","f13-"+UUID.randomUUID()+"@example.test","password","TimeBank123!");
        String id=post(201,"auth/register",null,body).get("memberId").asText();
        return new User(id,post(200,"auth/login",null,body).get("accessToken").asText());
    }
    /** Đã xác minh email nên có 50 coin. Đường gửi email được thử ở IdentityHttpTest. */
    private static User welcomed() throws Exception {
        var user=register();
        db.queryForList("SELECT tb.confirm_email(?::uuid)",user.id());
        return user;
    }
    /** Người làm xong một việc giá price cho một người thuê mới. */
    private static void work(User worker,int price) throws Exception {
        var d=deal(welcomed(),worker,price);
        String id=hold(d);
        step(d,id,"START");
        step(d,id,"SUBMIT");
        post(204,"escrows/"+id+"/release",d.a(),null);
    }
    private static long limit(User u) throws Exception { return get(u,"me/wallet").get("creditLimit").asLong(); }
    /** A đăng tin giá price, B ứng tuyển, A chọn B. */
    private static Deal deal(User a,User b,int price) throws Exception { return deal(a,b,price,"ONLINE"); }
    private static Deal deal(User a,User b,int price,String mode) throws Exception {
        String job=post(201,"jobs",a,Map.of("title","Ôn Java","description","Bài tập","skillCode","java","workMode",mode,
                "requiredLevel",0,"price",price,"maxApplicants",2,"deadline",Instant.now().plusSeconds(86400).toString())).get("id").asText();
        String room=post(201,"jobs/"+job+"/applications",b,Map.of("revision",0,"message","Tôi làm được")).get("id").asText();
        post(200,"job-applications/"+room+"/accept",a,null);
        var d=new Deal(a,b,room);
        agree(d,price);
        return d;
    }
    private static Deal deal(int price) throws Exception { return deal(welcomed(),register(),price); }
    /** Mỗi lần gọi trả một khung giờ mới để các thử nghiệm không trùng lịch nhau. */
    private static final java.util.concurrent.atomic.AtomicInteger SLOTS=new java.util.concurrent.atomic.AtomicInteger();
    private static Instant slot() { return Instant.now().plusSeconds(86400+SLOTS.incrementAndGet()*7200L); }
    private static void agree(Deal d,int price) throws Exception { agree(d,price,slot()); }
    /** B đề xuất 2 giờ với giá mới trong chat F03, A đồng ý. */
    private static void agree(Deal d,int price,Instant start) throws Exception { post(204,offer(d,price,start),d.a(),null); }
    /** Trả về đường dẫn để A đồng ý đề xuất vừa gửi. */
    private static String offer(Deal d,int price,Instant start) throws Exception {
        String room="negotiations/"+d.room();
        post(204,room+"/offers",d.b(),Map.of("hours",2,"price",price,"startsAt",start.toString()));
        var messages=get(d.a(),room+"/messages");
        return room+"/offers/"+messages.get(messages.size()-1).get("id").asText()+"/accept";
    }
    /** Gửi đúng phiên bản điều khoản đang hiện trên màn hình, giống giao diện. */
    private static Map<String,Object> order(Deal d) throws Exception {
        for(var e:get(d.a(),"escrows"))
            if(e.get("submissionId").asText().equals(d.room())) return Map.of("submissionId",d.room(),"termsHash",e.get("termsHash").asText());
        throw new AssertionError("Không thấy đơn đã chọn");
    }
    private static String hold(Deal d) throws Exception { return post(201,"escrows",d.a(),order(d)).get("contractId").asText(); }
    private static void checkIn(Deal d,String id) throws Exception {
        db.queryForList("SELECT tb.test_arrive(?::uuid)",id);
        assertEquals(List.of("CHECK_IN_CODE","CANCEL"),actions(d.a()));
        assertEquals(List.of("CHECK_IN","REFUND","DISPUTE"),actions(d.b()));
        String route="contracts/"+id+"/check-in/otp";
        String code=post(200,route,d.a(),null).get("code").asText();
        assertTrue(post(200,route+"/verify",d.b(),Map.of("code",code)).get("accepted").asBoolean());
    }

    private static void step(Deal d,String contract,String action) throws Exception {
        if(action.equals("START")) {
            db.queryForList("SELECT tb.test_arrive(?::uuid)",contract); // giả lập đã tới giờ hẹn
            post(200,"contracts/"+contract+"/start",d.b(),null);
        }
        else assertEquals(200,upload(d.b(),contract).statusCode());
    }
    private static HttpResponse<String> upload(User u,String contract) throws Exception { return upload(UUID.randomUUID(),u,contract); }
    private static HttpResponse<String> upload(UUID key,User u,String contract) throws Exception {
        return HTTP.send(HttpRequest.newBuilder(URI.create(base+"contracts/"+contract+"/file"))
                .header("Idempotency-Key",key.toString()).header("Authorization","Bearer "+u.jwt())
                .header("Content-Type","application/octet-stream").POST(HttpRequest.BodyPublishers.ofString("bài làm")).build(),
                HttpResponse.BodyHandlers.ofString());
    }
    private static long balance(User u) throws Exception { return get(u,"me/wallet").get("balance").asLong(); }
    private static JsonNode only(User u) throws Exception { return get(u,"escrows").get(0); }

    @Test void holdsTheNegotiatedPriceAndReleasesIt() throws Exception {
        var d=deal(30);
        agree(d,50);
        assertEquals("READY",only(d.a()).get("state").asText());
        assertEquals(50,only(d.a()).get("amount").asLong());
        expect(403,UUID.randomUUID(),"POST","escrows",d.b(),order(d));

        String id=hold(d),own="escrows/"+id;
        assertEquals(0,balance(d.a()));
        assertEquals(50,get(d.a(),"me/summary").get("held").asLong());
        assertEquals("ALREADY_HELD",code(post(409,"escrows",d.a(),order(d))));
        // Đã ký quỹ thì chat F03 không đổi giá được nữa.
        assertEquals("PRICE_LOCKED",code(post(409,"negotiations/"+d.room()+"/offers",d.b(),Map.of("hours",2,"price",90,"startsAt",slot().toString()))));
        assertEquals("RELEASE_NOT_ALLOWED",code(post(409,own+"/release",d.a(),null)));

        step(d,id,"START");
        step(d,id,"SUBMIT");
        assertFalse(only(d.a()).get("autoReleaseAt").isNull());
        post(403,own+"/release",d.b(),null);
        var key=UUID.randomUUID();
        for(int i=0;i<2;i++) expect(204,key,"POST",own+"/release",d.a(),null); // gửi lại không trả hai lần
        assertEquals(48,balance(d.b())); // phí 4% của 50 là 2
        assertEquals(0,balance(d.a()));
        assertEquals("RELEASED",only(d.b()).get("state").asText());
        assertEquals("ALREADY_SETTLED",code(post(409,own+"/cancel",d.a(),Map.of("penalty",99))));
        assertEquals("PAYOUT",get(d.b(),"me/statement").at("/entries/0/reason").asText());
    }

    @Test void refundAndDynamicPenalty() throws Exception {
        var free=deal(40);
        String id=hold(free);
        post(409,"escrows/"+id+"/refund",free.a(),null);
        post(204,"escrows/"+id+"/refund",free.b(),null);
        assertEquals(50,balance(free.a()));

        var d=deal(welcomed(),welcomed(),45);
        id=hold(d);
        assertEquals(0,only(d.a()).get("penalty").asLong());
        step(d,id,"START");
        assertEquals(4,only(d.a()).get("penalty").asLong());
        // V37: đã bắt đầu thì người thuê không tự hủy, phải mở tranh chấp.
        assertEquals("CANCEL_REQUIRES_DISPUTE",code(post(409,"escrows/"+id+"/cancel",d.a(),Map.of("penalty",4))));
        // Người làm hủy được. Màn hình cũ còn ghi phạt 0: hoàn tác, chưa trừ tiền.
        assertEquals("PENALTY_CHANGED",code(post(409,"escrows/"+id+"/cancel",d.b(),Map.of("penalty",0))));
        assertEquals("STARTED",only(d.a()).get("state").asText());
        assertEquals(5,balance(d.a()));
        post(204,"escrows/"+id+"/cancel",d.b(),Map.of("penalty",4));
        assertEquals(54,balance(d.a())); // nhận lại 45 và 4 tiền phạt
        assertEquals(46,balance(d.b()));
        assertEquals("CANCELLED",only(d.b()).get("state").asText());
    }

    @Test void overdraftDebtAndStrangers() throws Exception {
        var a=welcomed(); var b=register();
        var d=deal(a,b,50); agree(d,51); // đăng tin vừa đủ tiền, thương lượng lên quá số dư
        assertEquals("CREDIT_LIMIT",code(post(409,"escrows",a,order(d))));
        assertEquals(50,balance(a)); // tài khoản mới chỉ tiêu được quà, không được nợ
        work(a,50); work(a,50);
        assertEquals(0,limit(a));
        work(a,50);
        assertEquals(100,limit(a)); // xong 3 việc cho 3 người, đã kiếm 144
        d=deal(a,b,294); agree(d,295);
        assertEquals("CREDIT_LIMIT",code(post(409,"escrows",a,order(d))));
        var small=deal(a,b,1);
        String id=hold(deal(a,b,294)); // 194 coin đang có và 100 được nợ
        assertEquals(-100,balance(a));
        assertEquals("REPAY_BEFORE_HIRING",code(post(409,"escrows",a,order(small))));

        var stranger=register();
        assertEquals(0,get(stranger,"escrows").size());
        post(403,"escrows/"+id+"/cancel",stranger,Map.of("penalty",0));
        post(403,"escrows/"+id+"/refund",stranger,null);
        post(404,"escrows/"+UUID.randomUUID()+"/release",a,null);
        expect(400,null,"POST","escrows/"+id+"/refund",b,null); // thiếu Idempotency-Key
        expect(401,null,"GET","escrows",null,null);
    }

    @Test void workerPenaltyBecomesDebtUpToTheLimit() throws Exception {
        var d=deal(welcomed(),welcomed(),50);
        hold(deal(d.b(),register(),50)); // tiêu hết quà, ví còn 0
        String id=hold(d);
        step(d,id,"START");
        post(204,"escrows/"+id+"/cancel",d.b(),Map.of("penalty",5));
        assertEquals(-5,balance(d.b())); // ví 0 vẫn phải chịu phạt
        assertEquals(55,balance(d.a()));

        // Người làm đang nợ đúng 100 vì đi thuê, nên ví không âm thêm.
        var worker=welcomed();
        for(int i=0;i<3;i++) work(worker,50);
        hold(deal(worker,register(),294));
        var full=deal(welcomed(),worker,50);
        id=hold(full);
        step(full,id,"START");
        post(204,"escrows/"+id+"/cancel",worker,Map.of("penalty",5));
        assertEquals(-100,balance(worker));
        var cancelled=only(worker); // phạt 5 nhưng ví đã chạm sàn nên thu 0
        assertEquals(5,cancelled.get("penalty").asLong());
        assertEquals(0,cancelled.get("paidPenalty").asLong());
        assertEquals(50,balance(full.a()));

        // Đang nợ vẫn được nhận việc, tiền công tự trừ nợ.
        var next=deal(welcomed(),d.b(),50);
        id=hold(next);
        step(next,id,"START");
        step(next,id,"SUBMIT");
        post(204,"escrows/"+id+"/release",next.a(),null);
        assertEquals(43,balance(d.b()));
    }

    /** V42. Nếu tài khoản chưa xác minh email được nợ tiền phạt thì ai cũng tự in coin được bằng tài khoản phụ. */
    @Test void unverifiedWorkerPaysThePenaltyOnlyFromTheWallet() throws Exception {
        var worker=register();
        for(int paid:List.of(0,5)) {
            var d=deal(welcomed(),worker,50);
            String id=hold(d);
            step(d,id,"START");
            post(204,"escrows/"+id+"/cancel",worker,Map.of("penalty",5));
            assertEquals(50+paid,balance(d.a()));
            assertEquals(paid,only(worker).get("paidPenalty").asLong());
            assertEquals(0,balance(worker));
            if(paid==0) { // có 5 coin trong ví thì vẫn thu đủ
                work(worker,5);
                assertEquals(5,balance(worker));
            }
        }
    }

    @Test void removedRoutesAreGone() throws Exception {
        var a=register();
        String id=UUID.randomUUID().toString();
        for(var route:List.of("contracts","contracts/"+id+"/finish","contracts/"+id+"/progress","jobs/"+id+"/fixed-price","jobs/"+id+"/chat/"+id,"jobs/"+id+"/offer/"+id))
            assertEquals(404,call(UUID.randomUUID(),"POST",route,a,Map.of()).statusCode(),route);
    }

    @Test void twoHoldsAtOnceChargeOnlyOnce() throws Exception {
        for(int i=0;i<4;i++) {
            var d=deal(20);
            try(var pool=Executors.newFixedThreadPool(2)) {
                var body=order(d);
                var one=pool.submit(()->call(UUID.randomUUID(),"POST","escrows",d.a(),body).statusCode());
                var two=pool.submit(()->call(UUID.randomUUID(),"POST","escrows",d.a(),body).statusCode());
                assertEquals(List.of(201,409),Stream.of(one.get(),two.get()).sorted().toList());
            }
            assertEquals(30,balance(d.a()));
        }
    }

    @Test void holdRefusesTermsTheEmployerHasNotSeen() throws Exception {
        var d=deal(30);
        var old=order(d);
        agree(d,45); // chốt giá mới sau khi màn hình của A đã hiện 30
        assertEquals("TERMS_CHANGED",code(post(409,"escrows",d.a(),old)));
        assertEquals("READY",only(d.a()).get("state").asText());
        assertEquals(50,balance(d.a()));
        post(400,"escrows",d.a(),Map.of("submissionId",d.room())); // không gửi phiên bản
        String seen=only(d.b()).get("termsHash").asText(); // hai bên thấy cùng một phiên bản
        String id=hold(d);
        assertEquals(seen,db.queryForObject("SELECT terms_hash FROM tb.contract WHERE id=?::uuid",String.class,id));
        var terms=JSON.readTree(only(d.a()).get("terms").asText());
        assertEquals(45,terms.get("Giá").asInt());
        assertEquals(2,terms.get("Số giờ").asInt());
        assertThrows(org.springframework.dao.DataAccessException.class,
                () -> db.update("UPDATE tb.agreement SET hash='x' WHERE hash=?",seen));
        assertEquals(5,balance(d.a()));
    }

    @Test void holdReservesTheAgreedSlot() throws Exception {
        var worker=register();
        var start=slot();
        var one=deal(welcomed(),worker,20); agree(one,20,start);
        var before=only(one.a()).get("termsHash").asText();
        agree(one,20,start.plusSeconds(60)); // cùng giá, chỉ đổi giờ, vẫn là phiên bản khác
        assertNotEquals(before,only(one.a()).get("termsHash").asText());
        agree(one,20,start);
        var key=UUID.randomUUID(); var body=order(one);
        String id=expect(201,key,"POST","escrows",one.a(),body).get("contractId").asText();
        assertEquals(id,expect(201,key,"POST","escrows",one.a(),body).get("contractId").asText());

        var two=deal(welcomed(),worker,20);
        String agreed=only(two.a()).get("termsHash").asText();
        assertEquals("SLOT_TAKEN",code(post(409,offer(two,20,start.plusSeconds(3600)),two.a(),null))); // chồng một giờ
        assertEquals(agreed,only(two.a()).get("termsHash").asText());
        assertEquals(50,balance(two.a()));
        var next=deal(welcomed(),worker,20); agree(next,20,start.plusSeconds(7200)); // nối tiếp thì được
        hold(next);
        post(204,"escrows/"+id+"/refund",worker,null); // trả tiền thì lịch cũng trống lại
        agree(two,20,start);
        hold(two);

        // Lịch hẹn F04 đã xác nhận và giờ tự đánh dấu bận cũng chặn ký quỹ.
        var busy=deal(20); var at=slot(); agree(busy,20,at);
        db.update("INSERT INTO tb.availability(member_id,starts_at,ends_at,busy) VALUES(?::uuid,?,?,true)",busy.b().id(),
                java.sql.Timestamp.from(at.plusSeconds(60)),java.sql.Timestamp.from(at.plusSeconds(120)));
        assertEquals("SLOT_TAKEN",code(post(409,"escrows",busy.a(),order(busy))));
        var booked=deal(20); at=slot(); agree(booked,20,at);
        db.update("""
                INSERT INTO tb.booking(id,requester_id,recipient_id,title,skill_code,work_mode,starts_at,ends_at,status,created_at,updated_at)
                SELECT gen_random_uuid(),?::uuid,?::uuid,'Hẹn','java','ONLINE',t,t+interval '1 hour','CONFIRMED',now(),now()
                FROM date_bin('15 minutes',?,'2000-01-01'::timestamptz) t
                """,register().id(),booked.b().id(),java.sql.Timestamp.from(at.plusSeconds(1800)));
        assertEquals("SLOT_TAKEN",code(post(409,"escrows",booked.a(),order(booked))));
        // Chiều ngược lại: F04 không còn coi khung giờ đã ký quỹ là rảnh.
        for(var u:List.of(two.a(),worker))
            db.update("INSERT INTO tb.availability(member_id,starts_at,ends_at) VALUES(?::uuid,?,?)",u.id(),
                    java.sql.Timestamp.from(start),java.sql.Timestamp.from(start.plusSeconds(7200)));
        assertEquals(0,db.queryForList("SELECT * FROM tb.scheduling_common_free(?::uuid,?::uuid,?,?,NULL)",two.a().id(),worker.id(),
                java.sql.Timestamp.from(start),java.sql.Timestamp.from(start.plusSeconds(7200))).size());
    }

    /** Hai người thuê cùng chốt một người làm vào giờ chồng nhau: chỉ một bên chốt được, bên kia giữ nguyên thỏa thuận cũ. */
    @Test void overlappingAgreementsAtOnceKeepOnlyOne() throws Exception {
        for(int i=0;i<4;i++) {
            var worker=register(); var start=slot();
            var one=deal(welcomed(),worker,20); var two=deal(welcomed(),worker,20);
            var before=List.of(only(one.a()).get("termsHash").asText(),only(two.a()).get("termsHash").asText());
            String first=offer(one,20,start),second=offer(two,20,start.plusSeconds(1800));
            try(var pool=Executors.newFixedThreadPool(2)) {
                var x=pool.submit(()->call(null,"POST",first,one.a(),null).statusCode());
                var y=pool.submit(()->call(null,"POST",second,two.a(),null).statusCode());
                assertEquals(List.of(204,409),Stream.of(x.get(),y.get()).sorted().toList());
                int lost=x.get()==409?0:1;
                assertEquals(before.get(lost),only(List.of(one,two).get(lost).a()).get("termsHash").asText());
                hold(one); hold(two); // hai giờ khác nhau nên cả hai đều ký quỹ được
            }
        }
    }

    @Test void workStartsOnlyFromTheAgreedTime() throws Exception {
        var d=deal(30);
        String id=hold(d);
        assertFalse(only(d.b()).get("startsAt").isNull());
        assertEquals("TOO_EARLY",code(post(409,"contracts/"+id+"/start",d.b(),null)));
        assertEquals("HELD",only(d.a()).get("state").asText());
        post(204,"escrows/"+id+"/cancel",d.a(),Map.of("penalty",0)); // hủy trước giờ hẹn không bị phạt
        assertEquals(50,balance(d.a()));
    }

    @Test void oldContractIsStillReachableAfterManyNewOnes() throws Exception {
        var d=deal(30);
        String id=hold(d);
        step(d,id,"START");
        step(d,id,"SUBMIT");
        db.queryForList("SELECT tb.test_many_rooms(?::uuid,?::uuid,205)",d.a().id(),d.b().id());
        for(var list:List.of("negotiations id","escrows submissionId")) {
            var part=list.split(" ");
            var seen=new java.util.ArrayList<String>();
            JsonNode page;
            do {
                page=get(d.a(),part[0]+(seen.isEmpty()?"":"?before="+seen.getLast()));
                page.forEach(e->seen.add(e.get(part[1]).asText()));
            } while(page.size()==100);
            assertEquals(206,seen.size());
            assertEquals(206,new java.util.HashSet<>(seen).size());
            assertEquals(d.room(),seen.getLast());
        }
        var due=get(d.a(),"escrows?state=SUBMITTED"); // không cần lật trang vẫn thấy khoản chờ duyệt
        assertEquals(1,due.size());
        assertEquals(id,due.at("/0/contractId").asText());
        post(204,"escrows/"+id+"/release",d.a(),null);
    }

    /** Yêu cầu đầu còn mở giao dịch, yêu cầu gửi lại cùng khóa phải chờ qua giờ bắt đầu. */
    @Test void sameKeyGetsSameContractEvenAfterTheStartTime() throws Exception {
        var d=deal(30);
        var start=Instant.now().plusSeconds(4);
        agree(d,30,start);
        var key=UUID.randomUUID(); var body=order(d);
        String job=db.queryForObject("SELECT job_id::text FROM tb.escrow_board WHERE submission_id=?::uuid",String.class,d.room());
        try(var first=db.getDataSource().getConnection(); var pool=Executors.newSingleThreadExecutor()) {
            first.setAutoCommit(false);
            String id;
            try(var s=first.prepareStatement("SELECT tb.hold(?::uuid,?::uuid,?::uuid,?::uuid,?)")) {
                int i=0;
                for(var v:List.of(key.toString(),d.a().id(),job,d.b().id(),body.get("termsHash").toString())) s.setString(++i,v);
                var row=s.executeQuery(); row.next(); id=row.getString(1);
            }
            var second=pool.submit(()->call(key,"POST","escrows",d.a(),body));
            Thread.sleep(Duration.between(Instant.now(),start).toMillis()+300);
            assertFalse(second.isDone()); // đang chờ yêu cầu đầu
            first.commit();
            first.setAutoCommit(true);
            assertEquals(201,second.get().statusCode(),second.get().body());
            assertEquals(id,JSON.readTree(second.get().body()).get("contractId").asText());
        }
        assertEquals(20,balance(d.a()));
        // Cùng khóa mà khác điều khoản: tiền đã giữ nên không được báo "chưa trừ tiền".
        assertEquals("IDEMPOTENCY_CONFLICT",code(expect(409,key,"POST","escrows",d.a(),Map.of("submissionId",d.room(),"termsHash","khác"))));
    }

    /** Ký quỹ còn mở giao dịch thì F03 phải chờ, rồi thấy giá đã khóa. Đọc trước khi khóa sẽ làm hỏng bài này. */
    @Test void offerDuringAnOpenHoldIsRefused() throws Exception {
        var d=deal(30);
        var body=order(d);
        String job=db.queryForObject("SELECT job_id::text FROM tb.escrow_board WHERE submission_id=?::uuid",String.class,d.room());
        try(var first=db.getDataSource().getConnection(); var pool=Executors.newSingleThreadExecutor()) {
            first.setAutoCommit(false);
            try(var s=first.prepareStatement("SELECT tb.hold(gen_random_uuid(),?::uuid,?::uuid,?::uuid,?)")) {
                int i=0;
                for(var v:List.of(d.a().id(),job,d.b().id(),body.get("termsHash").toString())) s.setString(++i,v);
                s.executeQuery();
            }
            var offer=pool.submit(()->call(null,"POST","negotiations/"+d.room()+"/offers",d.b(),
                    Map.of("hours",2,"price",90,"startsAt",slot().toString())));
            Thread.sleep(500);
            assertFalse(offer.isDone());
            first.commit();
            first.setAutoCommit(true);
            assertEquals(409,offer.get().statusCode());
            assertEquals("PRICE_LOCKED",code(JSON.readTree(offer.get().body())));
        }
    }

    /** Phiên này chạy sql nhưng chưa commit, tức là đang giữ khóa. Yêu cầu HTTP kia phải chờ rồi mới được trả lời. */
    private static HttpResponse<String> whileHolding(String sql,List<String> args,java.util.concurrent.Callable<HttpResponse<String>> request) throws Exception {
        try(var first=db.getDataSource().getConnection(); var pool=Executors.newSingleThreadExecutor()) {
            first.setAutoCommit(false);
            try(var s=first.prepareStatement(sql)) {
                int i=0;
                for(var v:args) s.setString(++i,v);
                s.execute();
            }
            var second=pool.submit(request);
            Thread.sleep(500);
            assertFalse(second.isDone());
            first.commit();
            first.setAutoCommit(true);
            return second.get();
        }
    }
    private static boolean slotTaken(User u) {
        return db.queryForObject("SELECT tb.contract_busy(?::uuid,now(),now()+interval '1 minute')",Boolean.class,u.id());
    }

    /** V37-02: người làm vừa bấm Bắt đầu, chưa commit thì người thuê bấm hủy. Giá 5 nên phạt 10% là 0, PENALTY_CHANGED không đỡ được. */
    @Test void employerCancelCannotSlipPastAStartInProgress() throws Exception {
        var d=deal(5);
        String id=hold(d),cancel="escrows/"+id+"/cancel";
        db.queryForList("SELECT tb.test_arrive(?::uuid)",id);
        var key=UUID.randomUUID();
        var answer=whileHolding("SELECT tb.progress(gen_random_uuid(),?::uuid,?::uuid,'START')",List.of(d.b().id(),id),
                ()->call(key,"POST",cancel,d.a(),Map.of("penalty",0)));
        assertEquals(409,answer.statusCode(),"đã bắt đầu mà người thuê vẫn hủy được");
        assertEquals("CANCEL_REQUIRES_DISPUTE",code(JSON.readTree(answer.body())));
        assertEquals("CANCEL_REQUIRES_DISPUTE",code(expect(409,key,"POST",cancel,d.a(),Map.of("penalty",0)))); // gửi lại cùng khóa
        assertEquals("STARTED",only(d.a()).get("state").asText());
        assertEquals(0,only(d.a()).get("paidPenalty").asLong());
        assertEquals(45,balance(d.a())); // 5 vẫn nằm trong ví ký quỹ
        assertEquals(5,get(d.a(),"me/summary").get("held").asLong());
        assertTrue(slotTaken(d.a()) && slotTaken(d.b()));
        assertEquals(200,upload(d.b(),id).statusCode()); // hợp đồng vẫn chạy tiếp bình thường
        post(204,"escrows/"+id+"/release",d.a(),null);
        assertEquals(5,balance(d.b())); // phí 4% của 5 làm tròn xuống 0
    }

    /** Chiều ngược lại: lệnh hủy giữ khóa trước thì lệnh bắt đầu phải thua, tiền và lịch về như cũ. */
    @Test void startCannotSlipPastACancelInProgress() throws Exception {
        var d=deal(5);
        String id=hold(d);
        db.queryForList("SELECT tb.test_arrive(?::uuid)",id);
        var cancelKey=UUID.randomUUID(); var startKey=UUID.randomUUID();
        var answer=whileHolding("SELECT tb.finish(?::uuid,?::uuid,?::uuid,'CANCEL')",List.of(cancelKey.toString(),d.a().id(),id),
                ()->call(startKey,"POST","contracts/"+id+"/start",d.b(),null));
        assertEquals(409,answer.statusCode(),answer.body());
        expect(409,startKey,"POST","contracts/"+id+"/start",d.b(),null);
        expect(204,cancelKey,"POST","escrows/"+id+"/cancel",d.a(),Map.of("penalty",0)); // gửi lại lệnh hủy: không hoàn tiền lần hai
        assertEquals("CANCELLED",only(d.b()).get("state").asText());
        assertEquals(0,only(d.a()).get("penalty").asLong());
        assertEquals(50,balance(d.a()));
        assertEquals(0,balance(d.b()));
        assertFalse(slotTaken(d.a()) || slotTaken(d.b()));
    }

    private static List<String> notes(User u) throws Exception {
        var out=new java.util.ArrayList<String>();
        get(u,"me/notifications").forEach(n->out.add(n.get("body").asText()));
        return out;
    }
    private static List<String> actions(User u) throws Exception {
        var out=new java.util.ArrayList<String>();
        only(u).get("actions").forEach(a->out.add(a.asText()));
        return out;
    }

    /** V37 · F13-1: việc tại chỗ, người làm đã làm, người thuê không đưa OTP mà hủy thì bị chặn. */
    @Test void employerCannotCancelAfterStartAndMustDispute() throws Exception {
        var d=deal(welcomed(),register(),50,"OFFLINE");
        String id=hold(d);
        checkIn(d,id);
        assertEquals(List.of("OTP","DISPUTE"),actions(d.a()));
        assertEquals("CANCEL_REQUIRES_DISPUTE",code(post(409,"escrows/"+id+"/cancel",d.a(),Map.of("penalty",5))));
        assertEquals("STARTED",only(d.a()).get("state").asText());
        post(200,"contracts/"+id+"/dispute",d.b(),Map.of("reason","Đã làm xong nhưng không được cấp mã"));
        assertEquals("FROZEN",only(d.a()).get("state").asText());
        assertTrue(notes(d.a()).stream().anyMatch(n->n.contains("tranh chấp")));
        assertTrue(notes(d.b()).stream().anyMatch(n->n.contains("tranh chấp")));
    }

    /** V37 · F13-4: chỉ bắt đầu trong khung giờ. Qua giờ thì hai bên rút tiền ra, không ai bị phạt. */
    @Test void startOnlyInsideTheAgreedSlot() throws Exception {
        var d=deal(30);
        String id=hold(d);
        db.queryForList("SELECT tb.test_slot_over(?::uuid)",id);
        assertEquals(List.of("REFUND"),actions(d.b()));
        assertEquals("SLOT_OVER",code(post(409,"contracts/"+id+"/start",d.b(),null)));
        post(204,"escrows/"+id+"/cancel",d.a(),Map.of("penalty",0));
        assertEquals(50,balance(d.a()));
    }

    /** V37 · F13-2, V37-05: nộp kết quả thì mỗi bên nhận đúng một thông báo có hạn 48 giờ, gửi lại cùng khóa không báo thêm. */
    @Test void submitNotifiesBothSidesOnce() throws Exception {
        var d=deal(20);
        String id=hold(d);
        step(d,id,"START");
        var key=UUID.randomUUID();
        for(int i=0;i<2;i++) assertEquals(200,upload(key,d.b(),id).statusCode());
        for(var user:List.of(d.a(),d.b())) {
            var submitted=notes(user).stream().filter(n->n.contains("đã nộp kết quả")).toList();
            assertEquals(1,submitted.size(),notes(user).toString());
            assertTrue(submitted.getFirst().contains("quá hạn sẽ tự giải ngân"),submitted.toString());
        }
        assertTrue(notes(register()).isEmpty()); // người ngoài không nhận
    }

    /** F06: danh sách lý do trong StatementService phải khớp ràng buộc của tb.transfer. Mã lạ báo lỗi, không trả danh sách rỗng. */
    @Test void statementFilterKnowsEveryLedgerReason() throws Exception {
        var user=register();
        var reasons=db.queryForList("""
                SELECT (regexp_matches(pg_get_constraintdef(oid),'''([A-Z]+)''','g'))[1]
                FROM pg_constraint WHERE conname='transfer_reason_check'
                """,String.class);
        assertTrue(reasons.contains("WELCOME"),reasons.toString());
        for(var reason:reasons) get(user,"me/statement?reason="+reason);
        for(var route:List.of("me/statement","me/statement.csv"))
            assertEquals("INVALID_FILTER",code(expect(400,null,"GET",route+"?reason=XXX",user,null)));
    }

    /** V37 · V36-05: F04 không cho thêm giờ bận trùng ca đã ký quỹ. Khung nối tiếp và sau khi hoàn tiền thì được. */
    @Test void busyTimeCannotOverlapAHeldShift() throws Exception {
        var d=deal(20);
        var start=slot().truncatedTo(java.time.temporal.ChronoUnit.MINUTES);
        agree(d,20,start);
        String id=hold(d);
        Map<String,Object> inside=Map.of("startsAt",start.plusSeconds(900).toString(),"endsAt",start.plusSeconds(2700).toString(),"busy",true);
        Map<String,Object> before=Map.of("startsAt",start.minusSeconds(3600).toString(),"endsAt",start.toString(),"busy",true);
        assertEquals("CONFIRMED_OVERLAP",code(post(409,"scheduling/availability",d.b(),inside)));
        assertEquals("CONFIRMED_OVERLAP",code(post(409,"scheduling/availability",d.a(),inside)));
        post(201,"scheduling/availability",d.b(),before);
        post(204,"escrows/"+id+"/refund",d.b(),null);
        post(201,"scheduling/availability",d.b(),inside);
    }

    /** F05 và F06: một người đổi quà đúng lúc ADMIN đảo lượt đổi của người khác. C giữ ví quỹ để hai lệnh gặp nhau. */
    @Test void redeemAndReversalOfTheSameRewardDoNotDeadlock() throws Exception {
        var a=register(); var b=register(); var c=register();
        for(var u:List.of(a,b,c)) db.queryForList("SELECT tb.test_earn(?::uuid)",u.id()); // mỗi người kiếm được 48
        var rewards=db.queryForList("SELECT id::text FROM tb.reward WHERE stock>=2 AND cost<=50 ORDER BY cost,id LIMIT 2",String.class);
        assertEquals(2,rewards.size());
        String gift=rewards.get(0),admin=db.queryForObject("SELECT id::text FROM tb.account WHERE role='ADMIN' AND active LIMIT 1",String.class);
        String stock="SELECT stock FROM tb.reward WHERE id=?::uuid", redeem="SELECT tb.redeem(?::uuid,?::uuid,?::uuid)", original=UUID.randomUUID().toString();
        db.queryForList(redeem,original,a.id(),gift);
        int before=db.queryForObject(stock,Integer.class,gift);
        try(var busy=db.getDataSource().getConnection(); var pool=Executors.newFixedThreadPool(2)) {
            busy.setAutoCommit(false);
            try(var s=busy.prepareStatement(redeem)) {
                s.setString(1,UUID.randomUUID().toString()); s.setString(2,c.id()); s.setString(3,rewards.get(1)); s.execute();
            }
            var reverse=pool.submit(()->db.queryForList("SELECT tb.reverse_command(?::uuid,?::uuid,?::uuid,'Quà đã hết hạn sử dụng')",UUID.randomUUID().toString(),admin,original));
            Thread.sleep(300);
            var other=pool.submit(()->db.queryForList(redeem,UUID.randomUUID().toString(),b.id(),gift));
            Thread.sleep(300);
            busy.commit();
            busy.setAutoCommit(true);
            reverse.get(); other.get();
        }
        assertEquals(before,db.queryForObject(stock,Integer.class,gift)); // trả 1, lấy 1
        assertEquals(48,balance(a));
    }

    @Test void onlyRealEvidenceSubmitsWork() throws Exception {
        var d=deal(welcomed(),register(),20,"OFFLINE");
        String id=hold(d),own="contracts/"+id;
        assertEquals(409,upload(d.b(),id).statusCode()); // chưa bắt đầu
        checkIn(d,id);
        assertTrue(upload(d.b(),id).body().contains("EVIDENCE_REQUIRED")); // việc tại chỗ cần OTP, không nhận tệp
        assertFalse(post(200,own+"/otp/verify",d.b(),Map.of("code","x")).get("accepted").asBoolean());
        assertEquals("STARTED",only(d.a()).get("state").asText());
        String otp=post(200,own+"/otp",d.a(),null).get("code").asText();
        var empty=java.util.Collections.singletonMap("code",null); // mã null từng được tính là đúng
        assertFalse(post(200,own+"/otp/verify",d.b(),empty).get("accepted").asBoolean());
        var key=UUID.randomUUID();
        for(int i=0;i<2;i++) assertTrue(expect(200,key,"POST",own+"/otp/verify",d.b(),Map.of("code",otp)).get("accepted").asBoolean());
        assertEquals("OTP_NOT_ALLOWED",code(post(409,own+"/otp",d.a(),null)));
        assertFalse(only(d.a()).get("autoReleaseAt").isNull());
    }

    @Test void employerReadsTheFileAndOpensADispute() throws Exception {
        var d=deal(20);
        String id=hold(d),own="contracts/"+id;
        step(d,id,"START");
        step(d,id,"SUBMIT");
        assertEquals("bài làm",call(null,"GET",own+"/file",d.a(),null).body());
        assertEquals("INVALID_REASON",code(post(400,own+"/dispute",d.a(),Map.of("reason","Sai"))));
        post(409,own+"/dispute",register(),Map.of("reason","Tôi không liên quan"));
        var key=UUID.randomUUID();
        for(int i=0;i<2;i++) expect(200,key,"POST",own+"/dispute",d.a(),Map.of("reason","Bài nộp không đúng yêu cầu"));
        assertEquals("IDEMPOTENCY_CONFLICT",code(expect(409,key,"POST",own+"/dispute",d.a(),Map.of("reason","Lý do đã sửa lại sau"))));
        assertEquals("FROZEN",only(d.b()).get("state").asText());
        assertEquals(1,db.queryForObject("SELECT count(*) FROM tb.report WHERE contract_id=?::uuid",Integer.class,id));
        assertEquals(List.of("DISPUTE"),kinds(id));
        // Tranh chấp cũ không có đơn (API trước V31) vẫn hiện cho ADMIN rà tay, đơn tố cáo giữ nguyên nhãn.
        var old=deal(20);
        String oldId=hold(old);
        post(200,"contracts/"+oldId+"/report",old.a(),Map.of("reason","Tố cáo thường, không phải tranh chấp"));
        db.queryForList("SELECT tb.progress(?::uuid,?::uuid,?::uuid,'DISPUTE',?::uuid)",
                UUID.randomUUID().toString(),old.a().id(),oldId,UUID.randomUUID().toString());
        assertEquals(List.of("REPORT","UNCLEAR"),kinds(oldId));
        assertEquals("FUNDS_FROZEN",code(post(409,"escrows/"+id+"/release",d.a(),null)));
    }

    private static List<String> kinds(String contract) {
        var admin=db.queryForObject("SELECT id FROM tb.account WHERE role='ADMIN' AND active LIMIT 1",UUID.class);
        return app.getBean(vn.edu.timebank.community.application.port.in.RulingUseCase.class).reports(admin).stream()
                .filter(r->r.get("contract_id").toString().equals(contract)).map(r->r.get("kind").toString()).sorted().toList();
    }

    /** S05. Ký quỹ và rút đơn cùng lúc: đúng một bên thắng, không có hợp đồng nào với người đã rút. */
    @Test void holdAndWithdrawTogetherHaveOneWinner() throws Exception {
        for(int i=0;i<6;i++) {
            var d=deal(20);
            var order=order(d);
            try(var pool=Executors.newFixedThreadPool(2)) {
                var hold=pool.submit(()->call(UUID.randomUUID(),"POST","escrows",d.a(),order));
                var withdraw=pool.submit(()->call(null,"POST","job-applications/"+d.room()+"/withdraw",d.b(),null));
                boolean held=hold.get().statusCode()==201;
                assertEquals(held?409:200,withdraw.get().statusCode(),withdraw.get().body());
                if(!held) assertTrue(List.of(404,409).contains(hold.get().statusCode()),hold.get().body());
                assertEquals(held?30:50,balance(d.a()));
            }
        }
    }

    @Test void closedAccountLeavesNoReadyEscrow() throws Exception {
        var d=deal(20);
        db.queryForList("SELECT tb.close_account(?::uuid)",d.a().id());
        db.queryForList("SELECT tb.confirm_email(?::uuid)",d.a().id()); // mở lại, tin cũ vẫn đóng
        assertFalse(get(d.b(),"negotiations").at("/0/canOffer").asBoolean());
        assertEquals("ROOM_CLOSED",code(post(409,"negotiations/"+d.room()+"/offers",d.b(),Map.of("hours",1,"price",9,"startsAt",slot().toString()))));
        assertEquals(0,get(d.b(),"escrows").size()); // không còn ghi "chờ ký quỹ"
    }
}
