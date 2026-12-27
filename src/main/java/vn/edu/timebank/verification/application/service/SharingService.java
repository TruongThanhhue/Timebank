package vn.edu.timebank.verification.application.service;

import java.time.Clock;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.verification.application.port.in.CredentialSharing;
import vn.edu.timebank.verification.application.port.out.*;
import vn.edu.timebank.verification.application.port.out.SharingRepository.Candidate;
import vn.edu.timebank.verification.domain.Document;
import vn.edu.timebank.verification.domain.ProfileConsent;
import vn.edu.timebank.verification.domain.Proof;
import vn.edu.timebank.verification.domain.Review;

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
        return DomainException.notFound("SHARE_NOT_FOUND","Không tìm thấy ảnh đang được chia sẻ.");
    }

    private static DomainException stale() {
        return DomainException.conflict("STALE_SHARE","Trạng thái đã thay đổi. Vui lòng mở lại chứng chỉ.");
    }

    private ProfileConsent owned(UUID actor, UUID document, boolean writing) {
        var doc = documents.find(document);
        boolean owner = doc!=null && actor.equals(doc.ownerId());
        if (doc!=null && !owner) documents.audit(actor,document,Document.Action.DETAIL,false);
        if (!owner) throw hidden();
        shares.lockOwner(actor,writing);
        return shares.latest(document);
    }

    private static Setting describe(ProfileConsent row) {
        return row==null ? new Setting(0,false,0) : new Setting(row.change(),row.enabled(),row.sequence());
    }

    @Override public Setting setting(UUID actor, UUID document) {
        return describe(owned(actor,document,false));
    }

    @Override public Setting publish(UUID actor, UUID document, Publish command) {
        var prior = owned(actor,document,true);
        if (command.expectedChange()!=describe(prior).change()) throw stale();
        var latest = verified();
        var review = reviews.latest(document);
        review.expect(command.revision(),Review.State.APPROVED);
        var event = latest.get(review.version());
        var next = new ProfileConsent(document,actor,review.version(),command.credentialId(),
                command.expectedSequence(),command.expectedChange()+1,true);
        if (command.credentialId()==null || !next.permits(event,clock.instant())) throw stale();
        if (prior!=null && prior.permits(event,clock.instant())) return describe(prior);
        shares.append(next);
        return describe(next);
    }

    @Override public Setting withdraw(UUID actor, UUID document) {
        var prior = owned(actor,document,true);
        if (prior==null || !prior.enabled()) return describe(prior);
        var next = prior.withdraw();
        shares.append(next);
        return describe(next);
    }

    /**
     * Kiểm tra chữ ký xong mới khóa. Khóa trước rồi chờ kết nối ký sẽ chặn chính lượt ký đang giữ kết nối đó.
     * Chứng thực đổi ở giữa hai bước vẫn an toàn: SQL chỉ trả về bản đồng ý khớp sự kiện mới nhất.
     */
    private Map<UUID,Proof.Signed> verified() {
        var latest = proofs.latest();
        shares.lockProofs();
        return latest;
    }

    private Proof.Signed permitted(Candidate candidate, Map<UUID,Proof.Signed> latest) {
        var consent = candidate.consent();
        var event = latest.get(consent.version());
        if (!consent.permits(event,clock.instant())) throw hidden();
        return event;
    }

    private Card card(Candidate candidate, Map<UUID,Proof.Signed> latest) {
        var source = permitted(candidate,latest).entry().source();
        return new Card(candidate.share(),source.skill(),candidate.skillName(),source.level(),source.issuer(),
                source.expires().atZone(VIETNAM).toLocalDate().minusDays(1),candidate.pages());
    }

    @Override public Page list(UUID owner, int page) {
        if (page<0 || page>Integer.MAX_VALUE/SIZE)
            throw DomainException.invalid("INVALID_PAGE","Trang không hợp lệ.");
        shares.lockOwner(owner,false);
        if (shares.find(owner,null,page*SIZE,1).isEmpty()) return new Page(List.of(),false);
        var latest = verified();
        var candidates = shares.find(owner,null,page*SIZE,SIZE+1);
        return new Page(candidates.stream().limit(SIZE).map(c -> card(c,latest)).toList(),candidates.size()>SIZE);
    }

    @Override public byte[] image(UUID viewer, UUID owner, UUID share, int page) {
        shares.lockOwner(owner,false);
        var latest = verified();
        var candidate = shares.find(owner,share,0,1).stream().findFirst().orElseThrow(SharingService::hidden);
        if (page<1 || page>candidate.pages()) throw hidden();
        var consent = candidate.consent();
        permitted(candidate,latest);
        var bytes = protection.open(consent.version(),owner,ReviewService.pageContext(consent.document(),page),
                reviews.readPage(consent.version(),page));
        documents.audit(viewer,consent.document(),Document.Action.PREVIEW,true);
        return bytes;
    }
}
