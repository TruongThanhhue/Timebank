package vn.edu.timebank.verification.infrastructure;

import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.verification.application.port.in.CredentialSharing;
import vn.edu.timebank.verification.application.port.out.*;
import vn.edu.timebank.verification.application.service.SharingService;

@Service
// noRollbackFor: giữ dòng nhật ký "bị từ chối". Mọi hàm ở đây đều kiểm tra xong rồi mới ghi dữ liệu.
@Transactional(transactionManager = "businessTx", noRollbackFor = DomainException.class)
public class TransactionalSharing implements CredentialSharing {
    private final SharingService service;

    public TransactionalSharing(SharingRepository shares, DocumentRepository documents, ReviewRepository reviews,
                                FileProtection protection, VerifiedProofs proofs) {
        service = new SharingService(shares,documents,reviews,protection,proofs,Clock.systemUTC());
    }

    @Override public Setting setting(UUID actor, UUID id) { return service.setting(actor,id); }
    @Override public Setting publish(UUID actor, UUID id, Publish command) { return service.publish(actor,id,command); }
    @Override public Setting withdraw(UUID actor, UUID id) { return service.withdraw(actor,id); }
    @Override public Page list(UUID owner, int page) { return service.list(owner,page); }
    @Override public byte[] image(UUID viewer, UUID owner, UUID share, int page) {
        return service.image(viewer,owner,share,page);
    }
}
