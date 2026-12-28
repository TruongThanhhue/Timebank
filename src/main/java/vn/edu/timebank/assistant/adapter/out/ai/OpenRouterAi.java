package vn.edu.timebank.assistant.adapter.out.ai;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.edu.timebank.assistant.application.port.out.AiPort;
import vn.edu.timebank.assistant.domain.Tool;

/** Gọi API Chat Completions của OpenRouter. Với openrouter/free, mỗi lần gọi OpenRouter bốc ngẫu nhiên một mô hình miễn phí biết gọi công cụ. */
@Component
public class OpenRouterAi implements AiPort {
    private static final Logger LOG = LoggerFactory.getLogger(OpenRouterAi.class);
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final List<Map<String, Object>> TOOLS = Stream.of(Tool.HELP, Tool.JOBS, Tool.NONE).map(t -> Map.of("type", "function", "function",
            Map.of("name", t.name().toLowerCase(Locale.ROOT), "description", t.description, "parameters", read(t.schema)))).toList();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final String url, key;
    private final String[] models;                              // thử lần lượt: mô hình đầu bận thì OpenRouter tự chuyển sang mô hình sau
    private final Duration patience;

    public OpenRouterAi(@Value("${timebank.ai.url}") String url, @Value("${timebank.ai.key}") String key,
                        @Value("${timebank.ai.model}") String model, @Value("${timebank.ai.seconds}") int seconds) {
        this.url = url + "/chat/completions";
        boolean foreign = url.contains("openrouter.ai") && !key.isBlank() && !key.strip().startsWith("sk-or-");
        this.key = foreign ? "" : key.strip();                  // không gửi khóa của hãng khác cho OpenRouter
        this.models = model.strip().split("\\s*,\\s*");
        this.patience = Duration.ofSeconds(seconds);
        if (foreign) LOG.warn("TIMEBANK_AI_KEY không phải khóa OpenRouter (sk-or-...), trợ lý chạy không có AI");
        else LOG.info(this.key.isEmpty() ? "Trợ lý chạy không có AI vì chưa đặt TIMEBANK_AI_KEY" : "Trợ lý dùng AI " + model);
    }

    @Override public Optional<Call> choose(String rules, String question) {
        if (key.isBlank()) throw new Down("Chưa đặt TIMEBANK_AI_KEY");
        var messages = List.of(Map.of("role", "system", "content", rules), Map.of("role", "user", "content", question));
        return post(messages, System.nanoTime() + patience.toNanos(), true);
    }

    /** again: được gọi lại một lần, vì mô hình vừa bốc có thể đang bận hoặc trả lời hỏng. Thời gian chờ tính chung cho cả hai lần. */
    private Optional<Call> post(List<?> messages, long end, boolean again) {
        String why;
        try {
            var body = Map.of("models", models, "messages", messages, "tools", TOOLS, "tool_choice", "required",
                    "temperature", 0, "max_tokens", 2000, "reasoning", Map.of("effort", "none"));     // chọn một số thứ tự thì không cần nghĩ: 1 giây thay vì 10 tới 30 giây
            var request = HttpRequest.newBuilder(URI.create(url)).header("authorization", "Bearer " + key)
                    .header("content-type", "application/json").POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))).build();
            // OpenRouter gửi header trước rồi mới nghĩ, mà timeout của HttpRequest chỉ tính tới lúc có header. get() tính cả nội dung.
            var response = http.sendAsync(request, HttpResponse.BodyHandlers.ofString()).get(end - System.nanoTime(), TimeUnit.NANOSECONDS);
            var reply = JSON.readTree(response.body());
            var choice = reply.path("choices").path(0);         // lỗi có khi vẫn là HTTP 200 mà không có choices
            var calls = choice.at("/message/tool_calls");
            boolean text = calls.isEmpty() && choice.path("finish_reason").asText().equals("stop") && !choice.at("/message/content").asText("").isBlank();
            if (response.statusCode() == 200 && (calls.size() == 1 || text)) {
                LOG.info("AI {} -> {}", reply.path("model").asText(), text ? "text" : calls.at("/0/function/name").asText());      // không ghi câu hỏi hay diễn giải của nó
                return text ? Optional.empty() : Optional.of(new Call(calls.at("/0/function/name").asText(), args(calls.at("/0/function/arguments").asText())));
            }
            why = "HTTP " + response.statusCode() + " " + choice.path("finish_reason").asText() + " " + reply.at("/error/message").asText()
                    + " " + reply.at("/error/metadata/provider_name").asText();
            // sai khóa, hết tiền, bị cấm, hoặc tài khoản hết lượt (OpenRouter gửi kèm X-RateLimit-Limit): gọi lại cũng vô ích
            again &= !List.of(401, 402, 403).contains(response.statusCode()) && response.headers().firstValue("x-ratelimit-limit").isEmpty();
        } catch (Exception e) {                                 // mất mạng, hết giờ, trả về không phải JSON
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            why = e.toString();
        }
        why = why.replace(key, "***");                          // không để lộ khóa trong nhật ký
        LOG.warn("AI error: {}", why);
        if (again) return post(messages, end, false);
        throw new Down(why);
    }

    /** Tham số là chuỗi JSON do mô hình tự viết. Viết hỏng thì coi như không có. */
    private static Map<String, Object> args(String json) {
        try { return Objects.requireNonNull(JSON.readValue(json, new TypeReference<Map<String, Object>>() {})); } catch (Exception e) { return Map.of(); }
    }
    private static Object read(String json) {
        try { return JSON.readTree(json); } catch (Exception e) { throw new IllegalStateException(e); }
    }
}
