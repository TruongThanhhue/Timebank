package vn.edu.timebank.architecture;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** ArchUnit không nhìn thấy SQL, nên test này đọc tên bảng và tên hàm "tb.xxx" trong mã nguồn Java. */
class SqlOwnershipTest {
    private static final Path ROOT = Path.of("src/main/java/vn/edu/timebank");
    /** Những bảng nhiều module cùng dùng. Muốn thêm dòng ở đây thì hãy thử gọi application.port.in của module kia trước. */
    private static final Map<String, Set<String>> SHARED = Map.ofEntries(
            Map.entry("account", Set.of("identity", "community", "dispute", "trust", "portfolio", "verification")), // tài khoản còn dùng không
            Map.entry("member_profile", Set.of("identity", "job", "matching", "negotiation", "reward", "verification", "dispute")), // tên hiển thị
            Map.entry("skill", Set.of("identity", "verification", "example", "assistant")),
            Map.entry("job", Set.of("job", "matching", "negotiation", "dispute")),
            Map.entry("job_submission", Set.of("job", "negotiation", "escrow", "dispute")),
            Map.entry("job_schedule", Set.of("escrow", "contract")),
            Map.entry("escrow_board", Set.of("escrow", "contract")),
            Map.entry("report", Set.of("community", "dispute")),
            Map.entry("ruling", Set.of("community", "dispute")),
            Map.entry("booking", Set.of("scheduling", "dispute")),
            Map.entry("contract", Set.of("contract", "dispute")),
            Map.entry("job_board", Set.of("job", "dispute")),
            Map.entry("job_search_key", Set.of("job", "dispute")),
            // Bằng chứng để phân xử, F08 chỉ đọc.
            Map.entry("negotiation_message", Set.of("negotiation", "dispute")),
            Map.entry("evidence_file", Set.of("contract", "dispute")),
            Map.entry("contract_submission_time", Set.of("contract", "dispute")));

    @Test
    void tablesUsedBySeveralModulesAreListedHere() throws IOException {
        var used = new TreeMap<String, Set<String>>();
        try (var files = Files.walk(ROOT)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String module = ROOT.relativize(file).getName(0).toString();
                String code = Files.readString(file).replaceAll("(?s)/\\*.*?\\*/|//[^\n]*", "");
                var names = Pattern.compile("\\btb\\.(\\w+)").matcher(code);
                while (names.find()) used.computeIfAbsent(names.group(1), t -> new TreeSet<>()).add(module);
            }
        }
        used.values().removeIf(modules -> modules.size() == 1);
        assertEquals(new TreeMap<>(SHARED), used);
    }
}
