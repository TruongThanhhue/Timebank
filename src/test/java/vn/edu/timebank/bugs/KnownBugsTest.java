package vn.edu.timebank.bugs;

import java.io.ByteArrayOutputStream;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import org.apache.pdfbox.cos.COSArray;
import org.apache.pdfbox.cos.COSDictionary;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import vn.edu.timebank.identity.application.service.AccountService;
import vn.edu.timebank.identity.application.service.AdminAccountService;
import vn.edu.timebank.identity.application.service.AuthService;
import vn.edu.timebank.identity.domain.Member;
import vn.edu.timebank.identity.domain.Profile;
import vn.edu.timebank.identity.domain.Role;
import vn.edu.timebank.job.domain.Job;
import vn.edu.timebank.scheduling.application.port.in.SchedulingUseCase.Invitation;
import vn.edu.timebank.scheduling.application.port.out.ActiveMembers;
import vn.edu.timebank.scheduling.application.port.out.ScheduleStore;
import vn.edu.timebank.scheduling.application.service.SchedulingService;
import vn.edu.timebank.scheduling.domain.TimeRange;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.shared.domain.WorkMode;
import vn.edu.timebank.support.AuthFakes;
import vn.edu.timebank.support.InMemoryMembers;
import vn.edu.timebank.support.MutableClock;
import vn.edu.timebank.verification.adapter.out.files.CertificateInspector;
import vn.edu.timebank.verification.adapter.out.files.LocalFileScanner;
import vn.edu.timebank.verification.application.port.out.DocumentAccess;
import vn.edu.timebank.verification.application.port.out.DocumentRepository;
import vn.edu.timebank.verification.application.port.out.ProofLedger;
import vn.edu.timebank.verification.application.port.out.SharingRepository;
import vn.edu.timebank.verification.application.service.ProofService;
import vn.edu.timebank.verification.application.service.ReviewService;
import vn.edu.timebank.verification.application.service.SharingService;
import vn.edu.timebank.verification.domain.Document;
import vn.edu.timebank.verification.domain.Review;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Lỗi đã xác nhận nhưng CHƯA sửa. Mỗi test ghi hành vi ĐÚNG nên hiện đang đỏ, vì vậy chỉ chạy khi có
 * -Dtimebank.test.bugs=true. Sửa xong lỗi nào thì chuyển test đó sang bộ test thường.
 */
@EnabledIfSystemProperty(named = "timebank.test.bugs", matches = "true")
class KnownBugsTest {
    private static final Instant NOW = Instant.parse("2026-12-26T00:00:00Z");
    private final MutableClock clock = new MutableClock(NOW);
    private final InMemoryMembers members = new InMemoryMembers();
    private final AuthFakes.Tokens tokens = new AuthFakes.Tokens();
    private final AuthFakes.Mail mail = new AuthFakes.Mail();
    private final AuthService auth = new AuthService(members, members, new AuthFakes.Profiles(), new AuthFakes.Hasher(),
            tokens, mail, new AuthFakes.Sessions(), clock);
    private String verifyToken;
    private final AccountService accounts = new AccountService(members, members, tokens, (email, token) -> verifyToken = token, clock);

    private static void rejected(Executable call) { assertThrows(DomainException.class, call); }

    /** B01. Một ngày hết hạn cực lớn làm mọi lần kiểm tra chứng thực của toàn hệ thống lỗi 500 (V13 cộng thêm một ngày). */
    @ParameterizedTest @ValueSource(strings = {"+294276-12-31", "+5874897-12-31", "+999999999-12-31"})
    void b01_reviewDecision_withUnstorableExpiry_isRejected(String date) {
        var decision = new Review.Decision(true, true, "Demo", LocalDate.parse(date), "");
        rejected(() -> decision.validate(LocalDate.of(2026, 12, 26)));
    }

    /** B04. Người lạ chỉ cần biết email là làm chết liên kết xác minh của chủ tài khoản. */
    @Test void b04_forgotPassword_byAnyone_keepsTheVerificationLinkAlive() {
        var id = auth.register("a@example.com", "matkhau123");
        accounts.sendVerification(id);
        clock.advance(Duration.ofSeconds(61));
        auth.requestReset("a@example.com");
        assertDoesNotThrow(() -> accounts.verify(verifyToken));
    }

    /** B05. API trả 202 nhưng không có thư nào được gửi, vì dùng chung thời gian chờ với thư xác minh. */
    @Test void b05_forgotPassword_rightAfterVerificationMail_stillSendsMail() {
        var id = auth.register("a@example.com", "matkhau123");
        accounts.sendVerification(id);
        auth.requestReset("a@example.com");
        assertEquals(1, mail.sent.size());
    }

    /** B06. page * size tràn số nguyên thành OFFSET âm, API trả 500. */
    @Test void b06_adminList_withHugePage_isInvalidPaging() {
        var admin = Member.register(UUID.randomUUID(), "admin@example.com", "h", NOW);
        members.insert(admin);
        members.setRoleLikeAdminScript(admin.id(), Role.ADMIN);
        rejected(() -> new AdminAccountService(members, clock).list(admin.id(), 21_474_837, 100));
    }

    /** B07. Tên chỉ gồm ký tự vô hình, hoặc ký tự đảo chiều chữ để giả tên người khác. */
    @ParameterizedTest @ValueSource(strings = {"\u200b\u200b", "\u3164\u3164", "\ufeff\ufeff", "\u2060\u2060", "nimdA\u202e"})
    void b07_names_withInvisibleOrBidiCharacters_areRejected(String text) {
        var profile = new Profile(UUID.randomUUID(), "A", "", WorkMode.EITHER, null, false, NOW);
        assertAll(() -> rejected(() -> profile.update(text, "", "EITHER", NOW)),
                () -> rejected(() -> new Job.Terms(text, "Mô tả", "java", WorkMode.ONLINE, 0, 1, 1, NOW)),
                () -> rejected(() -> Document.checkedTitle(text)));
    }

    /** B08. F04 đếm đơn vị UTF-16 nên 81 emoji bị tính là 162 ký tự. F12 đếm đúng. */
    @Test void b08_bookingTitle_with81Emoji_isWithin160Characters() {
        var store = mock(ScheduleStore.class);
        var active = mock(ActiveMembers.class);
        when(active.isActive(any())).thenReturn(true);
        when(active.offers(any(), any())).thenReturn(true);
        Instant start = NOW.plusSeconds(3600), end = start.plusSeconds(3600);
        when(store.commonFree(any(), any(), any(), any())).thenReturn(List.of(new TimeRange(start, end)));
        var service = new SchedulingService(store, active, Clock.fixed(NOW, clock.getZone()));
        assertDoesNotThrow(() -> service.propose(UUID.randomUUID(),
                new Invitation(UUID.randomUUID(), "😀".repeat(81), "java", "ONLINE", "", start, end)));
    }

    private static COSDictionary dict(Object... pairs) {
        var result = new COSDictionary();
        for (int i = 0; i < pairs.length; i += 2) {
            var key = COSName.getPDFName((String) pairs[i]);
            if (pairs[i + 1] instanceof String text) {
                if (text.startsWith("/")) result.setName(key, text.substring(1)); else result.setString(key, text);
            } else result.setItem(key, (org.apache.pdfbox.cos.COSBase) pairs[i + 1]);
        }
        return result;
    }

    private static byte[] pdf(Consumer<PDDocument> change) throws Exception {
        try (var doc = new PDDocument(); var out = new ByteArrayOutputStream()) {
            doc.addPage(new PDPage());
            change.accept(doc);
            doc.save(out);
            return out.toByteArray();
        }
    }

    enum ActiveContent {
        PAGE_OPEN_JAVASCRIPT(doc -> doc.getPage(0).getCOSObject().setItem(COSName.AA,
                dict("O", dict("S", "/JavaScript", "JS", "app.alert(1)")))),
        LINK_LAUNCHES_PROGRAM(doc -> annotate(doc, dict("Subtype", "/Link", "A", dict("S", "/Launch", "F", "cmd.exe")))),
        LINK_JAVASCRIPT(doc -> annotate(doc, dict("Subtype", "/Link", "A", dict("S", "/JavaScript", "JS", "app.alert(1)")))),
        ATTACHED_FILE(doc -> annotate(doc, dict("Subtype", "/FileAttachment", "FS", dict("Type", "/Filespec", "F", "a.exe",
                "EF", dict("F", new PDStream(doc).getCOSObject()))))),
        XFA_FORM(doc -> doc.getDocumentCatalog().getCOSObject().setItem(COSName.ACRO_FORM, dict("Fields", new COSArray(), "XFA", "x")));

        private final Consumer<PDDocument> change;
        ActiveContent(Consumer<PDDocument> change) { this.change = change; }

        private static void annotate(PDDocument doc, COSDictionary annotation) {
            var rect = new COSArray();
            for (int n : new int[]{0, 0, 200, 200}) rect.add(org.apache.pdfbox.cos.COSInteger.get(n));
            annotation.setItem(COSName.RECT, rect);
            annotation.setItem(COSName.TYPE, COSName.ANNOT);
            var list = new COSArray();
            list.add(annotation);
            doc.getPage(0).getCOSObject().setItem(COSName.ANNOTS, list);
        }
    }

    private static CertificateInspector inspector() { return new CertificateInspector(new LocalFileScanner(0, true, "127.0.0.1")); }

    /** R01. Bộ lọc chỉ nhìn catalog, nội dung chạy được ở trang, chú thích và biểu mẫu vẫn lọt tới máy ADMIN. */
    @ParameterizedTest @EnumSource(ActiveContent.class)
    void r01_upload_pdfWithActiveContent_isRejected(ActiveContent sample) throws Exception {
        byte[] data = pdf(sample.change);
        rejected(() -> inspector().validate("application/pdf", data));
    }

    /** R02. Tệp vài KB buộc máy chủ vẽ hàng chục nghìn hình phủ kín trang, không có giới hạn thời gian. */
    @Test void r02_renderPdf_withThirtyThousandShapes_stopsWithinTwoSeconds() throws Exception {
        byte[] data = pdf(doc -> {
            try {
                var stream = new PDStream(doc);
                try (var out = stream.createOutputStream(COSName.FLATE_DECODE)) {
                    out.write("0 0 600 700 re f\n".repeat(30_000).getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                }
                doc.getPage(0).setContents(stream);
            } catch (java.io.IOException ex) { throw new java.io.UncheckedIOException(ex); }
        });
        assertTrue(data.length < 50_000, "Tệp thử phải nhỏ: " + data.length);
        long started = System.nanoTime();
        try { inspector().render("application/pdf", data, 1); } catch (DomainException limited) { /* từ chối cũng là đúng */ }
        long millis = (System.nanoTime() - started) / 1_000_000;
        assertTrue(millis < 2000, "Dựng một trang mất " + millis + " ms, tệp " + data.length + " byte");
    }

    /** R07. docs/credential-upload.md yêu cầu ghi cả lần bị từ chối, nhưng ba dịch vụ này trả 404 mà không ghi. */
    @Test void r07_deniedReviewProofAndSharing_areWrittenToTheAuditLog() {
        UUID stranger = UUID.randomUUID(), id = UUID.randomUUID();
        var documents = mock(DocumentRepository.class);
        when(documents.find(id)).thenReturn(new Document(id, UUID.randomUUID(), "A", "Bằng", "java", "Java", 2, "PRIVATE",
                "application/pdf", 1, 1, NOW, "NEW"));
        var access = mock(DocumentAccess.class); // canRead trả false
        var review = new ReviewService(documents, access, null, null, null, null, clock);
        var proof = new ProofService(mock(ProofLedger.class), null, null, documents, access, clock);
        var sharing = new SharingService(mock(SharingRepository.class), documents, null, null, null, null, null, clock);
        assertAll(List.<Runnable>of(() -> review.status(stranger, id), () -> proof.check(stranger, id), () -> sharing.setting(stranger, id))
                .stream().map(call -> (Executable) () -> {
                    clearInvocations(documents);
                    rejected(call::run);
                    verify(documents).audit(eq(stranger), eq(id), any(), eq(false));
                }));
    }
}
