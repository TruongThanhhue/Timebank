package vn.edu.timebank.verification.application.service;

import java.time.Clock;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.verification.application.port.in.CredentialSharing;
import vn.edu.timebank.verification.application.port.out.*;
import vn.edu.timebank.verification.application.port.out.SharingRepository.Shared;
import vn.edu.timebank.verification.domain.Document;
import vn.edu.timebank.verification.domain.Proof;

/** Người khác chỉ thấy chứng chỉ công khai. Ảnh đã che chỉ hiện khi chứng thực còn hiệu lực, bản gốc không bao giờ hiện. */
public final class SharingService implements CredentialSharing {
    private static final int SIZE = 8;
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private final SharingRepository shares;
    private final DocumentRepository documents;
    private final ReviewRepository reviews;
    private final FileProtection protection;
    private final VerifiedProofs proofs;
    private final Clock clock;

    public SharingService(SharingRepository shares, DocumentRepository documents, ReviewRepository reviews,
                          FileProtection protection, VerifiedProofs proofs, Clock clock) {
        this.shares = shares;
        this.documents = documents;
        this.reviews = reviews;
        this.protection = protection;
        this.proofs = proofs;
        this.clock = clock;
    }

    private static DomainException hidden() {
        return DomainException.notFound("SHARE_NOT_FOUND","Không tìm thấy chứng chỉ đang công khai.");
    }

    @Override public void setPublic(UUID actor, UUID document, boolean visible) {
        var doc = documents.find(document);
        boolean owner = doc!=null && actor.equals(doc.ownerId());
        if (doc!=null && !owner) documents.audit(actor,document,Document.Action.DETAIL,false);
        if (!owner) throw hidden();
        shares.setPublic(document,visible);
    }

    @Override public Page list(UUID owner, int page) {
        if (page<0 || page>Integer.MAX_VALUE/SIZE)
            throw DomainException.invalid("INVALID_PAGE","Trang không hợp lệ.");
        var found = shares.find(owner,null,page*SIZE,SIZE+1);
        // Chỉ kiểm tra chuỗi chữ ký khi có bản đã duyệt.
        Map<UUID,Proof.Signed> latest = found.stream().anyMatch(s -> s.version()!=null) ? proofs.latest() : Map.of();
        return new Page(found.stream().limit(SIZE).map(s -> card(s,active(s,latest))).toList(),found.size()>SIZE);
    }

    /** Chứng thực còn hiệu lực của đúng bản che đang có, hoặc null. */
    private Proof.Signed active(Shared s, Map<UUID,Proof.Signed> latest) {
        var event = s.version()==null ? null : latest.get(s.version());
        return event!=null && event.state(clock.instant())==Proof.State.ACTIVE ? event : null;
    }

    private static Card card(Shared s, Proof.Signed event) {
        if (event==null) return new Card(s.document(),s.title(),s.skillCode(),s.skillName(),null,null,null,0);
        var source = event.entry().source();
        return new Card(s.document(),s.title(),s.skillCode(),s.skillName(),source.level(),source.issuer(),
                source.expires().atZone(VIETNAM).toLocalDate().minusDays(1),s.pages());
    }

    @Override public byte[] image(UUID viewer, UUID owner, UUID document, int page) {
        var shared = shares.find(owner,document,0,1).stream().findFirst().orElseThrow(SharingService::hidden);
        if (active(shared,proofs.latest())==null || page<1 || page>shared.pages()) throw hidden();
        var bytes = protection.open(shared.version(),owner,ReviewService.pageContext(document,page),
                reviews.readPage(shared.version(),page));
        documents.audit(viewer,document,Document.Action.PREVIEW,true);
        return bytes;
    }
}
