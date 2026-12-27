package vn.edu.timebank.shared.domain;

import java.util.regex.Pattern;

/** Tên và tiêu đề hiện cho người khác xem: phải có chữ nhìn thấy được và không đảo chiều chữ để giả tên. */
public final class VisibleText {
    // Bốn ký tự bị trừ ra là "chữ trống" của tiếng Hàn và chữ nổi: được tính là chữ nhưng màn hình không vẽ gì.
    private static final Pattern VISIBLE = Pattern.compile("[\\p{L}\\p{N}\\p{P}\\p{S}&&[^\\u115F\\u1160\\u3164\\uFFA0\\u2800]]");
    private static final Pattern REVERSED = Pattern.compile("[\\u202A-\\u202E\\u2066-\\u2069]");

    private VisibleText() {}

    public static boolean ok(String text) {
        return VISIBLE.matcher(text).find() && !REVERSED.matcher(text).find();
    }
}
