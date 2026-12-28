package vn.edu.timebank.verification.application.port.in;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ReviewUseCase {
    record Box(int x, int y, int right, int bottom) {}
    record Hints(boolean ocrAvailable, List<Box> boxes) {}
    record Draft(int revision, List<List<Box>> pages) {}
    record Confirm(int revision, boolean allPagesChecked) {}
    /** level: cấp công nhận 1 đến 3, bắt buộc khi duyệt. */
    record Decision(int revision, boolean evidenceOk, boolean imageOk, Integer level, String issuer, LocalDate validUntil,
                    String feedback) {}
    record Status(int revision, String state, boolean owner, boolean canReview, Decision decision) {}

    Status status(UUID actor, UUID id);
    Hints suggest(UUID actor, UUID id, int page);
    Status prepare(UUID actor, UUID id, Draft draft);
    byte[] page(UUID actor, UUID id, int revision, int page, boolean original);
    Status submit(UUID actor, UUID id, Confirm confirm);
    Status decide(UUID actor, UUID id, Decision decision);
}
