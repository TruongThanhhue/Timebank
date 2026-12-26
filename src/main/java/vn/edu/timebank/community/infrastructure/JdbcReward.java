package vn.edu.timebank.community.infrastructure;

import java.util.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import vn.edu.timebank.community.application.port.in.RewardUseCase;
import vn.edu.timebank.shared.domain.DomainException;

@Component
public class JdbcReward implements RewardUseCase {
    private final JdbcTemplate db;
    public JdbcReward(@Qualifier("businessJdbc") JdbcTemplate db) { this.db = db; }

    public void reverse(UUID key, UUID admin, UUID original, String reason) {
        run("SELECT tb.reverse_command(?,?,?,?)", key, admin, original, reason);
    }
    public Map<String, Object> summary(UUID member) {
        return db.queryForMap("SELECT held,earned FROM tb.member_summary(?)", member);
    }
    public List<Map<String, Object>> rewards() {
        return db.queryForList("SELECT id,name,cost,stock FROM tb.reward WHERE stock>0 ORDER BY cost");
    }
    public void redeem(UUID key, UUID member, UUID reward) {
        run("SELECT tb.redeem(?,?,?)", key, member, reward);
    }
    public List<Map<String, Object>> reports(UUID admin) {
        // Chỉ ADMIN thấy dữ liệu. UNCLEAR: có lệnh tranh chấp nhưng không còn đơn tranh chấp tương ứng (dữ liệu trước V32).
        return db.queryForList("""
            SELECT r.* FROM (
                SELECT contract_id,reporter_id,kind,reason FROM tb.report
                UNION ALL
                SELECT c.contract_id,c.actor_id,'UNCLEAR','Tranh chấp cũ không rõ lý do. Hãy hỏi lại người mở.'
                FROM tb.command c WHERE c.action='DISPUTE' AND NOT EXISTS (SELECT 1 FROM tb.report d
                    WHERE d.contract_id=c.contract_id AND d.reporter_id=c.actor_id AND d.kind='DISPUTE')) r
            WHERE EXISTS (SELECT 1 FROM tb.account WHERE id=? AND role='ADMIN' AND active)
              AND NOT EXISTS (SELECT 1 FROM tb.ruling x WHERE x.contract_id=r.contract_id)""", admin);
    }
    public void resolve(UUID key, UUID admin, UUID contract, long award, String reason) {
        run("SELECT tb.admin_resolve(?,?,?,?,?)", key, admin, contract, award, reason);
    }
    private void run(String sql, Object... args) {
        try { db.queryForList(sql, args); }
        catch (DataAccessResourceFailureException | BadSqlGrammarException e) { throw e; } // hệ thống hỏng, không phải lỗi người dùng
        catch (DataAccessException e) { throw DomainException.conflict("REJECTED", "Yêu cầu bị từ chối."); }
    }
}
