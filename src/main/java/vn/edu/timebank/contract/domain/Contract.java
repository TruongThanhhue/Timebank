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

    /**
     * Chưa bắt đầu thì người làm trả lại toàn bộ được mà không mất gì, nên chưa được đóng băng tiền của người thuê.
     * Ngoại lệ: việc tại chỗ đã tới giờ hẹn, khi đó người thuê có thể không chịu đưa mã Check-in.
     */
    public void requireDisputable(UUID memberId) {
        boolean mayLackCheckInCode = offline && !tooEarly;
        if ("HELD".equals(state) && isWorker(memberId) && !mayLackCheckInCode) {
            throw DomainException.conflict("TOO_EARLY",
                    "Việc chưa bắt đầu nên chưa mở tranh chấp được. Muốn thôi thì chọn Trả lại toàn bộ.");
        }
    }

    public Instant autoReleaseAt() {
        return "SUBMITTED".equals(state) && canAutoRelease && submittedAt != null
                ? submittedAt.plusSeconds(AUTO_RELEASE_SECONDS)
                : null;
    }
}
