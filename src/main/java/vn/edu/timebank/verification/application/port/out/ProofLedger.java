package vn.edu.timebank.verification.application.port.out;

import java.util.List;
import java.util.UUID;
import vn.edu.timebank.verification.domain.Proof.*;

public interface ProofLedger {
    void lock(boolean writing);
    Source approved(UUID document);
    List<Signed> history();
    void append(Signed event);
    UUID verifiedJob(String head, UUID job, UUID worker, UUID request, UUID employer, String seenTerms);
}
