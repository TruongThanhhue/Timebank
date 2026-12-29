package vn.edu.timebank.desktop;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Gọi REST API của TimeBank. Mỗi cửa sổ giữ một Api riêng nên mở được hai tài khoản cùng lúc. */
public final class Api {
    /** Lỗi máy chủ trả về, message là câu tiếng Việt hiện thẳng cho người dùng. */
    public static final class ApiException extends IOException {
        public final int status;
        ApiException(int status, String message) { super(message); this.status = status; }
    }

    private static final ObjectMapper JSON = new ObjectMapper();
    public static String server = "http://127.0.0.1:8080"; // DesktopApp đặt lại sau khi máy chủ chạy

    private final HttpClient http = HttpClient.newHttpClient();
    private final Map<String, String> keys = new ConcurrentHashMap<>();
    private String token, memberId, name;
    private boolean admin;

    public void login(String email, String password) throws Exception {
        JsonNode session = post("/auth/login", body("email", email, "password", password));
        token = session.get("accessToken").asText();
        JsonNode me = get("/profile/me");
        memberId = me.get("memberId").asText();
        name = me.get("displayName").asText();
        admin = me.get("role").asText().equals("ADMIN");
    }
    public String memberId() { return memberId; }
    public String name() { return name; }
    public boolean isAdmin() { return admin; }
    public boolean isMe(JsonNode id) { return memberId.equals(id.asText()); }

    public JsonNode get(String path) throws Exception { return json(bytes(path)); }
    public JsonNode post(String path, Map<String, ?> body) throws Exception { return write("POST", path, body); }
    public JsonNode put(String path, Map<String, ?> body) throws Exception { return write("PUT", path, body); }
    public JsonNode patch(String path, Map<String, ?> body) throws Exception { return write("PATCH", path, body); }
    public void delete(String path) throws Exception { send("DELETE", path, null, BodyPublishers.noBody(), ""); }
    /** Tải ảnh hoặc tệp. Chưa có tệp thì trả mảng rỗng. */
    public byte[] bytes(String path) throws Exception { return send("GET", path, null, BodyPublishers.noBody(), ""); }

    private JsonNode write(String method, String path, Map<String, ?> body) throws Exception {
        String text = body == null ? "" : JSON.writeValueAsString(body);
        return json(send(method, path, "application/json", BodyPublishers.ofString(text), text));
    }
    /** Thân request là chính tệp đó: ảnh đại diện, CV, kết quả công việc. */
    public void sendFile(String method, String path, File file) throws Exception {
        send(method, path, "application/octet-stream", BodyPublishers.ofByteArray(Files.readAllBytes(file.toPath())), file.getPath());
    }
    /** Gửi biểu mẫu kèm tệp (multipart). Trường có giá trị là Map được gửi dưới dạng JSON. */
    public JsonNode upload(String path, Map<String, ?> fields, String fileField, File file) throws Exception { return json(multipart(path, fields, fileField, file)); }
    /** Gửi tệp và nhận lại một ảnh, dùng để xem trước chứng chỉ. */
    public byte[] uploadForImage(String path, String fileField, File file) throws Exception { return multipart(path, Map.of(), fileField, file); }
    private byte[] multipart(String path, Map<String, ?> fields, String fileField, File file) throws Exception {
        String line = "TimeBank" + UUID.randomUUID(), type = Files.probeContentType(file.toPath());
        var out = new ByteArrayOutputStream();
        for (var f : fields.entrySet()) {
            boolean isJson = f.getValue() instanceof Map;
            String value = isJson ? JSON.writeValueAsString(f.getValue()) : f.getValue().toString();
            part(out, line, f.getKey(), null, isJson ? "application/json" : "text/plain; charset=UTF-8", value.getBytes(StandardCharsets.UTF_8));
        }
        String ending = file.getName().substring(file.getName().lastIndexOf('.') + 1);
        part(out, line, fileField, "tep." + ending, type == null ? "application/octet-stream" : type, Files.readAllBytes(file.toPath()));
        out.writeBytes(("--" + line + "--\r\n").getBytes());
        return send("POST", path, "multipart/form-data; boundary=" + line, BodyPublishers.ofByteArray(out.toByteArray()), fields + file.getPath());
    }
    private static void part(ByteArrayOutputStream out, String line, String field, String file, String type, byte[] data) {
        out.writeBytes(("--" + line + "\r\nContent-Disposition: form-data; name=\"" + field + "\"" + (file == null ? "" : "; filename=\"" + file + "\"")
                + "\r\nContent-Type: " + type + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        out.writeBytes(data);
        out.writeBytes("\r\n".getBytes());
    }

    private byte[] send(String method, String path, String type, BodyPublisher body, String content) throws Exception {
        // Tệp PDF đầu tiên trên máy Windows có thể mất hơn 30 giây vì máy chủ phải dò phông chữ, nên chờ tới 4 phút
        var request = HttpRequest.newBuilder(URI.create(server + "/api/v1" + path)).timeout(Duration.ofMinutes(4)).method(method, body);
        if (type != null) request.header("Content-Type", type);
        if (token != null) request.header("Authorization", "Bearer " + token);
        // Lệnh có tiền cần Idempotency-Key. Mất mạng giữa chừng thì giữ khóa cũ, bấm lại không bị trừ tiền hai lần.
        String action = method + path + content;
        if (method.equals("POST")) request.header("Idempotency-Key", keys.computeIfAbsent(action, k -> UUID.randomUUID().toString()));
        try {
            var reply = http.send(request.build(), BodyHandlers.ofByteArray());
            if (reply.statusCode() < 500) keys.remove(action);
            if (reply.statusCode() < 400) return reply.body();
            JsonNode error = reply.body().length == 0 ? null : json(reply.body());
            String message = error != null && error.has("message") ? error.get("message").asText()
                    : reply.statusCode() == 401 ? "Phiên đăng nhập đã hết hạn." : "Máy chủ báo lỗi " + reply.statusCode() + ".";
            throw new ApiException(reply.statusCode(), message);
        } catch (ApiException e) {
            throw e;
        } catch (IOException e) {
            throw new IOException("Mất kết nối với máy chủ. Hãy bấm lại, bạn không bị tính hai lần.", e);
        }
    }
    private static JsonNode json(byte[] data) throws IOException { return data.length == 0 ? null : JSON.readTree(data); }
    public static JsonNode parse(String text) {
        try { return JSON.readTree(text); } catch (IOException e) { return JSON.createObjectNode(); }
    }

    /** body("price", 30, "title", "Ôn Java") tạo Map để gửi đi. Khác Map.of ở chỗ cho phép giá trị null. */
    public static Map<String, Object> body(Object... pairs) {
        var map = new LinkedHashMap<String, Object>();
        for (int i = 0; i < pairs.length; i += 2) map.put((String) pairs[i], pairs[i + 1]);
        return map;
    }
    /** query("page", 0, "keyword", "ôn java") thành ?page=0&keyword=%C3%B4n+java. Bỏ qua giá trị null. */
    public static String query(Object... pairs) {
        var text = new StringBuilder();
        for (int i = 0; i < pairs.length; i += 2)
            if (pairs[i + 1] != null)
                text.append(text.isEmpty() ? '?' : '&').append(pairs[i]).append('=').append(URLEncoder.encode(pairs[i + 1].toString(), StandardCharsets.UTF_8));
        return text.toString();
    }
}
