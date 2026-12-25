package vn.edu.timebank.contract.adapter.out.jdbc;

import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import vn.edu.timebank.contract.application.port.in.ContractUseCase;
import vn.edu.timebank.shared.domain.DomainException;

@Component
public class JdbcContract implements ContractUseCase {
    private final JdbcTemplate db;
    public JdbcContract(@Qualifier("businessJdbc") JdbcTemplate db) { this.db = db; }

    @Override public void start(UUID key, UUID actor, UUID contract) {
        call("SELECT tb.progress(?,?,?,'START')", key, actor, contract);
    }
    @Override public void dispute(UUID key, UUID actor, UUID contract, String reason) {
        String text = reason == null ? "" : reason.strip();
        if (text.length() < 10 || text.length() > 1000)
            throw DomainException.invalid("INVALID_REASON", "Lý do cần từ 10 đến 1000 ký tự.");
        call("SELECT tb.open_dispute(?,?,?,?)", key, actor, contract, text);
    }
    private UUID call(String sql, Object... args) {
        try { return db.queryForObject(sql, UUID.class, args); }
        catch (DataAccessException e) {
            String text = String.valueOf(e.getMostSpecificCause().getMessage());
            if (text.contains("TOO_EARLY"))
                throw DomainException.conflict("TOO_EARLY", "Chưa tới giờ hẹn nên chưa bắt đầu được.");
            if (text.contains("SLOT_OVER"))
                throw DomainException.conflict("SLOT_OVER", "Đã qua khung giờ đã chốt nên không bắt đầu được.");
            if (text.contains("SLOT_REQUIRED"))
                throw DomainException.conflict("SLOT_REQUIRED", "Thiếu lịch đã ký quỹ. Hãy liên hệ quản trị viên.");
            if (text.contains("IDEMPOTENCY_CONFLICT"))
                throw DomainException.conflict("IDEMPOTENCY_CONFLICT", "Yêu cầu trước đã được ghi nhận, nội dung mới chưa được lưu.");
            throw DomainException.conflict("CONTRACT_REJECTED", "Thao tác không hợp lệ ở trạng thái hiện tại.");
        }
    }
}
