package vn.edu.timebank.ledger.adapter.in.web;

import java.security.Principal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.ledger.application.port.in.StatementUseCase;
import vn.edu.timebank.ledger.application.port.in.StatementUseCase.*;

@RestController
@RequestMapping("/api/v1/me")
public class LedgerController {
    private final StatementUseCase statements;
    public LedgerController(StatementUseCase statements) { this.statements = statements; }
    private static UUID actor(Principal user) { return UUID.fromString(user.getName()); }

    @GetMapping("/wallet")
    public Wallet wallet(Principal user) { return statements.wallet(actor(user)); }

    @GetMapping("/statement")
    public Statement statement(Principal user, @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) OffsetDateTime to, @RequestParam(required = false) String reason,
            @RequestParam(required = false) Long beforeId, @RequestParam(defaultValue = "50") int limit,
            @RequestParam(required = false) Long snapshotId) {
        return statements.statement(actor(user), new Query(instant(from), instant(to), reason, beforeId, limit, snapshotId));
    }

    @GetMapping("/statement.csv")
    public ResponseEntity<String> csv(Principal user, @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE_TIME) OffsetDateTime to, @RequestParam(required = false) String reason,
            @RequestParam(required = false) Long snapshotId) {
        return ResponseEntity.ok().header("Content-Type", "text/csv; charset=utf-8")
                .header("Content-Disposition", "attachment; filename=sao-ke.csv")
                .body(statements.csv(actor(user), new Query(instant(from), instant(to), reason, null, 100, snapshotId)));
    }

    // Thời điểm ISO-8601 kèm múi giờ, ví dụ 2026-12-01T00:00:00+07:00. Sai định dạng thì Spring trả 400.
    private static Instant instant(OffsetDateTime time) { return time == null ? null : time.toInstant(); }
}
