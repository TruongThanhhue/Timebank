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
    private static final Map<String, Set<String>> SHARED = Map.of(
            "account", Set.of("identity", "community"),
            "member_profile", Set.of("identity", "job", "matching", "negotiation", "reward", "verification"), // tên hiển thị
            "skill", Set.of("identity", "verification", "example"),
            "job", Set.of("job", "matching", "negotiation"),
            "job_submission", Set.of("job", "negotiation", "escrow"),
            "job_schedule", Set.of("escrow", "contract"),
            "escrow_board", Set.of("escrow", "contract"));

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
