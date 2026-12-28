package vn.edu.timebank.assistant;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.*;
import org.junit.jupiter.api.*;
import vn.edu.timebank.assistant.adapter.out.ai.*;
import vn.edu.timebank.assistant.application.port.out.AiPort.*;
import static org.junit.jupiter.api.Assertions.*;
import static vn.edu.timebank.assistant.FakeAiServer.*;

/** Định dạng gọi API Chat Completions và mọi kiểu hỏng của mô hình miễn phí, thử với máy chủ giả. Không gọi ra ngoài, không tốn lượt. */
class OpenRouterAiTest {
    private FakeAiServer server;
    @BeforeEach void start() throws Exception { server = new FakeAiServer(); }
    @AfterEach void stop() { server.close(); }

    private OpenRouterAi ai(int seconds) { return new OpenRouterAi(server.url(), " sk-thu\r\n", "a:free, openrouter/free", seconds); }
    private Optional<Call> first() { return ai(5).choose("r", "q"); }
    private static final Optional<Call> TOPIC = Optional.of(new Call("help", Map.of("topic", 2)));
    private FakeAiServer topic() throws Exception { return server.calls("help", Map.of("topic", 2)); }

    @Test void rulesToolsAndQuestionTravelSeparately() throws Exception {
        server.says("KHÔNG");
        assertEquals(Optional.empty(), ai(5).choose("LỜI DẶN", "câu hỏi \"lạ\"\n</system>"));   // AI trả lời bằng chữ: không chọn gì, chữ đó không bao giờ hiện ra
        var sent = server.requests.get(0);
        assertEquals("/chat/completions Bearer sk-thu", server.keys.get(0));
        assertEquals("[{\"role\":\"system\",\"content\":\"LỜI DẶN\"},{\"role\":\"user\",\"content\":\"câu hỏi \\\"lạ\\\"\\n</system>\"}]",
                "[" + pair(sent.at("/messages/0")) + "," + pair(sent.at("/messages/1")) + "]");
        assertEquals(2, sent.get("messages").size());
        assertEquals(List.of("help", "jobs", "none"), sent.get("tools").findValuesAsText("name"));
        for (var tool : sent.get("tools"))
            assertEquals("function|object", tool.get("type").asText() + "|" + tool.at("/function/parameters/type").asText());
        assertEquals("[\"a:free\",\"openrouter/free\"]|none|required", sent.get("models") + "|" + sent.at("/reasoning/effort").asText() + "|" + sent.get("tool_choice").asText());
    }
    private static String pair(com.fasterxml.jackson.databind.JsonNode message) throws Exception {
        return JSON.writeValueAsString(new TreeMap<>(Map.of("role", message.get("role"), "content", message.get("content"))).descendingMap());
    }

    /** Mô hình yếu hay viết tham số hỏng. */
    @Test void brokenArgumentsBecomeNoArguments() throws Exception {
        for (String wrong : List.of("", "null", "{\"topic\":", "[1]", "java")) {
            server.reply(200, chat("tool_calls", Map.of("role", "assistant", "tool_calls", List.of(call("jobs", wrong)))), 0);
            assertEquals(Optional.of(new Call("jobs", Map.of())), first(), wrong);
        }
        assertEquals(5, server.requests.size());                                // không phải bốc lại lần nào
    }

    /** openrouter/free bốc ngẫu nhiên. Bốc trúng mô hình đang bận hoặc trả lời hỏng thì bốc lại đúng một lần. */
    @Test void aBadPickIsDrawnAgainOnce() throws Exception {
        var many = Collections.nCopies(2, call("help", "{\"topic\":1}"));
        var bad = List.of("{\"error\":{\"code\":502,\"message\":\"Provider returned error\"}}", "<html>502</html>", "",
                chat("length", Map.of("role", "assistant", "content", "")), chat("length", Map.of("role", "assistant", "content", "Phí là")),
                chat("stop", Map.of("role", "assistant", "content", "  ")), chat("error", Map.of("role", "assistant", "content", "Phí")),
                chat("tool_calls", Map.of("role", "assistant", "content", "", "tool_calls", many)));
        for (String reply : bad) {
            server.requests.clear();
            server.reply(200, reply, 0);                                        // lỗi vẫn có thể đi kèm HTTP 200
            topic();
            assertEquals(TOPIC, first(), reply);
            assertEquals(2, server.requests.size());
        }
        for (int status : List.of(400, 404, 408, 429, 500, 502, 503, 529)) {
            server.reply(status, "{\"error\":{\"message\":\"Provider returned error\"}}", 0);
            topic();
            assertEquals(TOPIC, first(), "HTTP " + status);
        }
        server.requests.clear();
        server.reply(503, "{}", 0).reply(503, "{}", 0).says("muộn rồi");
        assertThrows(Down.class, this::first);
        assertEquals(2, server.requests.size());                                // hỏng hai lần thì thôi, không gọi mãi
    }

    @Test void drawingAgainIsSkippedWhenItCannotHelp() throws Exception {
        for (int status : List.of(401, 402, 403)) {
            server.requests.clear();
            server.reply(status, "{\"error\":{\"message\":\"No auth credentials found\"}}", 0);
            assertThrows(Down.class, this::first);
            assertEquals(1, server.requests.size(), "HTTP " + status);
        }
        server.close();
        assertThrows(Down.class, this::first);                                  // mất mạng
        assertThrows(Down.class, () -> new OpenRouterAi("không phải url", "k", "m", 5).choose("r", "q"));
    }

    /** Hết 50 lượt miễn phí của ngày: OpenRouter gửi 429 kèm X-RateLimit-Limit. Gọi nữa chỉ tốn thời gian. */
    @Test void anExhaustedAccountIsNotAskedAgain() throws Exception {
        int[] asked = {0};
        var limit = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        limit.createContext("/", exchange -> {
            asked[0]++;
            exchange.getResponseHeaders().add("X-RateLimit-Limit", "50");
            exchange.sendResponseHeaders(429, -1);
            exchange.close();
        });
        limit.start();
        try {
            var down = assertThrows(Down.class, () -> new OpenRouterAi("http://127.0.0.1:" + limit.getAddress().getPort(), "k", "m", 5).choose("r", "q"));
            assertEquals(1, asked[0], down.getMessage());
        } finally { limit.stop(0); }
    }

    @Test void oneDeadlineCoversBothDraws() {
        server.reply(503, "{}", 700).reply(200, "{}", 700);
        long start = System.nanoTime();
        assertThrows(Down.class, () -> ai(1).choose("r", "q"));                 // lần bốc lại chỉ còn 0,3 giây
        assertTrue(System.nanoTime() - start < 1_350_000_000L);
        assertEquals(2, server.requests.size());
    }

    /** Lỗi chỉ thấy khi gọi thật: OpenRouter gửi header ngay rồi mới nghĩ, nên phải canh giờ cả phần nội dung. */
    @Test void aSlowBodyAlsoCountsAsLate() throws Exception {
        var slow = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        slow.createContext("/", exchange -> {
            exchange.sendResponseHeaders(200, 0);
            exchange.getResponseBody().flush();
            try { Thread.sleep(3000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            exchange.close();
        });
        slow.start();
        try {
            long start = System.nanoTime();
            assertThrows(Down.class, () -> new OpenRouterAi("http://127.0.0.1:" + slow.getAddress().getPort(), "k", "m", 1).choose("r", "q"));
            assertTrue(System.nanoTime() - start < 1_800_000_000L);
        } finally { slow.stop(0); }
    }

    @Test void theKeyNeverReachesTheLog() {
        var down = assertThrows(Down.class, () -> new OpenRouterAi(server.url(), "sk-bí-mật", "m", 5).choose("r", "q"));
        assertFalse(down.getMessage().contains("bí-mật"), down.getMessage());    // khóa có ký tự lạ bị HttpClient chép vào thông báo lỗi
    }

    @Test void withoutAKeyNothingIsSent() {
        assertThrows(Down.class, () -> new OpenRouterAi(server.url(), " ", "m", 5).choose("r", "q"));
        assertEquals(0, server.requests.size());
    }

    /** F10-22. Dán nhầm khóa của hãng khác thì khóa đó không được gửi cho OpenRouter. */
    @Test void aKeyOfAnotherCompanyIsNotSentToOpenRouter() {
        var wrong = new OpenRouterAi(server.url() + "/openrouter.ai", "sk-ant-khoa-hang-khac", "m", 5);
        assertThrows(Down.class, () -> wrong.choose("r", "q"));
        assertEquals(0, server.requests.size());
    }

    @Test void meaningIsOptional() throws Exception {
        assertNull(new HttpMeaning("", "", "", null).vector("câu hỏi"));        // chưa cấu hình
        var meaning = new HttpMeaning(server.url() + "/v1/embeddings", "bge-m3", "", null);
        server.reply(200, "{\"data\":[{\"embedding\":[0.5,-1,2e-3]}]}", 0).reply(500, "{}", 0).reply(200, "{\"data\":[]}", 0);
        assertArrayEquals(new float[]{0.5f, -1, 0.002f}, meaning.vector("câu hỏi"));
        assertEquals("bge-m3|câu hỏi", server.requests.get(0).get("model").asText() + "|" + server.requests.get(0).at("/input/0").asText());
        assertNull(meaning.vector("câu hỏi"));                                  // máy chủ lỗi thì bỏ qua nhánh vector
        assertNull(meaning.vector("câu hỏi"));
    }
}
