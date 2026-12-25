package vn.edu.timebank.ledger.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface LedgerPort {
    record WalletRow(long balance, int creditLimit) {}
    record EntryRow(long postingId, UUID transactionId, UUID contractId, String reason, long delta,
                    long balanceAfter, Instant postedAt) {}
    WalletRow wallet(UUID member);
    /** Toàn bộ sổ, cũ trước mới sau, đọc trong một lần để số liệu nhất quán. */
    List<EntryRow> entries(UUID member);
}
