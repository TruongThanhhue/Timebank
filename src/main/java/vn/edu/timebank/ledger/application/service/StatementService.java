package vn.edu.timebank.ledger.application.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import vn.edu.timebank.ledger.application.port.in.StatementUseCase;
import vn.edu.timebank.ledger.application.port.out.LedgerPort;
import vn.edu.timebank.shared.domain.DomainException;

// Lọc trong bộ nhớ: đủ cho quy mô đồ án; chuyển xuống SQL khi một ví có hàng chục nghìn dòng.
public class StatementService implements StatementUseCase {
    /** Các lý do ghi sổ, khớp transfer_reason_check của tb.transfer. WELCOME có từ V30, FINE từ V49. Thêm lý do ở SQL thì thêm ở đây. */
    private static final Set<String> REASONS = Set.of("HOLD", "PAYOUT", "FEE", "REFUND", "PENALTY",
            "REDEEM", "TOPUP", "REVERSAL", "WELCOME", "FINE");
    private final LedgerPort ledger;
    public StatementService(LedgerPort ledger) { this.ledger = ledger; }

    @Override public Wallet wallet(UUID member) {
        var w = ledger.wallet(member);
        return new Wallet(w.balance(), w.creditLimit());
    }
    /** Sổ chỉ ghi thêm vào cuối, nên cắt tại một dòng là được đúng sổ của lúc đó. */
    private List<Entry> entries(UUID member, Long snapshotId) {
        var all = ledger.entries(member).stream().map(e -> new Entry(e.postingId(), e.transactionId(), e.contractId(),
                e.reason(), e.delta(), e.balanceAfter(), e.postedAt())).toList();
        if (snapshotId == null) return all;
        if (snapshotId == 0) return List.of(); // lúc xem trang đầu, sổ chưa có dòng nào
        return all.subList(0, indexOf(all, snapshotId) + 1);
    }
    private static int indexOf(List<Entry> rows, long id) {
        for (int i = 0; i < rows.size(); i++) if (rows.get(i).postingId() == id) return i;
        throw DomainException.invalid("BAD_CURSOR", "Mốc trang không thuộc kỳ đã chọn.");
    }

    @Override public Statement statement(UUID member, Query q) {
        if (q.limit() < 1 || q.limit() > 100) throw DomainException.invalid("BAD_LIMIT", "limit từ 1 đến 100.");
        var all = entries(member, q.snapshotId());
        var period = period(all, q);
        int end = q.beforeId() == null ? period.size() : indexOf(period, q.beforeId());
        int start = Math.max(0, end - q.limit());
        var page = period.subList(start, end).reversed();
        return new Statement(q.from() == null ? 0 : balanceBefore(all, q.from()), balanceBefore(all, q.to()), q.to(), page,
                start > 0 ? period.get(start).postingId() : null, all.isEmpty() ? 0 : all.getLast().postingId());
    }

    @Override public String csv(UUID member, Query q) {
        var out = new StringBuilder("postingId,transactionId,contractId,reason,delta,balanceAfter,postedAt\n");
        for (var e : period(entries(member, q.snapshotId()), q))
            out.append(e.postingId()).append(',').append(e.transactionId()).append(',')
               .append(e.contractId() == null ? "" : e.contractId()).append(',').append(e.reason()).append(',')
               .append(e.delta()).append(',').append(e.balanceAfter()).append(',').append(e.postedAt()).append('\n');
        return out.toString();
    }

    private static List<Entry> period(List<Entry> all, Query q) {
        if (q.from() != null && q.to() != null && !q.from().isBefore(q.to()))
            throw DomainException.invalid("BAD_PERIOD", "from phải trước to.");
        if (q.reason() != null && !REASONS.contains(q.reason())) // mã lạ mà trả danh sách rỗng thì giống như không có giao dịch
            throw DomainException.invalid("INVALID_FILTER", "Loại giao dịch không hợp lệ.");
        return all.stream()
                .filter(e -> q.from() == null || !e.postedAt().isBefore(q.from()))
                .filter(e -> q.to() == null || e.postedAt().isBefore(q.to()))
                .filter(e -> q.reason() == null || q.reason().equals(e.reason()))
                .toList();
    }

    // null ở from nghĩa là đầu kỳ = 0; null ở to nghĩa là số dư mới nhất.
    private long balanceBefore(List<Entry> all, Instant at) {
        long balance = 0;
        for (var e : all) if (at == null || e.postedAt().isBefore(at)) balance = e.balanceAfter();
        return balance;
    }
}
