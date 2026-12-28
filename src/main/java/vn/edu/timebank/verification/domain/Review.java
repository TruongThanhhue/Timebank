package vn.edu.timebank.verification.domain;

import java.time.LocalDate;
import java.util.UUID;
import vn.edu.timebank.shared.domain.DomainException;

public record Review(UUID version, int revision, State state, Decision decision) {
    public enum State { NEW, DRAFT, PENDING, RETURNED, APPROVED }

    public static Review empty() { return new Review(null, 0, State.NEW, null); }

    public void expect(int number, State... allowed) {
        if (number == revision) {
            for (var candidate : allowed) if (candidate == state) return;
        }
        throw DomainException.conflict("STALE_REVIEW", "Phiên bản hoặc trạng thái đã đổi. Hãy mở lại hồ sơ.");
    }

    public record Decision(boolean evidenceOk, boolean imageOk, Integer level, String issuer, LocalDate validUntil, String feedback) {
        public Decision {
            issuer = clean(issuer, 120);
            feedback = clean(feedback, 500);
        }
        private static String clean(String value, int limit) {
            String text = value == null ? "" : value.strip();
            if (text.length() > limit || text.indexOf(0) >= 0)
                throw DomainException.invalid("REVIEW_TEXT", "Nội dung quá dài hoặc không hợp lệ.");
            return text;
        }
        public void validate(LocalDate today) {
            if (evidenceOk && (issuer.isEmpty() || validUntil == null || !validUntil.isAfter(today)))
                throw DomainException.invalid("ISSUER_REQUIRED", "Nhập đơn vị cấp và ngày hết hạn sau hôm nay.");
            if (validUntil != null && validUntil.isAfter(today.plusYears(100)))
                throw DomainException.invalid("EXPIRY_TOO_FAR", "Ngày hết hạn không được quá 100 năm kể từ hôm nay.");
            if (level == null ? evidenceOk && imageOk : level < 1 || level > 3)
                throw DomainException.invalid("LEVEL_REQUIRED", "Chọn cấp công nhận từ 1 đến 3.");
            if ((!evidenceOk || !imageOk) && feedback.isEmpty())
                throw DomainException.invalid("FEEDBACK_REQUIRED", "Ghi rõ lý do để chủ tài liệu điều chỉnh.");
        }
    }

    /** Pixel coordinates on the server-rendered preview, right and bottom excluded. */
    public record Box(int x, int y, int right, int bottom) {
        public void check(int width, int height) {
            if (x < 0 || y < 0 || right <= x || bottom <= y || right > width || bottom > height)
                throw DomainException.invalid("INVALID_BOX", "Vùng che nằm ngoài ảnh hoặc quá nhỏ.");
        }
    }
}
