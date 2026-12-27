package vn.edu.timebank.escrow.application.port.in;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** key là Idempotency-Key: gửi lại cùng key thì tiền chỉ chuyển một lần. */
public interface EscrowUseCase {
    /** now là giờ máy chủ, để giao diện tính còn bao lâu tới startsAt hoặc endsAt mà không cần đồng hồ của máy người dùng. */
    record EscrowView(UUID submissionId, UUID contractId, String jobTitle, String partnerName, boolean employer,
                      long amount, String state, long penalty, long paidPenalty, boolean offline, Instant autoReleaseAt, List<String> actions,
                      String terms, String termsHash, Instant startsAt, Instant endsAt, Instant now) {}

    /** Tối đa 100 khoản, mới trước. before là submissionId cuối của trang trước, state để lọc, cả hai có thể null. */
    List<EscrowView> list(UUID actor, UUID before, String state);
    /** seenTerms là mã băm điều khoản người thuê đã thấy khi bấm xác nhận. */
    UUID hold(UUID key, UUID actor, UUID submissionId, String seenTerms);
    void release(UUID key, UUID actor, UUID contractId);
    void refund(UUID key, UUID actor, UUID contractId);
    void cancel(UUID key, UUID actor, UUID contractId, long seenPenalty);
}
