package vn.edu.timebank.assistant;

import com.fasterxml.jackson.databind.*;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

/** Máy chủ AI giả trên máy này: trả lần lượt các câu đã dặn và giữ lại mọi yêu cầu để kiểm tra. */
final class FakeAiServer implements AutoCloseable {
    static final ObjectMapper JSON = new ObjectMapper();
    final List<JsonNode> requests = new CopyOnWriteArrayList<>();
    final Queue<Object[]> replies = new ConcurrentLinkedQueue<>();              // {mã HTTP, nội dung, số mili giây chờ}
    final List<String> keys = new CopyOnWriteArrayList<>();
    private final HttpServer server;

    FakeAiServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setExecutor(Executors.newCachedThreadPool(r -> { var t = new Thread(r); t.setDaemon(true); return t; }));
        server.createContext("/", exchange -> {
            var request = JSON.readTree(exchange.getRequestBody());
            requests.add(request);
            keys.add(exchange.getRequestURI() + " " + exchange.getRequestHeaders().getFirst("authorization"));
            var reply = !replies.isEmpty() ? replies.poll() : vectors ? new Object[]{200, embed(request.get("input")), 0} : new Object[]{500, "{}", 0};
            try { Thread.sleep((int) reply[2]); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            byte[] body = ((String) reply[1]).getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders((int) reply[0], body.length);
            try (var out = exchange.getResponseBody()) { out.write(body); }
        });
        server.start();
    }

    /** true: hết câu dặn sẵn thì trả vector giả [số chữ cái, 1] cho mỗi đoạn văn. */
    volatile boolean vectors;
    private static String embed(JsonNode texts) {
        var all = new ArrayList<String>();
        for (var text : texts) all.add("{\"embedding\":[" + text.asText().length() + ",1]}");
        return "{\"data\":" + all + "}";
    }

    String url() { return "http://127.0.0.1:" + server.getAddress().getPort(); }
    FakeAiServer reply(int status, String body, int wait) { replies.add(new Object[]{status, body, wait}); return this; }
    /** Một câu trả lời đúng mẫu ChatResult của OpenRouter. */
    static String chat(String finish, Object message) throws Exception {
        return JSON.writeValueAsString(Map.of("id", "gen-1", "object", "chat.completion", "created", 1, "model", "thu/mo-hinh:free",
                "choices", List.of(Map.of("index", 0, "finish_reason", finish, "message", message))));
    }
    FakeAiServer says(String text) throws Exception { return reply(200, chat("stop", Map.of("role", "assistant", "content", text)), 0); }
    FakeAiServer calls(String tool, Map<String, Object> args) throws Exception {
        return reply(200, chat("tool_calls", Map.of("role", "assistant", "content", "Để mình tra.", "tool_calls", List.of(call(tool, JSON.writeValueAsString(args))))), 0);
    }
    static Map<String, Object> call(String tool, String args) {
        return Map.of("id", "t1", "type", "function", "function", Map.of("name", tool, "arguments", args));
    }
    @Override public void close() { server.stop(0); }
}
