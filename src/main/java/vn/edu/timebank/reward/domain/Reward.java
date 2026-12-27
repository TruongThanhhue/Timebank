package vn.edu.timebank.reward.domain;

import java.time.Instant;
import vn.edu.timebank.shared.domain.VisibleText;
import static vn.edu.timebank.shared.domain.DomainException.invalid;

/** Món quà quản trị viên muốn thêm. Tạo được đối tượng này nghĩa là mọi trường đã hợp lệ. */
public record Reward(String name, String description, long cost, int stock, int perMember, Instant expiresAt) {
    public static final int MAX = 1_000_000;                    // trần của giá và của kho

    public Reward {
        name = name == null ? "" : name.strip();
        description = description == null ? "" : description.strip();
        if (length(name) > 120 || !VisibleText.ok(name))
            throw invalid("INVALID_NAME", "Tên quà cần từ 1 đến 120 ký tự và phải đọc được.");
        if (length(description) > 500) throw invalid("INVALID_DESCRIPTION", "Mô tả tối đa 500 ký tự.");
        if (cost < 1 || cost > MAX) throw invalid("INVALID_COST", "Giá phải từ 1 đến 1.000.000 TimeCoin.");
        if (stock < 1 || stock > MAX) throw invalid("INVALID_STOCK", "Số lượng phải từ 1 đến 1.000.000.");
        if (perMember < 1 || perMember > 100) throw invalid("INVALID_LIMIT", "Mỗi người được đổi từ 1 đến 100 lần.");
        if (expiresAt != null && expiresAt.isAfter(Instant.parse("2200-01-01T00:00:00Z")))
            throw invalid("INVALID_EXPIRY", "Hạn đổi quà quá xa.");
    }

    public void requireFuture(Instant now) {
        if (expiresAt != null && !expiresAt.isAfter(now)) throw invalid("INVALID_EXPIRY", "Hạn đổi quà phải ở tương lai.");
    }

    private static int length(String text) { return text.codePointCount(0, text.length()); }
}
