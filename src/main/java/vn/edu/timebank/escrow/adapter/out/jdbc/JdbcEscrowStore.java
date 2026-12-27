package vn.edu.timebank.escrow.adapter.out.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import static java.util.Map.entry;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.escrow.application.port.out.EscrowStore;
import vn.edu.timebank.escrow.domain.*;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.verification.application.port.in.VerifiedJobs;

@Repository
public class JdbcEscrowStore implements EscrowStore {
    private static final Map<String, String> ERRORS = Map.ofEntries(
            entry("TERMS_CHANGED", "Điều khoản đã đổi so với lúc bạn xem, chưa trừ tiền. Hãy xem lại giá và giờ làm mới."),
            entry("SLOT_REQUIRED", "Hai bên chưa chốt giờ bắt đầu. Hãy gửi đề xuất có giờ bắt đầu trong Tin nhắn."),
            entry("SLOT_PAST", "Giờ bắt đầu đã qua, chưa trừ tiền. Hãy chốt giờ mới trong Tin nhắn."),
            entry("SLOT_OVER", "Đã qua khung giờ đã chốt nên không bắt đầu được. Người làm trả lại tiền hoặc người thuê hủy, không ai bị phạt."),
            entry("SLOT_TAKEN", "Một trong hai bên đã bận khung giờ này, chưa trừ tiền. Hãy chốt giờ khác trong Tin nhắn."),
            entry("APPLICATION_STATE_REQUIRED", "Người này vừa rút đơn hoặc vừa bị bỏ chọn, chưa trừ tiền."),
            entry("ALREADY_HELD", "Hợp đồng này đã ký quỹ rồi."),
            entry("JOB_CLOSED_OR_FORBIDDEN", "Tin đã đóng, không thể ký quỹ."),
            entry("REPAY_BEFORE_HIRING", "Ví đang âm. Hãy trả hết nợ trước khi thuê tiếp."),
            entry("CREDIT_LIMIT", "Không đủ TimeCoin. Xong 3 việc cho 3 người thuê khác nhau thì được nợ trong mức đã kiếm, tối đa 100."),
            entry("MEMBER_INACTIVE", "Tài khoản của một trong hai bên đã hủy. Hãy đăng tin mới để chọn người khác."),
            entry("ALREADY_SETTLED", "Khoản ký quỹ đã quyết toán."),
            entry("FUNDS_FROZEN", "Khoản ký quỹ đang bị đóng băng do tranh chấp."),
            entry("RELEASE_NOT_ALLOWED", "Chỉ giải ngân được sau khi người làm nộp kết quả."),
            entry("REFUND_NOT_ALLOWED", "Chỉ người làm được hoàn tiền và phải trước khi bắt đầu."),
            entry("CANCEL_REQUIRES_DISPUTE", "Việc đã bắt đầu nên người thuê không tự hủy được. Hãy duyệt hoặc mở tranh chấp để quản trị viên phân xử."),
            entry("IDEMPOTENCY_CONFLICT", "Mã yêu cầu đã dùng cho thao tác khác."));
    private final JdbcTemplate jdbc;
    private final VerifiedJobs verified;

    public JdbcEscrowStore(@Qualifier("businessJdbc") JdbcTemplate jdbc, VerifiedJobs verified) {
        this.jdbc = jdbc;
        this.verified = verified;
    }

    @Override public List<Escrow> ofMember(UUID member, UUID before, String state) {
        return find("""
                ? IN (employer_id,worker_id) AND (?::text IS NULL OR state=?::text) AND (?::uuid IS NULL OR
                (applied_at,submission_id) < (SELECT submitted_at,id FROM tb.job_submission WHERE id=?::uuid))
                ORDER BY applied_at DESC,submission_id DESC LIMIT 100
                """, member, state, state, before, before);
    }
    @Override public Optional<Escrow> bySubmission(UUID id) { return find("submission_id=?", id).stream().findFirst(); }
    @Override public Optional<Escrow> byContract(UUID id) { return find("contract_id=?", id).stream().findFirst(); }

    /** Việc chuyên môn phải qua F11 để kiểm tra lại chứng thực ngay trước khi giữ tiền. */
    @Override public UUID hold(UUID key, Escrow e, String seen) {
        return run(() -> e.requiredLevel() > 0
                ? verified.hold(key, e.employerId(), e.jobId(), e.workerId(), seen)
                : jdbc.queryForObject("SELECT tb.hold(?,?,?,?,?)", UUID.class, key, e.employerId(), e.jobId(), e.workerId(), seen));
    }

    @Override public void settle(UUID key, UUID actor, UUID contract, Settlement action) {
        run(() -> jdbc.queryForObject("SELECT tb.finish(?,?,?,?)", UUID.class, key, actor, contract, action.name()));
    }

    private List<Escrow> find(String where, Object... args) {
        return jdbc.query("SELECT *,statement_timestamp() AS now FROM tb.escrow_board LEFT JOIN tb.job_schedule USING (job_id) WHERE " + where,
                (r, n) -> toEscrow(r), args);
    }

    private static Escrow toEscrow(ResultSet r) throws SQLException {
        var submitted = r.getTimestamp("submitted_at");
        var starts = r.getTimestamp("starts_at");
        var ends = r.getTimestamp("ends_at");
        return new Escrow(r.getObject("submission_id", UUID.class), r.getObject("contract_id", UUID.class),
                r.getObject("job_id", UUID.class), r.getString("title"), r.getInt("required_level"),
                r.getObject("employer_id", UUID.class), r.getString("employer_name"),
                r.getObject("worker_id", UUID.class), r.getString("worker_name"),
                r.getLong("amount"), EscrowState.valueOf(r.getString("state")),
                submitted == null ? null : submitted.toInstant(), r.getLong("penalty_due"),
                r.getLong("penalty_paid"), r.getBoolean("offline"),
                new CancellationPolicy(r.getInt("reserved_bps"), r.getInt("started_bps"), r.getInt("submitted_bps")),
                r.getString("terms"), r.getString("terms_hash"),
                starts == null ? null : starts.toInstant(),
                ends == null ? null : ends.toInstant(), r.getTimestamp("now").toInstant());
    }

    /** Đổi mã lỗi trong hàm SQL thành lỗi nghiệp vụ 409. Lỗi lạ vẫn ném tiếp thành 500. */
    private static UUID run(Supplier<UUID> action) {
        try {
            return action.get();
        } catch (DataAccessException e) {
            String text = String.valueOf(e.getMostSpecificCause().getMessage());
            if (text.contains("SKILL_NOT_VERIFIED"))
                throw DomainException.forbidden("SKILL_NOT_VERIFIED", "Chứng thực của người làm không còn hiệu lực.");
            for (var error : ERRORS.entrySet())
                if (text.contains(error.getKey())) throw DomainException.conflict(error.getKey(), error.getValue());
            throw e;
        }
    }
}
