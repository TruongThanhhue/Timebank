package vn.edu.timebank.community.infrastructure;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import vn.edu.timebank.community.application.port.in.AcceptanceUseCase;

/** Truy vấn giám sát gian lận (F15). Nghiệm thu và lịch tự giải ngân F14 đã chuyển sang module contract. */
@Component
public class JdbcAcceptance implements AcceptanceUseCase {
    private final JdbcTemplate db;

    public JdbcAcceptance(@Qualifier("businessJdbc") JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public List<Map<String, Object>> suspects(UUID admin) {
        return db.queryForList("SELECT * FROM tb.suspects(?)", admin);
    }

    @Override
    public List<Map<String, Object>> clones(UUID admin) {
        return db.queryForList("SELECT mailbox,array_to_string(members,',') AS members FROM tb.clone_hints(?)", admin);
    }
}
