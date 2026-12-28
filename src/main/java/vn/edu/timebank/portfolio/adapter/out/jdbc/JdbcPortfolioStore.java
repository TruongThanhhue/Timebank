package vn.edu.timebank.portfolio.adapter.out.jdbc;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.portfolio.application.port.out.PortfolioStore;

@Repository
public class JdbcPortfolioStore implements PortfolioStore {
    private static final String ACTIVE = " AND EXISTS (SELECT FROM tb.account WHERE id=member_id AND active)";
    private final JdbcTemplate jdbc;

    public JdbcPortfolioStore(@Qualifier("businessJdbc") JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override public void save(UUID member, String kind, byte[] bytes) {
        jdbc.update("""
                INSERT INTO tb.member_media(member_id,kind,bytes) VALUES(?,?,?)
                ON CONFLICT (member_id,kind) DO UPDATE SET bytes=excluded.bytes,updated_at=clock_timestamp()
                """, member, kind, bytes);
    }
    @Override public void delete(UUID member, String kind) {
        jdbc.update("DELETE FROM tb.member_media WHERE member_id=? AND kind=?", member, kind);
    }
    @Override public byte[] find(UUID member, String kind) {
        return jdbc.query("SELECT bytes FROM tb.member_media WHERE member_id=? AND kind=?" + ACTIVE,
                (r, n) -> r.getBytes(1), member, kind).stream().findFirst().orElse(null);
    }
    /** Tên sau AS chính là tên trường JSON mà giao diện đọc. */
    @Override public List<Map<String, Object>> work(UUID member, boolean done, int offset) {
        return jdbc.queryForList("""
                SELECT id, title, skill_name AS skill, work_mode AS "workMode", price, state, at
                FROM tb.member_work WHERE member_id=? AND done=?
                """ + ACTIVE + " ORDER BY at DESC, id LIMIT 21 OFFSET ?", member, done, offset);
    }
}
