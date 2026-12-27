package vn.edu.timebank.contract.application.service;

import java.util.UUID;
import vn.edu.timebank.contract.application.port.in.ContractUseCase;
import vn.edu.timebank.contract.application.port.out.ContractStore;
import vn.edu.timebank.contract.domain.Contract;
import vn.edu.timebank.contract.domain.DisputeReason;
import vn.edu.timebank.contract.domain.EvidenceFile;
import vn.edu.timebank.shared.domain.DomainException;

/** Điều phối nghiệp vụ F14 thuần Java, không phụ thuộc Spring hay JDBC. */
public final class ContractService implements ContractUseCase {
    private final ContractStore store;

    public ContractService(ContractStore store) {
        this.store = store;
    }

    @Override
    public ContractDetail detail(UUID actor, UUID contractId) {
        Contract c = store.findById(contractId)
                .orElseThrow(() -> DomainException.notFound("CONTRACT_NOT_FOUND", "Không tìm thấy hợp đồng."));
        c.requireParty(actor);
        return new ContractDetail(
                c.id(), c.jobId(), c.jobTitle(), c.skillCode(), c.requiredLevel(),
                c.employerId(), c.employerName(), c.workerId(), c.workerName(),
                c.isEmployer(actor), c.amount(), c.state(), c.offline(),
                c.signedAt(), c.startsAt(), c.endsAt(), c.submittedAt(), c.autoReleaseAt(),
                c.hasEvidence(), c.penaltyDue(), c.penaltyPaid(), c.terms(), c.termsHash()
        );
    }

    @Override
    public void start(UUID key, UUID actor, UUID contractId) {
        store.start(key, actor, contractId);
    }

    @Override
    public void dispute(UUID key, UUID actor, UUID contractId, String reason) {
        DisputeReason validReason = DisputeReason.of(reason);
        store.findById(contractId).ifPresent(c -> c.requireDisputable(actor)); // các luật còn lại do tb.open_dispute kiểm tra
        store.openDispute(key, actor, contractId, validReason);
    }

    @Override
    public void submitFile(UUID key, UUID worker, UUID contractId, byte[] data) {
        EvidenceFile validFile = EvidenceFile.of(data);
        store.submitFile(key, worker, contractId, validFile);
    }

    @Override
    public byte[] downloadFile(UUID actor, UUID contractId) {
        return store.findFile(actor, contractId)
                .orElseThrow(() -> DomainException.notFound("NO_FILE", "Không có tệp kết quả."));
    }

    @Override
    public String issueCheckIn(UUID employer, UUID contractId) {
        return store.issueCheckIn(employer, contractId);
    }

    @Override
    public boolean verifyCheckIn(UUID key, UUID worker, UUID contractId, String code) {
        // Chuyển thẳng xuống DB để đối chiếu idempotency theo lần cấp OTP và khóa yêu cầu.
        return store.verifyCheckIn(key, worker, contractId, code);
    }

    @Override
    public String issueOtp(UUID employer, UUID contractId) {
        return store.issueOtp(employer, contractId);
    }

    @Override
    public boolean verifyOtp(UUID key, UUID worker, UUID contractId, String code) {
        // Chuyển thẳng xuống DB để đối chiếu idempotency theo lần cấp OTP và khóa yêu cầu.
        return store.verifyOtp(key, worker, contractId, code);
    }
}
