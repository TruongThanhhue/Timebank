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

    @Override public UUID hold(UUID key, UUID employer, UUID job, UUID worker) {
        return call("SELECT tb.hold(?,?,?,?)", key, employer, job, worker);
    }
    @Override public void progress(UUID key, UUID actor, UUID contract, String action, UUID evidence) {
        call("SELECT tb.progress(?,?,?,?,?::uuid)", key, actor, contract, action, evidence);
    }
    @Override public void finish(UUID key, UUID actor, UUID contract, String action) {
        call("SELECT tb.finish(?,?,?,?)", key, actor, contract, action);
    }
    private UUID call(String sql, Object... args) {
        try { return db.queryForObject(sql, UUID.class, args); }
        catch (DataAccessException e) {
            var cause = String.valueOf(e.getMostSpecificCause().getMessage());
            if (cause.contains("REPAY_BEFORE_HIRING"))
                throw DomainException.conflict("REPAY_BEFORE_HIRING", "Cần trả hết nợ TimeCoin trước khi thuê tiếp.");
            throw DomainException.conflict("CONTRACT_REJECTED", "Thao tác không hợp lệ ở trạng thái hiện tại.");
        }
    }
}
