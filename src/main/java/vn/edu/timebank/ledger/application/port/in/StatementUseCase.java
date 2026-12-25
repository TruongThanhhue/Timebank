package vn.edu.timebank.ledger.application.port.in;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface StatementUseCase {
    record Wallet(long balance, int creditLimit) {}
    record Entry(long postingId, UUID transactionId, UUID contractId, String reason, long delta,
                 long balanceAfter, Instant postedAt) {}
    /** Kỳ [from, to); null là không giới hạn. snapshotId: chỉ tính sổ tới dòng này, null là tới hiện tại. */
    record Query(Instant from, Instant to, String reason, Long beforeId, int limit, Long snapshotId) {}
    record Statement(long openingBalance, long closingBalance, Instant to, List<Entry> entries, Long nextBeforeId,
                     long snapshotId) {}
    // snapshotId của trang đầu gửi lại cho các trang sau và CSV, để cả ba cùng nói về một thời điểm.
    Wallet wallet(UUID member);
    Statement statement(UUID member, Query query);
    String csv(UUID member, Query query);
}
