package vn.edu.timebank.trust.adapter.out.jdbc;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.trust.application.port.out.RatingRepository;
import vn.edu.timebank.trust.domain.Rating;

/** Tên sau AS chính là tên trường JSON mà giao diện đọc. */
@Repository
public class JdbcRatingRepository implements RatingRepository {
    private static final Map<String, String> ERRORS = Map.of(
            "RATING_NOT_ALLOWED", "Chỉ hai bên của hợp đồng được đánh giá nhau, sau khi hợp đồng đã giải ngân hoặc phân xử.",
            "RATING_CLOSED", "Đã hết hạn đánh giá hợp đồng này.",
            "ALREADY_RATED", "Bạn đã đánh giá hợp đồng này rồi.");
    private static final String REVIEW = "SELECT id, role, stars, tags, comment, hidden, created_at AS \"createdAt\", ";
    private static final String NEWEST = " ORDER BY created_at DESC, id LIMIT 21 OFFSET ?";
    private final JdbcTemplate jdbc;

    public JdbcRatingRepository(@Qualifier("businessJdbc") JdbcTemplate jdbc) { this.jdbc = jdbc; }

    /** Đổi mã lỗi của tb.rate thành câu tiếng Việt. Lỗi lạ vẫn ném tiếp thành 500. */
    @Override public void add(UUID contract, UUID rater, Rating r) {
        try {
            jdbc.queryForList("SELECT tb.rate(?,?,?,?,?)", contract, rater, r.stars(), String.join(", ", r.tags()), r.comment());
        } catch (DataAccessException e) {
            String text = String.valueOf(e.getMostSpecificCause().getMessage());
            for (var error : ERRORS.entrySet())
                if (text.contains(error.getKey())) throw DomainException.conflict(error.getKey(), error.getValue());
            throw e;
        }
    }

    @Override public List<Map<String, Object>> waiting(UUID rater) {
        return jdbc.queryForList("""
                SELECT contract_id AS "contractId", title, ratee_name AS "partnerName", role, due, answered
                FROM tb.rating_board WHERE rater_id=? AND stars IS NULL AND due>now() ORDER BY due, contract_id LIMIT 100
                """, rater);
    }

    @Override public List<Map<String, Object>> sent(UUID rater, int offset) {
        return jdbc.queryForList(REVIEW + """
                title, ratee_name AS "partnerName", visible, due
                FROM tb.rating_board WHERE rater_id=? AND stars IS NOT NULL
                """ + NEWEST, rater, offset);
    }

    @Override public List<Map<String, Object>> received(UUID ratee, int offset) {
        return jdbc.queryForList(REVIEW + "title, rater_name AS \"partnerName\" FROM tb.rating_board WHERE ratee_id=? AND visible"
                + NEWEST, ratee, offset);
    }

    @Override public List<Map<String, Object>> reputation(UUID member) {
        return jdbc.queryForList("SELECT role, ratings, stars FROM tb.reputation WHERE member_id=? AND " + ACTIVE
                + " ORDER BY role DESC", member, member);
    }

    /** Không có tên người viết và tên việc, vì chủ tin được chọn không hiện tên mình (F09). */
    @Override public List<Map<String, Object>> about(UUID member, int offset) {
        return jdbc.queryForList(REVIEW + "skill FROM tb.rating_board WHERE ratee_id=? AND visible AND " + ACTIVE
                + NEWEST, member, member, offset);
    }
    /** Cũng không có tên người được đánh giá và tên việc, vì từ đó suy ra được ai viết đánh giá này. */
    @Override public List<Map<String, Object>> given(UUID member, int offset) {
        return jdbc.queryForList(REVIEW + "skill FROM tb.rating_board WHERE rater_id=? AND visible AND " + ACTIVE
                + NEWEST, member, member, offset);
    }
    /** Đã hủy tài khoản thì hồ sơ không còn xem được, đánh giá cũng vậy. */
    private static final String ACTIVE = "EXISTS (SELECT FROM tb.account WHERE id=? AND active)";

    @Override public boolean hide(UUID admin, UUID rating, boolean hidden) {
        return jdbc.update("UPDATE tb.rating SET hidden_by=CASE WHEN ? THEN ?::uuid END WHERE id=? AND ? NOT IN (rater_id,ratee_id)",
                hidden, admin, rating, admin) == 1;
    }
}
