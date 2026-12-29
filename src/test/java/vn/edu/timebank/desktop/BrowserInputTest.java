package vn.edu.timebank.desktop;

import java.net.http.*;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BrowserInputTest {
    @Test void qrMustBelongToActiveContractAndPhase() throws Exception {
        try(var bridge=BrowserInput.qr("TB1|example|check-in|");var client=HttpClient.newHttpClient()) {
            var uri=bridge.uri();
            for(var name:new String[]{"","scan.js","jsQR.js"}){
                var resp=client.send(HttpRequest.newBuilder(uri.resolve(name)).GET().build(),HttpResponse.BodyHandlers.ofString());
                assertEquals(200,resp.statusCode());
                assertFalse(resp.body().isBlank());
            }
            var req=HttpRequest.newBuilder(uri.resolve("fix")).header("Origin","http://"+uri.getAuthority()).header("X-TimeBank-Fix","1");
            for(var raw:new String[]{"TB1|other|check-in|123456","TB1|example|check-out|123456","123456","TB1|example|check-in|12345"}) {
                req.POST(HttpRequest.BodyPublishers.ofString(raw));
                assertEquals(400,client.send(req.build(),HttpResponse.BodyHandlers.discarding()).statusCode());
            }
            assertFalse(bridge.result().isDone());
            req.POST(HttpRequest.BodyPublishers.ofString("TB1|example|check-in|012345"));
            assertEquals(204,client.send(req.build(),HttpResponse.BodyHandlers.discarding()).statusCode());
            assertEquals("012345",bridge.result().get(3,TimeUnit.SECONDS));
        }
    }
}
