package vn.edu.timebank.contract.application.port.in;

import java.util.UUID;

public interface ContractUseCase {
    void start(UUID key, UUID actor, UUID contract);
    /** Đóng băng khoản ký quỹ và gửi lý do cho ADMIN. */
    void dispute(UUID key, UUID actor, UUID contract, String reason);
}
