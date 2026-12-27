package vn.edu.timebank.contract.domain;

import java.time.Instant;
import java.util.UUID;
import vn.edu.timebank.shared.domain.DomainException;

/** Thực thể hợp đồng và trạng thái nghiệm thu (F14). */
public record Contract(
        UUID id,
        UUID jobId,
        String jobTitle,
        String skillCode,
        int requiredLevel,
        UUID employerId,
        String employerName,
        UUID workerId,
        String workerName,
        long amount,
        String state,
        boolean offline,
        Instant signedAt,
        Instant startsAt,
        Instant endsAt,
        boolean tooEarly,
        Instant submittedAt,
        boolean hasEvidence,
        boolean canAutoRelease,
        long penaltyDue,
        long penaltyPaid,
        String terms,
        String termsHash
) {
    public static final long AUTO_RELEASE_SECONDS = 48L * 3600;

    public boolean isEmployer(UUID memberId) {
        return employerId.equals(memberId);
    }

    public boolean isWorker(UUID memberId) {
        return workerId.equals(memberId);
    }

    public void requireParty(UUID memberId) {
        if (!isEmployer(memberId) && !isWorker(memberId)) {
            throw DomainException.forbidden("CONTRACT_FORBIDDEN",
                    "Bạn không thuộc hợp đồng này.");
        }
    }

    /** Trước giờ hẹn thì chưa thể nói là không được đưa mã Check-in, và người làm vẫn trả lại toàn bộ được mà không mất gì. */
    public void requireDisputable(UUID memberId) {
        if (tooEarly && offline && "HELD".equals(state) && isWorker(memberId)) {
            throw DomainException.conflict("TOO_EARLY",
                    "Chưa tới giờ hẹn nên chưa mở tranh chấp được. Muốn thôi thì chọn Trả lại toàn bộ.");
        }
    }

    public Instant autoReleaseAt() {
        return "SUBMITTED".equals(state) && canAutoRelease && submittedAt != null
                ? submittedAt.plusSeconds(AUTO_RELEASE_SECONDS)
                : null;
    }
}
