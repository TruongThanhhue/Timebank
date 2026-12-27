package vn.edu.timebank.job.domain;

import java.time.Instant;
import java.util.UUID;
import static vn.edu.timebank.shared.domain.DomainException.*;

public record Submission(UUID id, UUID jobId, String jobTitle, UUID workerId, String workerName,
                         String message, Status status, Instant submittedAt, boolean jobOpen) {
    public enum Status { SUBMITTED, ACCEPTED, REJECTED, WITHDRAWN }

    /** Đã chọn người nhưng chưa ký quỹ nên hai bên còn đổi ý được. Ký quỹ rồi thì tb.hold đã đóng tin. */
    public boolean undoable() { return status == Status.ACCEPTED && jobOpen; }

    public void authorize(Job job, UUID actor, Status target) {
        if (!job.id().equals(jobId) || target == Status.SUBMITTED)
            throw invalid("INVALID_DECISION","Thao tác không hợp lệ.");
        if (target == Status.WITHDRAWN) {
            if (!workerId.equals(actor)) throw forbidden("NOT_APPLICANT","Bạn chỉ có thể rút đơn của mình.");
        } else {
            job.requireOwner(actor);
        }
        if (undoable() && target != Status.ACCEPTED) return;
        if (status != Status.SUBMITTED) throw conflict("ALREADY_DECIDED","Đơn không còn chờ xét.");
        job.requireReviewable();
    }
}
