package vn.edu.timebank.verification.infrastructure;

import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.verification.application.port.in.ProofUseCase;
import vn.edu.timebank.verification.application.port.in.VerifiedJobs;
import vn.edu.timebank.verification.application.port.out.*;
import vn.edu.timebank.verification.application.service.ProofService;

@Service
@Transactional("proofTx")
public class TransactionalProofs implements ProofUseCase, VerifiedJobs {
    private final ProofService service;
    public TransactionalProofs(ProofLedger ledger, ProofSignatures signatures, ProofCheckpoints checkpoints,
                               DocumentRepository documents, DocumentAccess access) {
        service = new ProofService(ledger,signatures,checkpoints,documents,access,Clock.systemUTC());
    }

    @Override public Status check(UUID actor, UUID id) { return service.check(actor,id); }
    @Override public Status change(UUID actor, UUID id, Command command) { return service.change(actor,id,command); }
    @Override public void apply(UUID worker, UUID job) { service.apply(worker,job); }
    @Override public UUID hold(UUID request, UUID employer, UUID job, UUID worker, String seenTerms) {
        return service.hold(request,employer,job,worker,seenTerms);
    }
}
