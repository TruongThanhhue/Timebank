package vn.edu.timebank.reward.adapter.out.jdbc;

import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.reward.application.port.out.RewardRepository;
import vn.edu.timebank.reward.domain.Reward;
import vn.edu.timebank.shared.domain.DomainException;

/** Tên sau AS chính là tên trường JSON mà giao diện đọc. */
@Repository
public class JdbcRewardRepository implements RewardRepository {
    private static final Map<String, String> ERRORS = Map.of(
            "REWARD_NOT_FOUND", "Quà này không còn trong danh sách.",
            "REWARD_EXPIRED", "Quà này đã hết hạn đổi.",
            "OUT_OF_STOCK", "Quà này vừa hết. Bạn chưa bị trừ TimeCoin.",
            "REWARD_LIMIT", "Bạn đã đổi đủ số lần cho phép của quà này.",
            "NOT_ENOUGH_COINS", "Không đủ TimeCoin. Chỉ TimeCoin kiếm được từ việc làm mới đổi được quà.",
            "IDEMPOTENCY_CONFLICT", "Mã yêu cầu đã dùng cho thao tác khác.",
            "ALREADY_REVERSED", "Phiếu này đã hủy và đã hoàn TimeCoin.",
            "NOT_REVERSIBLE", "Chỉ hủy được phiếu đổi trong 7 ngày gần đây.",
            "VOUCHER_USED", "Phiếu này đã trao quà nên không hủy được.",
            "FORBIDDEN", "Quản trị viên không tự hủy phiếu của mình.");
    /** Lượt đổi còn tính: phiếu đã hủy thì không. */
    private static final String COUNT = "SELECT count(*) FROM tb.redemption v WHERE v.reward_id=r.id AND v.status<>'CANCELLED'";
    private static final String VOUCHER = """
            SELECT v.id, v.code, v.status, v.cost, r.name, v.created_at AS "createdAt",
                   p.display_name AS "memberName", x.reason
            FROM tb.redemption v JOIN tb.reward r ON r.id=v.reward_id
            LEFT JOIN tb.member_profile p ON p.member_id=v.member_id LEFT JOIN tb.reversal x ON x.original_id=v.id
            """;
    private final JdbcTemplate jdbc;

    public JdbcRewardRepository(@Qualifier("businessJdbc") JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override public long coins(UUID member) {
        return jdbc.queryForObject("SELECT tb.gift_coins(?)", Long.class, member);
    }

    @Override public List<Map<String, Object>> available(UUID member) {
        return jdbc.queryForList("""
                SELECT id, name, description, cost, stock, per_member AS "perMember", expires_at AS "expiresAt",
                       (%s AND v.member_id=?) AS mine
                FROM tb.reward r WHERE active AND stock>0 AND (expires_at IS NULL OR expires_at>now())
                ORDER BY cost, name, id
                """.formatted(COUNT), member);
    }

    @Override public void redeem(UUID key, UUID member, UUID reward) {
        run("SELECT tb.redeem(?,?,?)", key, member, reward);
    }

    @Override public Map<String, Object> voucher(UUID id) { return jdbc.queryForMap(VOUCHER + "WHERE v.id=?", id); }

    @Override public List<Map<String, Object>> vouchersOf(UUID member) {
        return jdbc.queryForList(VOUCHER + "WHERE v.member_id=? ORDER BY v.status<>'ISSUED', v.created_at DESC LIMIT 100", member);
    }

    @Override public List<Map<String, Object>> all() {
        return jdbc.queryForList("""
                SELECT id, name, cost, stock, per_member AS "perMember", expires_at AS "expiresAt", active, (%s) AS redeemed
                FROM tb.reward r ORDER BY active DESC, name, id
                """.formatted(COUNT));
    }

    @Override public UUID add(Reward r) {
        return jdbc.queryForObject("""
                INSERT INTO tb.reward(name,description,cost,stock,per_member,expires_at) VALUES(?,?,?,?,?,?) RETURNING id
                """, UUID.class, r.name(), r.description(), r.cost(), r.stock(), r.perMember(),
                r.expiresAt() == null ? null : Timestamp.from(r.expiresAt()));
    }

    /** Cộng thẳng trong database, nên không mất lượt đổi hay lần thêm hàng nào xảy ra cùng lúc. */
    @Override public boolean addStock(UUID reward, int more) {
        return jdbc.update("UPDATE tb.reward SET stock=stock+? WHERE id=? AND stock+?<=?", more, reward, more, Reward.MAX) == 1;
    }

    @Override public boolean show(UUID reward, boolean active) {
        return jdbc.update("UPDATE tb.reward SET active=? WHERE id=?", active, reward) == 1;
    }

    @Override public List<Map<String, Object>> vouchers(String code) {
        return code.isEmpty() ? jdbc.queryForList(VOUCHER + "WHERE v.status='ISSUED' ORDER BY v.created_at LIMIT 100")
                : jdbc.queryForList(VOUCHER + "WHERE v.code=?", code);
    }

    @Override public boolean use(UUID admin, UUID voucher) {
        return jdbc.update("UPDATE tb.redemption SET status='USED', handled_by=? WHERE id=? AND status='ISSUED'", admin, voucher) == 1;
    }

    @Override public void cancel(UUID key, UUID admin, UUID voucher, String reason) {
        run("SELECT tb.reverse_command(?,?,?,?)", key, admin, voucher, reason);
    }

    /** Đổi mã lỗi của hàm SQL thành câu tiếng Việt. Lỗi lạ vẫn ném tiếp thành 500. */
    private void run(String sql, Object... args) {
        try {
            jdbc.queryForList(sql, args);
        } catch (DataAccessException e) {
            String text = e instanceof DuplicateKeyException ? "IDEMPOTENCY_CONFLICT"
                    : String.valueOf(e.getMostSpecificCause().getMessage());
            for (var error : ERRORS.entrySet())
                if (text.contains(error.getKey())) throw error.getKey().equals("REWARD_NOT_FOUND")
                        ? DomainException.notFound(error.getKey(), error.getValue())
                        : DomainException.conflict(error.getKey(), error.getValue());
            throw e;
        }
    }
}
