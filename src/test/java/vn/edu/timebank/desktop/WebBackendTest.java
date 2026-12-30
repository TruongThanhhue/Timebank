package vn.edu.timebank.desktop;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WebBackendTest {
    private static final String SKILLS = "[{\"code\":\"java\",\"name\":\"Java\"}]";
    private HttpServer server;
    private int port;

    @AfterEach void stop() {
        if (server != null) server.stop(0);
    }

    private void listen(int requested, String json, int busyResponses) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", requested), 0);
        port = server.getAddress().getPort();
        var requests = new AtomicInteger();
        server.createContext("/api/v1/skills", exchange -> {
            try (exchange) {
                byte[] body = json.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(requests.incrementAndGet() <= busyResponses ? 503 : 200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
    }

    private static int unusedPort() throws IOException {
        try (var socket = new ServerSocket()) {
            socket.bind(new InetSocketAddress("127.0.0.1", 0));
            return socket.getLocalPort();
        }
    }

    private static WebBackend.Launch unexpected(int port) {
        throw new AssertionError("Must not start a second backend on " + port);
    }

    @Test void startsOnceWaitsForApiAndReusesItOnNextRun() throws Exception {
        int requested = unusedPort();
        var messages = new ArrayList<String>();
        var process = mock(Process.class);
        when(process.isAlive()).thenReturn(true);
        var url = WebBackend.connect(requested, Duration.ofSeconds(10), selected -> {
            assertEquals(requested, selected);
            listen(selected, SKILLS, 1);
            return new WebBackend.Launch(process, Path.of("test.log"));
        }, messages::add);
        assertEquals("http://127.0.0.1:" + requested, url);
        assertFalse(messages.isEmpty());
        assertEquals(url, WebBackend.connect(port, Duration.ofSeconds(5), WebBackendTest::unexpected, s -> {}));
        verify(process, never()).destroy();
    }

    @Test void waitsForStartingServerWithoutRelaunch() throws Exception {
        listen(0, SKILLS, 1);
        assertEquals("http://127.0.0.1:" + port,
                WebBackend.connect(port, Duration.ofSeconds(5), WebBackendTest::unexpected, s -> {}));
    }

    @Test void neverTakesOverAnOccupiedPort() throws Exception {
        listen(0, "[{\"other\":\"application\"}]", 0);
        var error = assertThrows(IOException.class,
                () -> WebBackend.connect(port, Duration.ofSeconds(2), WebBackendTest::unexpected, s -> {}));
        assertTrue(error.getMessage().contains(Integer.toString(port)));
    }

    @Test void startupFailureReportsTheLogInsteadOfTryingDemoData() throws Exception {
        var process = mock(Process.class);
        when(process.exitValue()).thenReturn(1);
        var error = assertThrows(IOException.class, () -> WebBackend.connect(unusedPort(), Duration.ofSeconds(5),
                p -> new WebBackend.Launch(process, Path.of("startup.log")), s -> {}));
        assertTrue(error.getMessage().contains("startup.log"));
    }

    @Test void invalidPortAndTimeoutAreBounded() throws Exception {
        assertThrows(IOException.class, () -> WebBackend.connect(65536, Duration.ofSeconds(1),
                WebBackendTest::unexpected, s -> {}));
        listen(0, SKILLS, Integer.MAX_VALUE);
        var error = assertThrows(IOException.class, () -> WebBackend.connect(port, Duration.ofMillis(100),
                WebBackendTest::unexpected, s -> {}));
        assertTrue(error.getMessage().contains("chưa sẵn sàng"));
    }
}
