package vn.edu.timebank.assistant;

import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import vn.edu.timebank.assistant.adapter.out.jdbc.JdbcData;
import vn.edu.timebank.assistant.application.port.in.AssistantUseCase.*;
import vn.edu.timebank.assistant.application.port.out.*;
import vn.edu.timebank.assistant.application.service.AssistantService;
import vn.edu.timebank.community.application.port.in.RulingUseCase;
import vn.edu.timebank.job.application.port.in.JobUseCase;
import vn.edu.timebank.ledger.application.port.in.StatementUseCase;
import vn.edu.timebank.reward.application.port.in.RewardUseCase;
import vn.edu.timebank.support.MutableClock;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Đo bài toán 2 và 3 trên PostgreSQL thật, không có AI thật và không có vector.
 * Sửa từ điển, hướng dẫn hay công thức xếp hạng mà làm trợ lý kém đi thì bài này đỏ.
 */
@EnabledIfSystemProperty(named = "timebank.test.identity", matches = "true")
class AssistantQualityTest {
    private static final UUID ME = UUID.fromString("eeeeeeee-0000-4000-8000-000000000002");

    /** Module khác không thuộc phần đo này nên trả dữ liệu rỗng. */
    @SuppressWarnings("unchecked") private static <T> T stub(Class<T> type) {
        return (T) java.lang.reflect.Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (p, method, args) ->
                method.getName().equals("quota") ? new JobUseCase.Quota(0,5,java.time.Instant.EPOCH) :
                method.getName().equals("listAvailable") ? Map.of("coins",0,"items",List.of()) :
                method.getName().equals("save") ? ME : method.getName().equals("wallet") ? new StatementUseCase.Wallet(50, 0) : method.getReturnType() == Map.class ? Map.of("held", 0, "earned", 0) : List.of());
    }

    private static String tool(Reply r) {
        if (r.answer().contains("hợp đồng nào đang mở")) return "CONTRACTS";
        if (!r.cards().isEmpty()) return r.cards().get(0).kind();
        return r.answer().startsWith("Mình chưa có dữ liệu") || r.answer().startsWith("Chào bạn") ? "NONE" : r.answer().startsWith("Chưa có việc") ? "NOJOB"
                : "?";
    }
    private static boolean right(String tool, String goal, Reply r) {
        if (!List.of(tool.split("/")).contains(tool(r))) return false;
        tool = tool(r);
        if (tool.equals("HELP")) return Stream.of(goal.split("/")).anyMatch(g -> has(r.cards().get(0), g));
        if (!tool.equals("JOBS")) return true;
        if (!goal.startsWith("=")) return Stream.of(goal.split("/")).anyMatch(g -> r.cards().stream().limit(3).anyMatch(c -> has(c, g)));
        return Stream.of(goal.split(" ")).allMatch(g -> r.cards().stream().allMatch(c -> {
            int price = Integer.parseInt(c.note().replaceAll(".* (\\d+) coin.*", "$1"));
            return switch (g) {
                case "=ONLINE" -> c.note().contains("Trực tuyến");
                case "=OFFLINE" -> c.note().contains("Gặp trực tiếp");
                default -> g.startsWith("=<=") ? price <= Integer.parseInt(g.substring(3)) : price >= Integer.parseInt(g.substring(3));
            };
        }));
    }
    private static boolean has(Card card, String goal) { return card.title().toLowerCase().contains(goal.toLowerCase()); }

    /** Câu ngắn, mỗi nhóm một kiểu gõ: thiếu dấu, dính chữ, teencode, Telex, viết tắt, tìm theo giá... */
    @Test void readsEveryTypingStyle() throws Exception { measure("questions.csv", 120, 95, OFF); }

    /** Câu do hai mô hình AI đóng vai sinh viên viết: dài, kể lể, lẫn tiếng Anh, có cả câu ngoài phạm vi. */
    @Test void answersNaturalQuestions() throws Exception { measure("natural.csv", 330, 83, OFF); }

    /** Bốc trúng mô hình yếu, chỉ nói chữ mà không gọi công cụ nào: kết quả phải như khi không có AI. */
    @Test void survivesAModelThatNeverUsesTools() throws Exception {
        AiPort talker = (rules, question) -> Optional.empty();
        measure("questions.csv", 120, 95, talker);
        measure("natural.csv", 330, 83, talker);
    }
    private static final AiPort OFF = (rules, question) -> { throw new AiPort.Down("tắt"); };

    private static void measure(String file, int atLeast, int percent, AiPort ai) throws Exception {
        assertTrue(System.getenv("TB_ASSISTANT_URL").startsWith("jdbc:postgresql://127.0.0.1:"));
        var source = new SingleConnectionDataSource(System.getenv("TB_ASSISTANT_URL"), System.getenv("BUSINESS_DB_USER"), System.getenv("BUSINESS_DB_PASSWORD"), true);
        try {
            var clock = new MutableClock(java.time.Instant.EPOCH);
            var bot = new AssistantService(ai,
                    new JdbcData(new JdbcTemplate(source), stub(StatementUseCase.class), stub(RulingUseCase.class), stub(JobUseCase.class), stub(RewardUseCase.class)),
                    new MeaningPort() { public float[] vector(String text) { return null; } public String model() { return null; } }, clock, true, stub(ConversationPort.class));
            var wrong = new ArrayList<String>();
            int all = 0;
            for (String line : Files.readAllLines(Path.of("src/test/resources/assistant", file))) {
                if (line.startsWith("#") || line.isBlank()) continue;
                var part = line.split("\\|", -1);                               // nhóm|câu hỏi|công cụ|đích
                clock.advance(java.time.Duration.ofHours(1));                 // mỗi câu một giờ, để không chạm hạn mức
                var reply = bot.ask(ME, part[1], null, 0);
                all++;
                if (!right(part[2], part[3], reply)) wrong.add(line + " → " + tool(reply) + " " + reply.cards().stream().map(Card::title).toList());
            }
            System.out.printf("F10 %s, %s: đúng %d/%d câu%n", ai == OFF ? "không AI" : "AI không dùng công cụ", file, all - wrong.size(), all);
            assertTrue(all >= atLeast && (all - wrong.size()) * 100 >= all * percent, "phải đúng từ " + percent + "%. Các câu sai:\n" + String.join("\n", wrong));
        } finally {
            source.destroy();
        }
    }
}
