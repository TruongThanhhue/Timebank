package vn.edu.timebank.contract.domain;

import java.util.regex.Pattern;
import vn.edu.timebank.shared.domain.DomainException;

/**
 * Lý do mở tranh chấp (F14).
 * Chuẩn hóa khoảng trắng (gồm U+0085, U+00A0, U+202F), loại ký tự điều khiển/ẩn/variation selector
 * (gồm U+FE0F), yêu cầu có ít nhất một chữ cái hoặc chữ số đọc được, và đếm độ dài theo điểm mã Unicode
 * (khớp length() của PostgreSQL).
 */
public record DisputeReason(String value) {
    public static final int MIN_LENGTH = 10;
    public static final int MAX_LENGTH = 1000;

    private static final Pattern WHITESPACE = Pattern.compile("[\\p{Z}\\u0009-\\u000D\\u0085]");
    private static final Pattern INVISIBLE = Pattern.compile(
            "[\\p{Cc}\\p{Cf}\\uFE00-\\uFE0F\\u180B-\\u180D\\u3164\\u115F\\u1160\\uFFA0\\u2800\\x{E0100}-\\x{E01EF}]+");
    private static final Pattern READABLE = Pattern.compile("[\\p{L}\\p{N}]");

    public DisputeReason {
        String normalized = value == null ? "" : WHITESPACE.matcher(value).replaceAll(" ");
        String cleaned = INVISIBLE.matcher(normalized).replaceAll("").strip();
        int codePoints = cleaned.codePointCount(0, cleaned.length());
        if (codePoints < MIN_LENGTH || codePoints > MAX_LENGTH || !READABLE.matcher(cleaned).find()) {
            throw DomainException.invalid("INVALID_REASON",
                    "Lý do cần có nội dung đọc được từ " + MIN_LENGTH + " đến " + MAX_LENGTH + " ký tự.");
        }
        value = cleaned;
    }

    public static DisputeReason of(String raw) {
        return new DisputeReason(raw);
    }
}
