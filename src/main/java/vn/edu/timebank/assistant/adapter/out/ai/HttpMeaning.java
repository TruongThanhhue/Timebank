package vn.edu.timebank.assistant.adapter.out.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.edu.timebank.assistant.application.port.out.MeaningPort;

/** Lấy vector từ máy chủ embedding theo chuẩn /v1/embeddings trên cùng máy. Bỏ trống địa chỉ là tắt. */
@Component
public class HttpMeaning implements MeaningPort {
    private static final ObjectMapper JSON = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private final String url, model, key;
    private final JdbcTemplate jdbc;

    public HttpMeaning(@Value("${timebank.meaning.url}") String url, @Value("${timebank.meaning.model}") String model,
                       @Value("${timebank.meaning.key}") String key, @Qualifier("businessJdbc") JdbcTemplate jdbc) {
        if (!url.isBlank()) {
            var endpoint=URI.create(url);
            if (!List.of("http","https").contains(endpoint.getScheme()) ||
                    !List.of("localhost","127.0.0.1","[::1]").contains(endpoint.getHost()) || endpoint.getUserInfo()!=null)
                throw new IllegalArgumentException("TIMEBANK_EMBED_URL phải trỏ tới máy cục bộ.");
        }
        this.url = url;
        this.model = model;
        this.key = key;
        this.jdbc = jdbc;
    }

    @Override public String model() { return model; }

    @Override public float[] vector(String text) {
        if (url.isBlank() || text.isBlank()) return null;
        var all = vectors(List.of(text), 5);
        return all.isEmpty() ? null : all.get(0);
    }

    /** Mỗi 30 giây đổi các tin và hướng dẫn mới thành vector. revision chặn việc ghi vector cũ đè lên nội dung vừa sửa. */
    @Scheduled(fixedDelay = 30_000)
    public void index() {
        if (url.isBlank()) return;
        while (true) {
            var docs = jdbc.queryForList("SELECT id, revision, title||'. '||body AS text FROM tb.embedding_queue WHERE model IS DISTINCT FROM ? LIMIT 16", model);
            var all = docs.isEmpty() ? List.<float[]>of() : vectors(docs.stream().map(d -> (String) d.get("text")).toList(), 60);
            for (int i = 0; i < all.size(); i++) {
                var v = Arrays.toString(all.get(i)).replace('[', '{').replace(']', '}');
                jdbc.queryForList("SELECT tb.save_embedding(?,?,?,?::real[])", docs.get(i).get("id"), docs.get(i).get("revision"), model, v);
            }
            if (all.isEmpty()) return;                          // hết việc, hoặc máy chủ embedding đang tắt
        }
    }

    private List<float[]> vectors(List<String> texts, int seconds) {
        try {
            var request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(seconds)).header("content-type", "application/json")
                    .header("authorization", "Bearer " + key)
                    .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(Map.of("model", model, "input", texts)))).build();
            var response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) throw new IllegalStateException("HTTP " + response.statusCode());
            var out = new ArrayList<float[]>();
            for (var item : JSON.readTree(response.body()).path("data")) out.add(JSON.convertValue(item.path("embedding"), float[].class));
            if (out.size() != texts.size()) throw new IllegalStateException("Thiếu vector");
            return out;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return List.of();
        } catch (Exception e) {
            LoggerFactory.getLogger(HttpMeaning.class).warn("Không lấy được vector: {}", e.toString());
            return List.of();
        }
    }
}
