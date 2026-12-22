package vn.edu.timebank.verification.infrastructure;

import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.verification.application.port.in.CredentialUseCase;
import vn.edu.timebank.verification.application.port.out.DocumentAccess;
import vn.edu.timebank.verification.application.port.out.DocumentInspector;
import vn.edu.timebank.verification.application.port.out.DocumentRepository;
import vn.edu.timebank.verification.application.port.out.FileProtection;
import vn.edu.timebank.verification.application.service.CredentialService;

@Service
public class TransactionalCredentials implements CredentialUseCase {
    private final CredentialService service;

    public TransactionalCredentials(DocumentRepository repo, DocumentAccess access, FileProtection protection,
                                    DocumentInspector inspector) {
        service = new CredentialService(repo, access, protection, inspector);
    }

    @Transactional("businessTx")
    @Override public Item upload(UUID actor, Upload upload) { return service.upload(actor, upload); }

    @Transactional("businessTx")
    @Override public Page list(UUID actor, boolean admin, int page, int size) {
        return service.list(actor, admin, page, size);
    }

    // Giữ nhật ký từ chối khi trả về 404. Các thao tác đọc không ghi vào bảng tài liệu.
    @Transactional(transactionManager = "businessTx", noRollbackFor = DomainException.class)
    @Override public Item detail(UUID actor, UUID id) { return service.detail(actor, id); }

    @Transactional(transactionManager = "businessTx", noRollbackFor = DomainException.class)
    @Override public Content original(UUID actor, UUID id) { return service.original(actor, id); }

    @Transactional(transactionManager = "businessTx", noRollbackFor = DomainException.class)
    @Override public Content preview(UUID actor, UUID id, int page) { return service.preview(actor, id, page); }

    @Override public byte[] previewUpload(Upload upload) { return service.previewUpload(upload); }
}
