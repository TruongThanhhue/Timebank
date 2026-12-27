package vn.edu.timebank.contract.adapter.out.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.contract.application.port.out.ContractStore;
import vn.edu.timebank.contract.domain.Contract;
import vn.edu.timebank.contract.domain.DisputeReason;
import vn.edu.timebank.contract.domain.EvidenceFile;
import vn.edu.timebank.shared.domain.DomainException;

import static java.util.Map.entry;

/** Adapter PostgreSQL cho F14. Chỉ dùng bảng/view/hàm đã cấp quyền cho tb_backend trong ops/grants.sql. */
@Repository
public class JdbcContract implements ContractStore {
    private static final Map<String, String> CONFLICTS = Map.ofEntries(
            entry("TOO_EARLY", "Chưa tới giờ hẹn nên chưa bắt đầu được."),
            entry("SLOT_OVER", "Đã qua khung giờ đã chốt nên không bắt đầu được."),
            entry("SLOT_REQUIRED", "Thiếu lịch đã ký quỹ. Hãy liên hệ quản trị viên."),
            entry("EVIDENCE_REQUIRED", "Việc tại chỗ cần mã OTP, việc trực tuyến cần tệp kết quả."),
            entry("CHECK_IN_REQUIRED", "Việc tại chỗ cần xác nhận Check-in trước khi bắt đầu."),
            entry("OTP_NOT_ALLOWED", "Không cấp được mã ở bước này. Nếu người làm vừa xác nhận xong, hãy đóng hộp mã để xem trạng thái mới."),
            entry("IDEMPOTENCY_CONFLICT", "Yêu cầu trước đã được ghi nhận, nội dung mới chưa được lưu.")
    );

    private final JdbcTemplate db;

    public JdbcContract(@Qualifier("businessJdbc") JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public Optional<Contract> findById(UUID contractId) {
        return db.query("""
                SELECT c.id, c.job_id, b.title, c.skill_code, c.required_level,
                       c.employer_id, b.employer_name, c.worker_id, b.worker_name,
                       c.amount, b.state, b.offline, c.signed_at,
                       s.starts_at, s.ends_at, s.starts_at > statement_timestamp() AS too_early, hist.submitted_at AS submitted_at,
                       tb.has_evidence(c.id) AS has_evidence,
                       tb.can_auto_release(c.id) AS can_auto_release,
                       b.penalty_due, b.penalty_paid, b.terms, c.terms_hash
                FROM tb.contract c
                JOIN tb.escrow_board b ON b.contract_id = c.id
                JOIN tb.contract_submission_time hist ON hist.contract_id = c.id
                LEFT JOIN tb.job_schedule s ON s.job_id = c.job_id
                WHERE c.id = ?
                """, (r, n) -> toContract(r), contractId).stream().findFirst();
    }

    @Override
    public void start(UUID key, UUID actor, UUID contractId) {
        checked(() -> db.queryForObject("SELECT tb.progress(?,?,?,'START')", UUID.class, key, actor, contractId));
    }

    @Override
    public void openDispute(UUID key, UUID actor, UUID contractId, DisputeReason reason) {
        checked(() -> db.queryForObject("SELECT tb.open_dispute(?,?,?,?)", UUID.class,
                key, actor, contractId, reason.value()));
    }

    @Override
    public void submitFile(UUID key, UUID worker, UUID contractId, EvidenceFile file) {
        checked(() -> db.queryForList("SELECT tb.submit_file(?,?,?,?)",
                key, worker, contractId, file.bytes()));
    }

    @Override
    public Optional<byte[]> findFile(UUID actor, UUID contractId) {
        return db.query("""
                SELECT f.data
                FROM tb.evidence_file f
                JOIN tb.contract c ON c.id = f.contract_id
                WHERE c.id = ? AND ? IN (c.employer_id, c.worker_id)
                """, (r, n) -> r.getBytes(1), contractId, actor).stream().findFirst();
    }

    @Override
    public String issueCheckIn(UUID employer, UUID contractId) {
        return checked(() -> db.queryForObject("SELECT tb.issue_checkin(?,?)", String.class, employer, contractId));
    }

    @Override
    public boolean verifyCheckIn(UUID key, UUID worker, UUID contractId, String code) {
        return Boolean.TRUE.equals(checked(() ->
                db.queryForObject("SELECT tb.use_checkin(?,?,?,?)", Boolean.class, key, worker, contractId, code)));
    }

    @Override
    public String issueOtp(UUID employer, UUID contractId) {
        return checked(() -> db.queryForObject("SELECT tb.issue_otp(?,?)", String.class, employer, contractId));
    }

    @Override
    public boolean verifyOtp(UUID key, UUID worker, UUID contractId, String code) {
        return Boolean.TRUE.equals(checked(() ->
                db.queryForObject("SELECT tb.use_otp(?,?,?,?)", Boolean.class, key, worker, contractId, code)));
    }

    @Override
    public boolean releaseNextDue() {
        return !db.queryForList("SELECT tb.release_due()").isEmpty();
    }

    @Override
    public List<UUID> stuck() {
        // View chỉ hiện submitted_at khi hợp đồng đủ điều kiện tự giải ngân.
        return db.queryForList("""
                SELECT contract_id FROM tb.escrow_board
                WHERE state='SUBMITTED' AND submitted_at<=clock_timestamp()-interval '48 hours'
                """, UUID.class);
    }

    private static <T> T checked(Supplier<T> action) {
        try {
            return action.get();
        } catch (DataAccessResourceFailureException | BadSqlGrammarException e) {
            throw e; // hệ thống hỏng, không phải lỗi người dùng
        } catch (DataAccessException e) {
            Throwable cause = e.getMostSpecificCause();
            String message = String.valueOf(cause.getMessage());
            for (var entry : CONFLICTS.entrySet()) {
                if (message.contains(entry.getKey())) {
                    throw DomainException.conflict(entry.getKey(), entry.getValue());
                }
            }
            if (message.contains("report_reason_check")) {
                throw DomainException.invalid("INVALID_REASON",
                        "Lý do cần có nội dung đọc được từ 10 đến 1000 ký tự.");
            }
            String sqlState = cause instanceof SQLException sql ? sql.getSQLState() : null;
            if ("P0002".equals(sqlState)
                    || message.contains("query returned no rows")
                    || message.contains("evidence_file_contract_id_fkey")) {
                throw DomainException.notFound("CONTRACT_NOT_FOUND", "Không tìm thấy hợp đồng.");
            }
            throw DomainException.conflict("CONTRACT_REJECTED", "Thao tác không hợp lệ ở trạng thái hiện tại.");
        }
    }

    private static Contract toContract(ResultSet r) throws SQLException {
        return new Contract(
                r.getObject("id", UUID.class),
                r.getObject("job_id", UUID.class),
                r.getString("title"),
                r.getString("skill_code"),
                r.getInt("required_level"),
                r.getObject("employer_id", UUID.class),
                r.getString("employer_name"),
                r.getObject("worker_id", UUID.class),
                r.getString("worker_name"),
                r.getLong("amount"),
                r.getString("state"),
                r.getBoolean("offline"),
                instant(r.getTimestamp("signed_at")),
                instant(r.getTimestamp("starts_at")),
                instant(r.getTimestamp("ends_at")),
                r.getBoolean("too_early"), // giờ của PostgreSQL, null là hợp đồng cũ không có lịch
                instant(r.getTimestamp("submitted_at")),
                r.getBoolean("has_evidence"),
                r.getBoolean("can_auto_release"),
                r.getLong("penalty_due"),
                r.getLong("penalty_paid"),
                r.getString("terms"),
                r.getString("terms_hash")
        );
    }

    private static Instant instant(Timestamp ts) {
        return ts == null ? null : ts.toInstant();
    }
}
