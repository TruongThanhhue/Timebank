package vn.edu.timebank.escrow.infrastructure;

import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.escrow.application.port.in.EscrowUseCase;
import vn.edu.timebank.escrow.application.port.out.EscrowStore;
import vn.edu.timebank.escrow.application.service.EscrowService;

/** Mỗi thao tác là một giao dịch: hoặc tiền và trạng thái cùng đổi, hoặc không gì đổi. */
@Service
@Transactional("businessTx")
public class TransactionalEscrow implements EscrowUseCase {
    private final EscrowService core;

    public TransactionalEscrow(EscrowStore store) { core = new EscrowService(store); }

    @Override public List<EscrowView> list(UUID actor, UUID before, String state) { return core.list(actor, before, state); }
    @Override public UUID hold(UUID key, UUID actor, UUID submission, String seen) { return core.hold(key, actor, submission, seen); }
    @Override public void release(UUID key, UUID actor, UUID contract) { core.release(key, actor, contract); }
    @Override public void refund(UUID key, UUID actor, UUID contract) { core.refund(key, actor, contract); }
    @Override public void cancel(UUID key, UUID actor, UUID contract, long seen) { core.cancel(key, actor, contract, seen); }
}
