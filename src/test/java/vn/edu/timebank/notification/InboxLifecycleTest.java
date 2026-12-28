package vn.edu.timebank.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import vn.edu.timebank.TimeBankApplication;
import static org.junit.jupiter.api.Assertions.*;

/** Giới hạn số luồng SSE và tắt máy chủ khi còn luồng mở. Cần database tạm như InboxHttpTest. */
@EnabledIfSystemProperty(named="timebank.test.identity",matches="true")
class InboxLifecycleTest {
    private static final HttpClient HTTP=HttpClient.newHttpClient();
    private static final ObjectMapper JSON=new ObjectMapper();

    private static ServletWebServerApplicationContext start() {
        assertTrue(System.getenv("BUSINESS_DB_URL").startsWith("jdbc:postgresql://127.0.0.1:"));
        return (ServletWebServerApplicationContext)new SpringApplicationBuilder(TimeBankApplication.class)
                .run("--server.port=0","--logging.level.root=WARN","--spring.main.banner-mode=off");
    }
    private static String base(ServletWebServerApplicationContext app) {
        return "http://127.0.0.1:"+app.getWebServer().getPort()+"/api/v1/";
    }
    private static String post(String url,Map<String,String> body) throws Exception {
        var req=HttpRequest.newBuilder(URI.create(url)).header("Content-Type","application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))).build();
        return HTTP.send(req,HttpResponse.BodyHandlers.ofString()).body();
    }
    /** Đăng ký, đăng nhập, trả về JWT. */
    private static String token(String base) throws Exception {
        var body=Map.of("email","bug-"+UUID.randomUUID()+"@example.test","password","TimeBank123!");
        post(base+"auth/register",body);
        return JSON.readTree(post(base+"auth/login",body)).get("accessToken").asText();
    }
    private static HttpResponse<InputStream> open(String base,String jwt) throws Exception {
        var req=HttpRequest.newBuilder(URI.create(base+"me/notifications/events"))
                .header("Authorization","Bearer "+jwt).header("Accept","text/event-stream").build();
        return HTTP.send(req,HttpResponse.BodyHandlers.ofInputStream());
    }

    /** Quá số cửa sổ cho phép phải báo 429, không phải 500. */
    @Test void tooManyStreamsAnswer429() throws Exception {
        List<InputStream> streams=new ArrayList<>();
        try (var app=start()) {
            String base=base(app), jwt=token(base);
            for (int i=1;i<=12;i++) {
                var res=open(base,jwt);
                streams.add(res.body());
                assertEquals(200,res.statusCode(),"luồng "+i);
            }
            var res=open(base,jwt);
            streams.add(res.body());
            assertEquals(429,res.statusCode(),"luồng 13");
            assertTrue(new String(res.body().readAllBytes(),StandardCharsets.UTF_8).contains("INBOX_STREAMS"));
        } finally { for (var s:streams) s.close(); }
    }

    /** Còn người mở hộp thư thì máy chủ vẫn phải tắt nhanh. */
    @Test void openStreamDoesNotDelayShutdown() throws Exception {
        var app=start();
        String base=base(app);
        try (var stream=open(base,token(base)).body()) {
            assertTrue(stream.read()>=0);
            long from=System.nanoTime();
            app.close();
            long seconds=(System.nanoTime()-from)/1_000_000_000;
            assertTrue(seconds<10,"tắt máy chủ mất "+seconds+" giây");
        } finally { app.close(); }
    }
}
