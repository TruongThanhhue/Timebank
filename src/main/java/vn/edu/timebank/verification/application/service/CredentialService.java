package vn.edu.timebank.verification.application.service;

import java.util.UUID;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.verification.application.port.in.CredentialUseCase;
import vn.edu.timebank.verification.application.port.out.DocumentAccess;
import vn.edu.timebank.verification.application.port.out.DocumentInspector;
import vn.edu.timebank.verification.application.port.out.DocumentRepository;
import vn.edu.timebank.verification.application.port.out.FileProtection;
import vn.edu.timebank.verification.domain.Document;
import vn.edu.timebank.verification.domain.Document.Action;

public class CredentialService implements CredentialUseCase {
    private static final int MAX_PER_DAY = 20;
    private final DocumentRepository documents;
    private final DocumentAccess access;
    private final FileProtection protection;
    private final DocumentInspector inspector;

    public CredentialService(DocumentRepository documents, DocumentAccess access, FileProtection protection,
                             DocumentInspector inspector) {
        this.documents = documents;
        this.access = access;
        this.protection = protection;
        this.inspector = inspector;
    }

    @Override public Item upload(UUID actor, Upload upload) {
        return save(actor, upload, check(actor, upload));
    }

    private void checkQuota(UUID actor) {
        if (documents.lockAndCountRecentUploads(actor) >= MAX_PER_DAY) {
            throw DomainException.tooManyAttempts("TOO_MANY_UPLOADS", "Mỗi ngày chỉ lưu được 20 chứng chỉ. Hãy thử lại vào ngày mai.");
        }
    }

    /** Quét virus và đọc tệp có thể mất nhiều giây nên chạy trước khi mở giao dịch. Trả về số trang. */
    public int check(UUID actor, Upload upload) {
        checkQuota(actor);
        Document.checkedTitle(upload.title());
        if (upload.level() < 1 || upload.level() > 3) {
            throw DomainException.invalid("INVALID_LEVEL", "Chọn cấp chứng thực từ 1 đến 3.");
        }
        if (upload.skillCode() == null || !documents.hasSkill(upload.skillCode())) {
            throw DomainException.invalid("INVALID_SKILL", "Hãy chọn kỹ năng trong danh mục.");
        }
        return inspector.validate(upload.mediaType(), upload.bytes());
    }

    public Item save(UUID actor, Upload upload, int pages) {
        checkQuota(actor); // kiểm tra lại khi đang giữ khóa, để nhiều tệp gửi cùng lúc không vượt hạn mức
        UUID id = UUID.randomUUID();
        var sealed = protection.seal(id, actor, upload.mediaType(), upload.bytes());
        documents.insert(id, actor, Document.checkedTitle(upload.title()), upload.skillCode(), upload.level(), upload.mediaType(),
                upload.bytes().length, pages, sealed);
        documents.audit(actor, id, Action.UPLOAD, true);
        return item(documents.find(id));
    }

    @Override public Page list(UUID actor, boolean admin, int page, int size) {
        if (admin && !access.isAdmin(actor)) {
            throw DomainException.forbidden("ADMIN_REQUIRED", "Chỉ quản trị viên được xem danh sách này.");
        }
        if (page < 0 || size < 1 || size > 50 || page > Integer.MAX_VALUE / size) {
            throw DomainException.invalid("INVALID_PAGING", "Trang bắt đầu từ 0 và có từ 1 đến 50 mục.");
        }
        var rows = documents.list(admin ? null : actor, page * size, size + 1);
        documents.audit(actor, null, admin ? Action.ADMIN_LIST : Action.MY_LIST, true);
        return new Page(rows.stream().limit(size).map(CredentialService::item).toList(), rows.size() > size);
    }

    @Override public Item detail(UUID actor, UUID id) {
        Document doc = requireAccess(actor, id, Action.DETAIL);
        documents.audit(actor, id, Action.DETAIL, true);
        return item(doc);
    }

    @Override public Content original(UUID actor, UUID id) {
        Document doc = requireAccess(actor, id, Action.ORIGINAL);
        byte[] data = decrypt(doc);
        documents.audit(actor, id, Action.ORIGINAL, true);
        return new Content(doc.mediaType(), data);
    }

    @Override public Content preview(UUID actor, UUID id, int page) {
        Document doc = requireAccess(actor, id, Action.PREVIEW);
        if (page < 1 || page > doc.pages()) {
            throw DomainException.invalid("INVALID_PAGE", "Trang nằm ngoài tài liệu.");
        }
        var data = inspector.render(doc.mediaType(), decrypt(doc), page);
        documents.audit(actor, id, Action.PREVIEW, true);
        return new Content("image/png", data);
    }

    @Override public byte[] previewUpload(Upload upload) {
        inspector.validate(upload.mediaType(), upload.bytes());
        return inspector.render(upload.mediaType(), upload.bytes(), 1);
    }

    private byte[] decrypt(Document doc) {
        return protection.open(doc.id(), doc.ownerId(), doc.mediaType(), documents.file(doc.id()));
    }

    private Document requireAccess(UUID actor, UUID id, Action action) {
        Document doc = documents.find(id);
        if (doc != null && access.canRead(actor, doc.ownerId())) return doc;
        if (doc != null) documents.audit(actor, id, action, false);
        throw DomainException.notFound("DOCUMENT_NOT_FOUND", "Không tìm thấy chứng chỉ.");
    }

    private static Item item(Document d) {
        return new Item(d.id(), d.ownerId(), d.ownerName(), d.title(), d.skillCode(), d.skillName(), d.level(),
                d.status(), d.mediaType(), d.byteCount(), d.pages(), d.createdAt(), d.reviewState());
    }
}
