package vn.edu.timebank.community.infrastructure;

import java.util.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import vn.edu.timebank.community.application.port.in.CommunityUseCase;
import vn.edu.timebank.shared.domain.DomainException;

@Component
public class JdbcCommunity implements CommunityUseCase {
    private final JdbcTemplate db;
    public JdbcCommunity(@Qualifier("businessJdbc") JdbcTemplate db) { this.db = db; }

    public List<Map<String, Object>> matches(UUID member) {
        return db.queryForList("""
            SELECT j.id,j.title,j.price,j.work_mode,s.self_declared_level FROM tb.job j
            JOIN tb.member_skill s ON s.skill_code=j.skill_code AND s.member_id=?
            WHERE j.open AND j.deadline>clock_timestamp() AND j.employer_id<>s.member_id
            ORDER BY s.self_declared_level DESC,j.posted_at DESC LIMIT 20""", member);
    }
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
        catch (DataAccessException e) { throw DomainException.invalid("REJECTED", "Dữ liệu không hợp lệ."); }
        if (rows == 0) throw DomainException.forbidden("FORBIDDEN", "Bạn không có quyền thực hiện.");
    }
}
