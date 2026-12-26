package vn.edu.timebank.verification.infrastructure;

import java.time.Clock;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.verification.application.port.in.ReviewUseCase;
import vn.edu.timebank.verification.application.port.out.*;
import vn.edu.timebank.verification.application.service.ReviewService;

@Service
public class TransactionalReview implements ReviewUseCase {
    private final ReviewService service;
    private final TransactionTemplate tx;

    public TransactionalReview(DocumentRepository documents, DocumentAccess access, ReviewRepository reviews,
                               FileProtection protection, DocumentInspector inspector, Redactor redactor,
                               @Qualifier("businessTx") PlatformTransactionManager manager) {
        tx = new TransactionTemplate(manager);
        service = new ReviewService(documents, access, reviews, protection, inspector, redactor,
                Clock.system(ZoneId.of("Asia/Ho_Chi_Minh")));
    }

    // noRollbackFor: giữ dòng nhật ký "bị từ chối". Các hàm này đều kiểm tra xong rồi mới ghi dữ liệu.
    @Transactional(transactionManager = "businessTx", noRollbackFor = DomainException.class)
    @Override public Status status(UUID actor, UUID id) { return service.status(actor, id); }
    @Transactional(transactionManager = "businessTx", noRollbackFor = DomainException.class)
    @Override public Status submit(UUID actor, UUID id, Confirm confirm) { return service.submit(actor, id, confirm); }
    @Transactional(transactionManager = "businessTx", noRollbackFor = DomainException.class)
    @Override public Status decide(UUID actor, UUID id, Decision decision) { return service.decide(actor, id, decision); }

    // Ba hàm dưới dựng ảnh mất nhiều giây nên không có @Transactional: mỗi câu SQL tự mượn rồi trả kết nối ngay.
    // Dùng NOT_SUPPORTED thì Spring vẫn giữ kết nối tới hết hàm.
    @Override public Hints suggest(UUID actor, UUID id, int page) { return service.suggest(actor, id, page); }
    @Override public byte[] page(UUID actor, UUID id, int revision, int page, boolean original) {
        return service.page(actor, id, revision, page, original);
    }
    @Override public Status prepare(UUID actor, UUID id, Draft draft) {
        var pages = service.mask(actor, id, draft);
        return tx.execute(status -> service.save(actor, id, draft.revision(), pages));
    }
}
