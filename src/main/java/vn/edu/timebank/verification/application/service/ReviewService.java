package vn.edu.timebank.verification.application.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.verification.application.port.in.ReviewUseCase;
import vn.edu.timebank.verification.application.port.out.*;
import vn.edu.timebank.verification.domain.Document;
import vn.edu.timebank.verification.domain.Review;
import vn.edu.timebank.verification.domain.Review.State;

public final class ReviewService implements ReviewUseCase {
    private static final int MAX_VERSIONS = 20;
    private final DocumentRepository documents;
    private final DocumentAccess access;
    private final ReviewRepository reviews;
    private final FileProtection protection;
    private final DocumentInspector inspector;
    private final Redactor redactor;
    private final Clock clock;

    public ReviewService(DocumentRepository documents, DocumentAccess access, ReviewRepository reviews,
                         FileProtection protection, DocumentInspector inspector, Redactor redactor, Clock clock) {
        this.documents = documents;
        this.access = access;
        this.reviews = reviews;
        this.protection = protection;
        this.inspector = inspector;
        this.redactor = redactor;
        this.clock = clock;
    }

    private Document readable(UUID actor, UUID id, boolean ownerOnly) {
        Document doc = documents.find(id);
        boolean allowed = doc != null && access.canRead(actor, doc.ownerId());
        if (doc != null && !allowed) documents.audit(actor, id, Document.Action.DETAIL, false);
        if (!allowed)
            throw DomainException.notFound("DOCUMENT_NOT_FOUND", "Không tìm thấy chứng chỉ.");
        if (ownerOnly && !doc.ownerId().equals(actor))
            throw DomainException.forbidden("OWNER_REQUIRED", "Chỉ chủ tài liệu được chuẩn bị và gửi bản che.");
        return doc;
    }

    private Status describe(UUID actor, Document doc) {
        Review current = reviews.latest(doc.id());
        var d = current.decision();
        var verdict = d == null ? null : new Decision(current.revision(), d.evidenceOk(), d.imageOk(),
                d.level(), d.issuer(), d.validUntil(), d.feedback());
        return new Status(current.revision(), current.state().name(), actor.equals(doc.ownerId()),
                current.state() == State.PENDING && access.canApprove(actor, doc.ownerId()), verdict);
    }

    @Override public Status status(UUID actor, UUID id) {
        return describe(actor, readable(actor, id, false));
    }

    private void checkPage(Document doc, int page) {
        if (page < 1 || page > doc.pages())
            throw DomainException.invalid("INVALID_PAGE", "Số trang không hợp lệ.");
    }

    private byte[] original(Document doc) {
        return protection.open(doc.id(), doc.ownerId(), doc.mediaType(), documents.file(doc.id()));
    }

    @Override public Hints suggest(UUID actor, UUID id, int page) {
        var doc = readable(actor, id, true);
        checkPage(doc, page);
        documents.audit(actor, id, Document.Action.PREVIEW, true);
        var hints = redactor.suggest(inspector.render(doc.mediaType(), original(doc), page));
        return new Hints(hints.ocrAvailable(), hints.boxes().stream()
                .map(b -> new Box(b.x(), b.y(), b.right(), b.bottom())).toList());
    }

    static String pageContext(UUID doc, int number) {
        return "redacted/" + doc + "/" + number + "/image/png";
    }

    private void checkDraft(UUID id, int revision) {
        reviews.latest(id).expect(revision, State.NEW, State.DRAFT, State.RETURNED);
        if (revision >= MAX_VERSIONS)
            throw DomainException.conflict("TOO_MANY_VERSIONS", "Mỗi chứng chỉ chỉ lưu được 20 bản che. Hãy tải chứng chỉ lên lại.");
    }

    @Override public Status prepare(UUID actor, UUID id, Draft draft) {
        return save(actor, id, draft.revision(), mask(actor, id, draft));
    }

    /** Dựng và che từng trang mất nhiều giây nên chạy trước khi khóa hồ sơ và mở giao dịch. */
    public List<byte[]> mask(UUID actor, UUID id, Draft draft) {
        Document doc = readable(actor, id, true);
        if (draft.pages() == null || draft.pages().size() != doc.pages() ||
                draft.pages().stream().anyMatch(p -> p == null || p.size() > 128 || p.stream().anyMatch(Objects::isNull)))
            throw DomainException.invalid("INVALID_PAGES", "Cần đủ các trang, tối đa 128 vùng che mỗi trang.");
        checkDraft(id, draft.revision());
        var images = inspector.render(doc.mediaType(), original(doc), 1, doc.pages());
        var pages = new ArrayList<byte[]>();
        for (int i = 0; i < images.size(); i++) {
            var boxes = draft.pages().get(i).stream()
                    .map(b -> new Review.Box(b.x(), b.y(), b.right(), b.bottom())).toList();
            pages.add(redactor.mask(images.get(i), boxes));
        }
        return pages;
    }

    public Status save(UUID actor, UUID id, int revision, List<byte[]> pages) {
        Document doc = readable(actor, id, true);
        reviews.lock(id);
        checkDraft(id, revision);
        UUID version = UUID.randomUUID();
        reviews.create(id, version, revision + 1);
        for (int page = 1; page <= pages.size(); page++) {
            reviews.storePage(version, page, protection.seal(version, actor, pageContext(id, page), pages.get(page - 1)));
        }
        documents.audit(actor, id, Document.Action.PREVIEW, true);
        return describe(actor, doc);
    }

    @Override public byte[] page(UUID actor, UUID id, int revision, int page, boolean originalPage) {
        var doc = readable(actor, id, false);
        checkPage(doc, page);
        var review = reviews.latest(id);
        review.expect(revision, State.DRAFT, State.PENDING, State.APPROVED, State.RETURNED);
        if (review.state() == State.DRAFT && !doc.ownerId().equals(actor))
            throw DomainException.forbidden("DRAFT_PRIVATE", "Bản nháp chỉ dành cho chủ tài liệu.");
        byte[] bytes = originalPage
                ? inspector.render(doc.mediaType(), original(doc), page)
                : protection.open(review.version(), doc.ownerId(), pageContext(id, page), reviews.readPage(review.version(), page));
        documents.audit(actor, id, originalPage ? Document.Action.ORIGINAL : Document.Action.PREVIEW, true);
        reviews.seen(review.version(), page, actor, originalPage);
        return bytes;
    }

    private void requireAllPages(Review review, UUID actor, Document doc, boolean compareOriginal) {
        if (reviews.countSeen(review.version(), actor, false) != doc.pages() ||
                (compareOriginal && reviews.countSeen(review.version(), actor, true) != doc.pages()))
            throw DomainException.invalid("UNSEEN_PAGES", "Hãy kiểm tra đầy đủ từng trang của phiên bản này.");
    }

    @Override public Status submit(UUID actor, UUID id, Confirm confirm) {
        var doc = readable(actor, id, true);
        if (!confirm.allPagesChecked())
            throw DomainException.invalid("CONFIRM_REQUIRED", "Xác nhận đã kiểm tra mọi trang trước khi gửi.");
        reviews.lock(id);
        var review = reviews.latest(id);
        review.expect(confirm.revision(), State.DRAFT);
        requireAllPages(review, actor, doc, false);
        reviews.submit(review.version());
        return describe(actor, doc);
    }

    @Override public Status decide(UUID actor, UUID id, Decision decision) {
        var doc = readable(actor, id, false);
        reviews.lock(id);
        if (!access.canApprove(actor, doc.ownerId()))
            throw DomainException.forbidden("REVIEWER_REQUIRED", "Cần quản trị viên khác chủ tài liệu.");
        var review = reviews.latest(id);
        review.expect(decision.revision(), State.PENDING);
        var verdict = new Review.Decision(decision.evidenceOk(), decision.imageOk(),
                decision.level(), decision.issuer(), decision.validUntil(), decision.feedback());
        verdict.validate(LocalDate.now(clock));
        requireAllPages(review, actor, doc, true);
        reviews.decide(review.version(), actor, verdict);
        return describe(actor, doc);
    }
}
