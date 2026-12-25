package vn.edu.timebank.escrow.application.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import vn.edu.timebank.escrow.domain.Escrow;

public interface EscrowStore {
    enum Settlement { ACCEPT, REFUND, CANCEL }

    List<Escrow> ofMember(UUID member, UUID before, String state);
    Optional<Escrow> bySubmission(UUID submissionId);
    Optional<Escrow> byContract(UUID contractId);
    UUID hold(UUID key, Escrow escrow, String seenTerms);
    void settle(UUID key, UUID actor, UUID contractId, Settlement action);
}
