package vn.edu.timebank.matching.adapter.out.jdbc;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.ColumnMapRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.matching.application.port.out.MatchStore;
import vn.edu.timebank.matching.domain.Fit;

/** Tên sau AS chính là tên trường JSON mà giao diện đọc. */
@Repository
public class JdbcMatchStore implements MatchStore {
    private static final ColumnMapRowMapper CARD = new ColumnMapRowMapper();
    private static final RowMapper<Candidate> ROW = (r, n) -> new Candidate(CARD.mapRow(r, n), r.getBoolean("invited"),
            new Fit(r.getInt("selfLevel"), r.getInt("verifiedLevel"), r.getBoolean("bothFree"),
                    r.getInt("ratings"), r.getDouble("stars"), r.getBoolean("modeOk"), r.getBoolean("preferred")));
    private final JdbcTemplate jdbc;

    public JdbcMatchStore(@Qualifier("businessJdbc") JdbcTemplate jdbc) { this.jdbc = jdbc; }

    /** Không LIMIT ở cả hai câu: cắt trước khi chấm điểm là có thể mất đúng tin hợp nhất. ORDER BY để xếp khi bằng điểm. */
    @Override public List<Candidate> jobs(UUID worker, String keyword) {
        return jdbc.query("""
                WITH pair AS MATERIALIZED (
                    SELECT * FROM tb.match_pair
                    WHERE worker_id=? AND CASE WHEN ?='' THEN invited OR self_level+verified_level>0
                                               ELSE job_id IN (SELECT tb.find_jobs(?,?)) END)
                SELECT job_id AS id, title, skill_name AS skill, work_mode AS "workMode", price, deadline,
                       employer_name AS "employerName", invited, self_level AS "selfLevel",
                       verified_level AS "verifiedLevel", mode_ok AS "modeOk", preferred,
                       employer_id IN (SELECT tb.free_with(worker_id,array_agg(DISTINCT employer_id))
                                       FROM pair GROUP BY worker_id) AS "bothFree",
                       employer_ratings AS ratings, employer_stars AS stars
                FROM pair ORDER BY posted_at DESC, job_id
                """, ROW, worker, keyword, keyword, worker);
    }

    /** md5: người bằng điểm được xáo theo từng tin, để không phải lúc nào cũng cùng 20 người đó được thấy. */
    @Override public List<Candidate> workers(UUID job) {
        return jdbc.query("""
                WITH pair AS MATERIALIZED (
                    SELECT * FROM tb.match_pair WHERE job_id=? AND open_to_work AND self_level+verified_level>0)
                SELECT worker_id AS id, worker_name AS name, invited, self_level AS "selfLevel",
                       verified_level AS "verifiedLevel", mode_ok AS "modeOk", preferred,
                       worker_id IN (SELECT tb.free_with(employer_id,array_agg(worker_id))
                                     FROM pair GROUP BY employer_id) AS "bothFree",
                       worker_ratings AS ratings, worker_stars AS stars
                FROM pair ORDER BY verified_level DESC, self_level DESC, md5(job_id::text||worker_id)
                """, ROW, job);
    }

    @Override public Optional<UUID> owner(UUID job) {
        return jdbc.queryForList("SELECT employer_id FROM tb.job WHERE id=?", UUID.class, job).stream().findFirst();
    }

    @Override public void lock(UUID job) {
        jdbc.queryForList("SELECT id FROM tb.job WHERE id=? FOR UPDATE", job);
    }

    @Override public int invites(UUID job) {
        return jdbc.queryForObject("SELECT count(*) FROM tb.job_invite WHERE job_id=?", Integer.class, job);
    }

    @Override public boolean canInvite(UUID job, UUID worker) {
        return jdbc.queryForObject("""
                SELECT EXISTS (SELECT FROM tb.match_pair WHERE job_id=? AND worker_id=?
                               AND open_to_work AND self_level+verified_level>0 AND NOT invited)
                """, Boolean.class, job, worker);
    }

    @Override public void invite(UUID job, UUID worker) {
        jdbc.update("INSERT INTO tb.job_invite(job_id,worker_id) VALUES(?,?)", job, worker);
    }

    @Override public boolean openToWork(UUID member) {
        return jdbc.queryForObject("SELECT open_to_work FROM tb.member_profile WHERE member_id=?", Boolean.class, member);
    }

    @Override public void openToWork(UUID member, boolean open) {
        jdbc.update("UPDATE tb.member_profile SET open_to_work=? WHERE member_id=?", open, member);
    }
}
