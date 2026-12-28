package vn.edu.timebank.trust.domain;

import java.util.HashSet;
import java.util.List;
import vn.edu.timebank.shared.domain.VisibleText;
import static vn.edu.timebank.shared.domain.DomainException.invalid;

/** Đánh giá một người gửi cho đối tác. Tạo được đối tượng này nghĩa là mọi trường đã hợp lệ. */
public record Rating(int stars, List<String> tags, String comment) {
    public static final List<String> TAGS =
            List.of("Đúng giờ", "Chất lượng tốt", "Nhiệt tình", "Giao tiếp rõ ràng", "Đáng tin cậy");

    public Rating {
        if (stars < 1 || stars > 5) throw invalid("INVALID_STARS", "Chọn từ 1 đến 5 sao.");
        var chosen = tags == null ? List.<String>of() : tags;
        if (!new HashSet<>(TAGS).containsAll(chosen)) throw invalid("INVALID_TAG", "Điểm nổi bật không có trong danh sách.");
        tags = TAGS.stream().filter(chosen::contains).toList(); // bỏ mục trùng, theo đúng thứ tự danh sách
        // Nhiều dấu cách hay xuống dòng liền nhau chỉ tính là một, để không gửi được nhận xét gồm toàn chỗ trống.
        comment = comment == null ? "" : comment.replaceAll("[\\p{Z}\\s]+", " ").strip();
        int length = comment.codePointCount(0, comment.length());
        if (length < 10 || length > 500 || !VisibleText.ok(comment))
            throw invalid("INVALID_COMMENT", "Nhận xét cần từ 10 đến 500 ký tự và phải đọc được.");
    }
}
