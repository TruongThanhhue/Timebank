package vn.edu.timebank.community.infrastructure;

import java.util.*;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.edu.timebank.community.application.port.in.AcceptanceUseCase;
import vn.edu.timebank.shared.domain.DomainException;

@Component
@EnableScheduling
public class JdbcAcceptance implements AcceptanceUseCase {
    private final JdbcTemplate db;
    public JdbcAcceptance(@Qualifier("businessJdbc") JdbcTemplate db) { this.db = db; }

    public void submitFile(UUID key, UUID worker, UUID contract, byte[] data) {
        checked(() -> db.queryForList("SELECT tb.submit_file(?,?,?,?)", key, worker, contract, data));
    }
    public byte[] file(UUID actor, UUID contract) {
        return db.query("""
            SELECT f.data FROM tb.evidence_file f JOIN tb.contract c ON c.id=f.contract_id
            WHERE c.id=? AND ? IN (c.employer_id,c.worker_id)""", (r, n) -> r.getBytes(1), contract, actor)
            .stream().findFirst()
            .orElseThrow(() -> DomainException.notFound("NO_FILE", "Không có file."));
    }
    public String issueOtp(UUID employer, UUID contract) {
        return checked(() -> db.queryForObject("SELECT tb.issue_otp(?,?)", String.class, employer, contract));
    }
    public boolean useOtp(UUID key, UUID worker, UUID contract, String code) {
        return Boolean.TRUE.equals(checked(() ->
                db.queryForObject("SELECT tb.use_otp(?,?,?,?)", Boolean.class, key, worker, contract, code)));
    }
    private static <T> T checked(Supplier<T> action) {
        try { return action.get(); }
        catch (DataAccessException e) {
            String text = String.valueOf(e.getMostSpecificCause().getMessage());
            if (text.contains("EVIDENCE_REQUIRED"))
                throw DomainException.conflict("EVIDENCE_REQUIRED", "Việc tại chỗ cần mã OTP, việc trực tuyến cần tệp kết quả.");
            if (text.contains("OTP_NOT_ALLOWED"))
                throw DomainException.conflict("OTP_NOT_ALLOWED", "Chỉ lấy được mã cho việc tại chỗ đang làm.");
            if (text.contains("IDEMPOTENCY_CONFLICT"))
                throw DomainException.conflict("IDEMPOTENCY_CONFLICT", "Yêu cầu trước đã được ghi nhận, nội dung mới chưa được lưu.");
            throw DomainException.conflict("CONTRACT_REJECTED", "Thao tác không hợp lệ ở trạng thái hiện tại.");
        }
    }
    public List<Map<String, Object>> suspects(UUID admin) {
        return db.queryForList("SELECT * FROM tb.suspects(?)", admin);
    }
    public List<Map<String, Object>> clones(UUID admin) {
        return db.queryForList("SELECT mailbox,array_to_string(members,',') AS members FROM tb.clone_hints(?)", admin);
    }
    // F14: tự nhả xu sau 48 giờ, mỗi lần gọi xử lý một hợp đồng.
    @Scheduled(fixedDelay = 60_000)
    public void releaseDue() {
        for (int i = 0; i < 100 && !db.queryForList("SELECT tb.release_due()").isEmpty(); i++) { }
    }
}
