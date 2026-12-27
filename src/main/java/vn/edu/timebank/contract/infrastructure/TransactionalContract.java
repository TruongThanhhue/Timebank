package vn.edu.timebank.contract.infrastructure;

import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.contract.application.port.in.ContractUseCase;
import vn.edu.timebank.contract.application.port.out.ContractStore;
import vn.edu.timebank.contract.application.service.ContractService;

/** Bọc các ca sử dụng F14 trong giao dịch businessTx (cùng mẫu với TransactionalEscrow). */
@Service
@Transactional("businessTx")
public class TransactionalContract implements ContractUseCase {
    private final ContractService core;

    public TransactionalContract(ContractStore store) {
        this.core = new ContractService(store);
    }

    @Override
    @Transactional(value = "businessTx", readOnly = true)
    public ContractDetail detail(UUID actor, UUID contractId) {
        return core.detail(actor, contractId);
    }

    @Override
    public void start(UUID key, UUID actor, UUID contractId) {
        core.start(key, actor, contractId);
    }

    @Override
    public void dispute(UUID key, UUID actor, UUID contractId, String reason) {
        core.dispute(key, actor, contractId, reason);
    }

    @Override
    public void submitFile(UUID key, UUID worker, UUID contractId, byte[] data) {
        core.submitFile(key, worker, contractId, data);
    }

    @Override
    @Transactional(value = "businessTx", readOnly = true)
    public byte[] downloadFile(UUID actor, UUID contractId) {
        return core.downloadFile(actor, contractId);
    }

    @Override
    public String issueCheckIn(UUID employer, UUID contractId) {
        return core.issueCheckIn(employer, contractId);
    }

    @Override
    public boolean verifyCheckIn(UUID key, UUID worker, UUID contractId, String code) {
        return core.verifyCheckIn(key, worker, contractId, code);
    }

    @Override
    public String issueOtp(UUID employer, UUID contractId) {
        return core.issueOtp(employer, contractId);
    }

    @Override
    public boolean verifyOtp(UUID key, UUID worker, UUID contractId, String code) {
        return core.verifyOtp(key, worker, contractId, code);
    }
}
