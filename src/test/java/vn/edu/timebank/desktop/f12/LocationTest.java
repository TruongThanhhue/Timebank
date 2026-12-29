package vn.edu.timebank.desktop.f12;

import java.net.http.*;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LocationTest {
    @Test void validatesCoordinatesAndRoundsOnlyPublicPositions() {
        var p=LocationPoint.parse(" 21.028539, 105.83421 ");
        assertEquals(21.028539,p.lat());
        assertEquals("21.029, 105.834",p.published());
        assertEquals("-0.001, 180.000",LocationPoint.parse("-0.0005,180").published());
        for(String input:new String[]{"","1,","a,1","123,0","0,181","1.2.3,2","1,2,3","NaN,3","-92,0"})
            assertThrows(IllegalArgumentException.class,()->LocationPoint.parse(input));
        assertThrows(IllegalArgumentException.class,()->new LocationPoint(Double.NaN,0));
    }
    @Test void mapWrapsAtDateLine() {
        assertEquals(new LocationPoint(0,0),PlaceMap.unproject(256,256,1));
        assertEquals(new LocationPoint(0,-180),PlaceMap.unproject(512,256,1));
    }
    @Test void receivesOneLocalFixAndRejectsOtherOrigins() throws Exception {
        try(var channel=new BrowserLocation();var client=HttpClient.newHttpClient()){
            var base=channel.uri();
            for(String file:new String[]{"","gps.js","place.js"}) {
                var reply=client.send(HttpRequest.newBuilder(base.resolve(file)).GET().build(),HttpResponse.BodyHandlers.ofString());
                assertEquals(200,reply.statusCode());assertFalse(reply.body().isBlank());
                assertEquals("no-store",reply.headers().firstValue("Cache-Control").orElseThrow());
            }
            var origin="http://"+base.getAuthority();
            var post=HttpRequest.newBuilder(base.resolve("fix")).header("X-TimeBank-Fix","1")
                    .header("Origin","https://example.invalid").POST(HttpRequest.BodyPublishers.ofString("21,105,10"));
            assertEquals(403,client.send(post.build(),HttpResponse.BodyHandlers.discarding()).statusCode());
            post.setHeader("Origin",origin).POST(HttpRequest.BodyPublishers.ofString("91,300,5"));
            assertEquals(400,client.send(post.build(),HttpResponse.BodyHandlers.discarding()).statusCode());
            assertFalse(channel.result().isDone());
            post.POST(HttpRequest.BodyPublishers.ofString("21.0285,105.8342,14"));
            assertEquals(204,client.send(post.build(),HttpResponse.BodyHandlers.discarding()).statusCode());
            var fix=channel.result().get(3,TimeUnit.SECONDS);
            assertEquals(14,fix.accuracy());
            assertEquals(new LocationPoint(21.0285,105.8342),fix.point());
        }
    }
}
