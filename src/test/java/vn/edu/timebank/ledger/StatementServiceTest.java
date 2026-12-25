package vn.edu.timebank.ledger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.*;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;
import vn.edu.timebank.ledger.application.port.in.StatementUseCase.*;
import vn.edu.timebank.ledger.application.port.out.LedgerPort;
import vn.edu.timebank.ledger.application.service.StatementService;
import vn.edu.timebank.shared.domain.DomainException;

class StatementServiceTest {
    private static final Instant T = Instant.parse("2026-12-01T00:00:00Z");
    private long rows = 102;
    // 102 dòng +1 TC, cứ 3 dòng trùng một thời điểm.
    private final StatementService service = new StatementService(new LedgerPort() {
        public WalletRow wallet(UUID m) { return new WalletRow(102, 100); }
        public List<EntryRow> entries(UUID m) {
            return LongStream.rangeClosed(1, rows).mapToObj(i ->
                    new EntryRow(i, UUID.randomUUID(), null, "PAYOUT", 1, i, T.plusSeconds(i / 3))).toList();
        }
    });

    @Test void pagesReturnEveryRowOnce() {
        var seen = new HashSet<Long>();
        Long cursor = null;
        do {
            var page = service.statement(UUID.randomUUID(), new Query(null, null, null, cursor, 7, null));
            page.entries().forEach(e -> seen.add(e.postingId()));
            cursor = page.nextBeforeId();
        } while (cursor != null);
        assertEquals(102, seen.size());
    }

    @Test void laterPagesAndCsvKeepTheFirstPageSnapshot() {
        var member = UUID.randomUUID();
        var first = service.statement(member, new Query(null, null, null, null, 100, null));
        rows = 105; // ba giao dịch mới tới khi người dùng chưa tải hết trang
        var last = service.statement(member, new Query(null, null, null, first.nextBeforeId(), 100, first.snapshotId()));
        assertEquals(102, first.entries().size() + last.entries().size());
        assertEquals(102, last.closingBalance());
        assertEquals(103, service.csv(member, new Query(null, null, null, null, 100, first.snapshotId())).lines().count());
        assertEquals(105, service.statement(member, new Query(null, null, null, null, 100, null)).closingBalance());
        rows = 0;
        long empty = service.statement(member, new Query(null, null, null, null, 100, null)).snapshotId();
        rows = 5;
        assertEquals(0, service.statement(member, new Query(null, null, null, null, 100, empty)).closingBalance());
    }

    @Test void unknownReasonIsAnErrorNotAnEmptyList() {
        var member = UUID.randomUUID();
        for (var reason : List.of("XXX", "payout", "")) {
            var query = new Query(null, null, reason, null, 100, null);
            assertEquals("INVALID_FILTER", assertThrows(DomainException.class, () -> service.statement(member, query)).code());
            assertEquals("INVALID_FILTER", assertThrows(DomainException.class, () -> service.csv(member, query)).code());
        }
        assertEquals(100, service.statement(member, new Query(null, null, "PAYOUT", null, 100, null)).entries().size());
        assertEquals(0, service.statement(member, new Query(null, null, "FEE", null, 100, null)).entries().size()); // mã đúng, chưa có dòng nào
    }

    @Test void openingPlusMovementEqualsClosingAndCsvMatches() {
        var query = new Query(T.plusSeconds(5), T.plusSeconds(20), null, null, 100, null);
        var s = service.statement(UUID.randomUUID(), query);
        assertEquals(s.closingBalance(), s.openingBalance() + s.entries().stream().mapToLong(Entry::delta).sum());
        assertEquals(s.entries().size() + 1, service.csv(UUID.randomUUID(), query).lines().count());
    }
}
