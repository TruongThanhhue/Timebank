package vn.edu.timebank.verification.infrastructure;

import java.time.Clock;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.verification.application.port.in.ReviewUseCase;
import vn.edu.timebank.verification.application.port.out.*;
import vn.edu.timebank.verification.application.service.ReviewService;

@Service
@Transactional("businessTx")
public class TransactionalReview implements ReviewUseCase {
    private final ReviewService service;

    public TransactionalReview(DocumentRepository documents, DocumentAccess access, ReviewRepository reviews,
                               FileProtection protection, DocumentInspector inspector, Redactor redactor) {
        service = new ReviewService(documents, access, reviews, protection, inspector, redactor,
                Clock.system(ZoneId.of("Asia/Ho_Chi_Minh")));
    }

    @Override public Status status(UUID actor, UUID id) { return service.status(actor, id); }
    // OCR can take seconds. Release the database connection before calling the local engine.
    @Transactional(transactionManager = "businessTx", propagation = Propagation.NOT_SUPPORTED)
    @Override public Hints suggest(UUID actor, UUID id, int page) { return service.suggest(actor, id, page); }
    @Override public Status prepare(UUID actor, UUID id, Draft draft) { return service.prepare(actor, id, draft); }
    @Override public byte[] page(UUID actor, UUID id, int revision, int page, boolean original) {
        return service.page(actor, id, revision, page, original);
    }
    @Override public Status submit(UUID actor, UUID id, Confirm confirm) { return service.submit(actor, id, confirm); }
    @Override public Status decide(UUID actor, UUID id, Decision decision) { return service.decide(actor, id, decision); }
}
