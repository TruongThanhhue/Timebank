package vn.edu.timebank.contract.application.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import vn.edu.timebank.contract.domain.Contract;
import vn.edu.timebank.contract.domain.DisputeReason;
import vn.edu.timebank.contract.domain.EvidenceFile;

/** Cổng ra lưu trữ và thực thi trạng thái hợp đồng F14. */
public interface ContractStore {
    Optional<Contract> findById(UUID contractId);

    void start(UUID key, UUID actor, UUID contractId);

    void openDispute(UUID key, UUID actor, UUID contractId, DisputeReason reason);

    void submitFile(UUID key, UUID worker, UUID contractId, EvidenceFile file);

    Optional<byte[]> findFile(UUID actor, UUID contractId);

    /** Người thuê cấp mã đầu buổi khi đến lịch hẹn tại chỗ. */
    String issueCheckIn(UUID employer, UUID contractId);

    boolean verifyCheckIn(UUID key, UUID worker, UUID contractId, String code);

    String issueOtp(UUID employer, UUID contractId);

    boolean verifyOtp(UUID key, UUID worker, UUID contractId, String code);

    /** Tự giải ngân một hợp đồng đủ điều kiện 48 giờ; trả về true nếu có hợp đồng được xử lý. */
    boolean releaseNextDue();

    /** Hợp đồng đã quá hạn tự giải ngân mà không trả được tiền, cần người xem. */
    List<UUID> stuck();
}
