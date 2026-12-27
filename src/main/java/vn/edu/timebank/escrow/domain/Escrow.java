package vn.edu.timebank.escrow.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import static vn.edu.timebank.shared.domain.DomainException.*;

/** Khoản ký quỹ của một đơn ứng tuyển đã được chọn. chargedPenalty là mức phạt đã ghi khi hủy, paidPenalty là phần đã thu.
 *  startsAt, endsAt là khung giờ đã giữ, null khi chưa ký quỹ hoặc hợp đồng cũ. now là giờ của PostgreSQL lúc đọc.
 *  terms là điều khoản dạng JSON, termsHash là mã băm của nó, dùng làm số phiên bản. */
public record Escrow(UUID submissionId, UUID contractId, UUID jobId, String jobTitle, int requiredLevel,
                     UUID employerId, String employerName, UUID workerId, String workerName,
                     long amount, EscrowState state, Instant submittedAt, long chargedPenalty,
                     long paidPenalty, boolean offline, CancellationPolicy policy, String terms, String termsHash, Instant startsAt,
                     Instant endsAt, Instant now) {
    public static final Duration AUTO_RELEASE = Duration.ofHours(48);

    public boolean isEmployer(UUID actor) { return actor.equals(employerId); }

    public void requireEmployer(UUID actor) {
        if (!isEmployer(actor)) throw forbidden("EMPLOYER_ONLY", "Chỉ người thuê được thực hiện.");
    }
    public void requireParty(UUID actor) {
        if (!isEmployer(actor) && !actor.equals(workerId))
            throw forbidden("NOT_ESCROW_PARTY", "Bạn không thuộc hợp đồng này.");
    }

    /** Việc mỗi bên được làm ngay lúc này. START, OTP, SUBMIT, FILE, DISPUTE do F14 xử lý. */
    public List<String> actions(UUID actor) {
        boolean employer = isEmployer(actor);
        return switch (state) {
            case READY -> employer ? List.of("HOLD") : List.of();
            case HELD -> {
                boolean early = startsAt != null && now.isBefore(startsAt);
                boolean open = !early && (endsAt == null || now.isBefore(endsAt)); // đang trong khung giờ
                if (employer) yield offline && open ? List.of("CHECK_IN_CODE", "CANCEL") : List.of("CANCEL");
                if (!offline || early) yield open ? List.of("START", "REFUND") : List.of("REFUND");
                // Việc tại chỗ cần mã của người thuê mới bắt đầu được. Tới giờ mà không được đưa mã thì người làm mở tranh chấp.
                yield open ? List.of("CHECK_IN", "REFUND", "DISPUTE") : List.of("REFUND", "DISPUTE");
            }
            case STARTED -> employer
                    ? (offline ? List.of("OTP", "DISPUTE") : List.of("DISPUTE")) // đã bắt đầu: người thuê không tự hủy
                    : List.of("SUBMIT", "CANCEL", "DISPUTE");
            case SUBMITTED -> employer
                    ? (offline ? List.of("RELEASE", "DISPUTE") : List.of("RELEASE", "FILE", "DISPUTE"))
                    : List.of("CANCEL");
            default -> List.of();
        };
    }

    /** Mức phạt nếu hủy ngay bây giờ, hoặc mức đã ghi nếu đã hủy. */
    public long penalty() { return state == EscrowState.CANCELLED ? chargedPenalty : policy.penalty(state, amount); }

    public Instant autoReleaseAt() {
        return state == EscrowState.SUBMITTED && submittedAt != null ? submittedAt.plus(AUTO_RELEASE) : null;
    }
}
