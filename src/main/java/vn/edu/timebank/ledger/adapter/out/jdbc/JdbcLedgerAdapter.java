package vn.edu.timebank.ledger.adapter.out.jdbc;

import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import vn.edu.timebank.ledger.application.port.out.LedgerPort;

@Component
public class JdbcLedgerAdapter implements LedgerPort {
    private final JdbcTemplate db;
    public JdbcLedgerAdapter(@Qualifier("businessJdbc") JdbcTemplate db) { this.db = db; }

    @Override public WalletRow wallet(UUID member) {
        return db.queryForObject("SELECT balance,tb.hiring_limit(member_id) FROM tb.wallet WHERE member_id=?",
                (r, n) -> new WalletRow(r.getLong(1), r.getInt(2)), member);
    }
    @Override public List<EntryRow> entries(UUID member) {
        return db.query("SELECT * FROM tb.member_ledger(?)",
                (r, n) -> new EntryRow(r.getLong(1), r.getObject(2, UUID.class), r.getObject(3, UUID.class),
                        r.getString(4), r.getLong(5), r.getLong(6), r.getTimestamp(7).toInstant()), member);
    }
}
