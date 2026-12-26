package vn.edu.timebank.verification.infrastructure;

import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.timebank.verification.application.port.in.ProofUseCase;
import vn.edu.timebank.verification.application.port.in.VerifiedJobs;
import vn.edu.timebank.verification.application.port.out.*;
import vn.edu.timebank.verification.application.service.ProofService;
import vn.edu.timebank.verification.domain.Proof.Signed;

@Service
public class TransactionalProofs implements ProofUseCase, VerifiedJobs, VerifiedProofs {
    private final ProofService service;
    private final TransactionTemplate tx;
    public TransactionalProofs(ProofLedger ledger, ProofSignatures signatures, ProofCheckpoints checkpoints,
                               DocumentRepository documents, DocumentAccess access,
                               @Qualifier("proofTx") PlatformTransactionManager manager) {
        tx = new TransactionTemplate(manager);
        service = new ProofService(ledger,signatures,checkpoints,documents,access,Clock.systemUTC());
    }

    // Đọc quyền bằng kết nối nghiệp vụ xong mới mượn kết nối ký. Giữ cả hai cùng lúc thì hai nhóm kết nối chờ nhau.
    @Override public Status check(UUID actor, UUID id) {
        boolean admin = service.permission(actor,id);
        return tx.execute(status -> service.check(id,admin));
    }
    @Override public Status change(UUID actor, UUID id, Command command) {
        boolean admin = service.permission(actor,id);
        return tx.execute(status -> service.change(actor,id,command,admin));
    }
    @Transactional("proofTx")
    @Override public Map<UUID,Signed> latest() { return service.latest(); }
    @Transactional("proofTx")
    @Override public void apply(UUID worker, UUID job) { service.apply(worker,job); }
    @Transactional("proofTx")
    @Override public UUID hold(UUID request, UUID employer, UUID job, UUID worker, String seenTerms) {
        return service.hold(request,employer,job,worker,seenTerms);
    }
}
