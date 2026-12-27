package vn.edu.timebank.community.infrastructure;

import java.sql.SQLException;
import java.util.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import vn.edu.timebank.community.application.port.in.CommunityUseCase;
import vn.edu.timebank.shared.domain.DomainException;

@Component
public class JdbcCommunity implements CommunityUseCase {
    private final JdbcTemplate db;
    public JdbcCommunity(@Qualifier("businessJdbc") JdbcTemplate db) { this.db = db; }

    public void rate(UUID actor, UUID contract, int stars) {
        write(() -> { db.queryForList("SELECT tb.rate(?,?,?)", contract, actor, stars); return 1; });
    }
    public void report(UUID actor, UUID contract, String reason) {
        write(() -> { db.queryForList("SELECT tb.report_contract(?,?,?)", contract, actor, reason); return 1; });
    }
    public Map<String, Object> reputation(UUID member) {
        return db.queryForMap("SELECT count(*) AS total,coalesce(avg(stars),0) AS average FROM tb.rating WHERE ratee_id=?", member);
    }
    public List<Map<String, Object>> notifications(UUID member) {
        return db.queryForList("SELECT body,created_at::text AS at FROM tb.notification WHERE member_id=? ORDER BY id DESC LIMIT 50", member);
    }
    private void write(java.util.function.IntSupplier action) {
        int rows;
        try { rows = action.getAsInt(); }
        catch (DataAccessResourceFailureException | BadSqlGrammarException e) { throw e; } // hệ thống hỏng, không phải lỗi người dùng
        catch (DataAccessException e) {
            if (e.getMostSpecificCause() instanceof SQLException sql && "F0803".equals(sql.getSQLState())) // hạn mức của F08
                throw DomainException.tooManyAttempts("REPORT_LIMIT", "Bạn đã gửi 5 đơn trong 24 giờ qua.");
            throw DomainException.invalid("REJECTED", "Dữ liệu không hợp lệ.");
        }
        if (rows == 0) throw DomainException.forbidden("FORBIDDEN", "Bạn không có quyền thực hiện.");
    }
}
