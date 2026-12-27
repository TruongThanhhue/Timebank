package vn.edu.timebank.escrow.application.service;

import java.util.List;
import java.util.UUID;
import vn.edu.timebank.escrow.application.port.in.EscrowUseCase;
import vn.edu.timebank.escrow.application.port.out.EscrowStore;
import vn.edu.timebank.escrow.application.port.out.EscrowStore.Settlement;
import vn.edu.timebank.escrow.domain.Escrow;
import vn.edu.timebank.shared.domain.DomainException;
import static vn.edu.timebank.shared.domain.DomainException.*;

/** Java kiểm tra đúng người. Trạng thái và số dư do database kiểm tra sau khi khóa ví. */
public final class EscrowService implements EscrowUseCase {
    private final EscrowStore store;

    public EscrowService(EscrowStore store) { this.store = store; }

    @Override public List<EscrowView> list(UUID actor, UUID before, String state) {
        return store.ofMember(actor, before, state).stream().map(e -> new EscrowView(e.submissionId(), e.contractId(), e.jobTitle(),
                e.isEmployer(actor) ? e.workerName() : e.employerName(), e.isEmployer(actor), e.amount(),
                e.state().name(), e.penalty(), e.paidPenalty(), e.offline(), e.autoReleaseAt(), e.actions(actor),
                e.terms(), e.termsHash(), e.startsAt(), e.endsAt(), e.now())).toList();
    }

    @Override public UUID hold(UUID key, UUID actor, UUID submissionId, String seenTerms) {
        Escrow escrow = store.bySubmission(submissionId).orElseThrow(EscrowService::unknown);
        escrow.requireEmployer(actor);
        return store.hold(key, escrow, seenTerms);
    }

    @Override public void release(UUID key, UUID actor, UUID contractId) {
        contract(contractId).requireEmployer(actor);
        store.settle(key, actor, contractId, Settlement.ACCEPT);
    }

    @Override public void refund(UUID key, UUID actor, UUID contractId) {
        contract(contractId).requireParty(actor);
        store.settle(key, actor, contractId, Settlement.REFUND);
    }

    @Override public void cancel(UUID key, UUID actor, UUID contractId, long seenPenalty) {
        contract(contractId).requireParty(actor);
        store.settle(key, actor, contractId, Settlement.CANCEL);
        // Mức phạt vừa tăng so với lúc bấm: báo lỗi để giao dịch hoàn tác, chưa ai mất tiền.
        long charged = contract(contractId).penalty();
        if (charged > seenPenalty)
            throw conflict("PENALTY_CHANGED", "Mức phạt đã đổi thành " + charged + " TimeCoin. Hãy xem lại.");
    }

    private Escrow contract(UUID id) { return store.byContract(id).orElseThrow(EscrowService::unknown); }

    private static DomainException unknown() { return notFound("ESCROW_NOT_FOUND", "Không tìm thấy khoản ký quỹ."); }
}
