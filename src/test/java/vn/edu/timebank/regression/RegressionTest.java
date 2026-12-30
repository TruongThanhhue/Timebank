package vn.edu.timebank.regression;

import java.io.ByteArrayOutputStream;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.zip.DeflaterOutputStream;
import org.apache.pdfbox.cos.COSArray;
import org.apache.pdfbox.cos.COSDictionary;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.timebank.assistant.application.service.AssistantService;
import vn.edu.timebank.assistant.application.port.out.*;
import vn.edu.timebank.assistant.domain.Speller;
import vn.edu.timebank.community.infrastructure.JdbcRuling;
import vn.edu.timebank.identity.application.port.out.PasswordHasher;
import vn.edu.timebank.identity.application.service.AccountService;
import vn.edu.timebank.identity.application.service.AdminAccountService;
import vn.edu.timebank.identity.application.service.AuthService;
import vn.edu.timebank.identity.domain.Member;
import vn.edu.timebank.identity.domain.Profile;
import vn.edu.timebank.identity.domain.Role;
import vn.edu.timebank.identity.infrastructure.TransactionalAccount;
import vn.edu.timebank.identity.infrastructure.TransactionalAuth;
import vn.edu.timebank.job.application.port.in.JobUseCase;
import vn.edu.timebank.job.application.port.out.JobMembers;
import vn.edu.timebank.job.application.port.out.JobStore;
import vn.edu.timebank.job.application.service.JobService;
import vn.edu.timebank.job.domain.Job;
import vn.edu.timebank.job.domain.Submission;
import vn.edu.timebank.reward.adapter.out.jdbc.JdbcRewardRepository;
import vn.edu.timebank.scheduling.application.port.in.SchedulingUseCase.Invitation;
import vn.edu.timebank.scheduling.application.port.out.ActiveMembers;
import vn.edu.timebank.scheduling.application.port.out.ScheduleStore;
import vn.edu.timebank.scheduling.application.service.SchedulingService;
import vn.edu.timebank.scheduling.domain.Booking;
import vn.edu.timebank.scheduling.domain.TimeRange;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.shared.domain.SkillCode;
import vn.edu.timebank.shared.domain.VisibleText;
import vn.edu.timebank.shared.domain.WorkMode;
import vn.edu.timebank.support.AuthFakes;
import vn.edu.timebank.support.InMemoryMembers;
import vn.edu.timebank.support.MutableClock;
import vn.edu.timebank.verification.adapter.out.files.CertificateInspector;
import vn.edu.timebank.verification.adapter.out.files.LocalFileScanner;
import vn.edu.timebank.verification.application.port.in.ReviewUseCase;
import vn.edu.timebank.verification.application.port.out.DocumentAccess;
import vn.edu.timebank.verification.application.port.out.DocumentInspector;
import vn.edu.timebank.verification.application.port.out.DocumentRepository;
import vn.edu.timebank.verification.application.port.out.ProofLedger;
import vn.edu.timebank.verification.application.port.out.ReviewRepository;
import vn.edu.timebank.verification.application.port.out.SharingRepository;
import vn.edu.timebank.verification.application.service.ProofService;
import vn.edu.timebank.verification.application.service.ReviewService;
import vn.edu.timebank.verification.application.service.SharingService;
import vn.edu.timebank.verification.domain.Document;
import vn.edu.timebank.verification.domain.Review;

import static java.nio.charset.StandardCharsets.US_ASCII;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Lỗi đã sửa theo báo cáo kiểm thử ngày 26/12/2026. Mã B.., R.. trùng với báo cáo. Đỏ nghĩa là lỗi cũ quay lại. */
class RegressionTest {
    private static final Instant NOW = Instant.parse("2026-12-26T00:00:00Z");
    private final MutableClock clock = new MutableClock(NOW);
    private final InMemoryMembers members = new InMemoryMembers();
    private final AuthFakes.Tokens tokens = new AuthFakes.Tokens();
    private final AuthFakes.Mail mail = new AuthFakes.Mail();
    private final AuthService auth = new AuthService(members, members, new AuthFakes.Profiles(), new AuthFakes.Hasher(),
            tokens, mail, new AuthFakes.Sessions(), clock);
    private String verifyToken;
    private final AccountService accounts = new AccountService(members, members, tokens, (email, token) -> verifyToken = token, new AuthFakes.Hasher(), clock);

    private static void rejected(Executable call) { assertThrows(DomainException.class, call); }

    /** B01. Một ngày hết hạn cực lớn làm mọi lần kiểm tra chứng thực của toàn hệ thống lỗi 500 (V13 cộng thêm một ngày). */
    @ParameterizedTest @ValueSource(strings = {"+294276-12-31", "+5874897-12-31", "+999999999-12-31"})
    void b01_reviewDecision_withUnstorableExpiry_isRejected(String date) {
        var decision = new Review.Decision(true, true, 1, "Demo", LocalDate.parse(date), "");
        rejected(() -> decision.validate(LocalDate.of(2026, 12, 26)));
    }

    /** B03. Tài khoản bị quản trị viên khóa thì đơn vẫn chờ xét, nhưng không chọn được nữa. */
    @Test void b03_accept_applicantWithDisabledAccount_isRefused() {
        UUID owner = UUID.randomUUID(), worker = UUID.randomUUID(), id = UUID.randomUUID();
        var terms = new Job.Terms("A", "B", "java", WorkMode.ONLINE, 0, 1, 1, NOW.plusSeconds(60), null);
        var job = new Job(id, owner, "A", terms, "Java", Job.State.FULL, 1, 1, 0, null, null);
        var store = mock(JobStore.class);
        when(store.find(id, owner)).thenReturn(Optional.of(job));
        when(store.submission(id)).thenReturn(Optional.of(
                new Submission(id, id, "A", worker, "B", "", Submission.Status.SUBMITTED, NOW, true)));
        var people = mock(JobMembers.class);
        when(people.active(owner)).thenReturn(true);
        assertEquals("WORKER_INACTIVE", assertThrows(DomainException.class, () -> new JobService(store, people, null, anyone -> 100, clock)
                .decide(owner, id, JobUseCase.Decision.ACCEPT)).code());
        verify(store, never()).updateStatus(any(), any(), any());
    }

    /** B04. Trước đây người lạ chỉ cần biết email là làm chết liên kết xác minh của chủ tài khoản. */
    @Test void b04_forgotPassword_byAnyone_keepsTheVerificationLinkAlive() {
        var id = auth.register("a@example.com", "matkhau123");
        accounts.sendVerification(id);
        clock.advance(Duration.ofSeconds(61));
        auth.requestReset("a@example.com");
        assertDoesNotThrow(() -> accounts.verifyOtp("a@example.com", verifyToken));
    }

    /** B05. Trước đây API trả 202 nhưng không gửi thư, vì dùng chung thời gian chờ với thư xác minh. */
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
        rejected(() -> new AdminAccountService(members).list(admin.id(), 21_474_837, 100));
    }

    /** B07. Tên chỉ gồm ký tự vô hình, hoặc ký tự đảo chiều chữ để giả tên người khác. */
    @ParameterizedTest @ValueSource(strings = {"\u200b\u200b", "\u3164\u3164", "\ufeff\ufeff", "\u2060\u2060", "nimdA\u202e"})
    void b07_names_withInvisibleOrBidiCharacters_areRejected(String text) {
        var profile = new Profile(UUID.randomUUID(), "A", "", WorkMode.EITHER, null, false, NOW);
        assertAll(() -> rejected(() -> profile.update(text, "", "EITHER", NOW)),
                () -> rejected(() -> post(text, "Mô tả")),
                () -> rejected(() -> post("Tiêu đề", text)),
                () -> rejected(() -> Document.checkedTitle(text)));
    }

    private static void post(String title, String description) {
        var people = mock(JobMembers.class);
        when(people.active(any())).thenReturn(true);
        when(people.knownSkill(any())).thenReturn(true);
        new JobService(mock(JobStore.class), people, null, anyone -> 100, Clock.fixed(NOW, java.time.ZoneOffset.UTC)).post(UUID.randomUUID(),
                new JobUseCase.Post(title, description, "java", WorkMode.ONLINE, 0, 1, 1, NOW.plusSeconds(60), null, null));
    }

    /** Tên tiếng Việt, tiếng Nhật và emoji ghép vẫn dùng được. */
    @ParameterizedTest @ValueSource(strings = {"Nguyễn Văn Đức", "山田 太郎", "👨‍👩‍👧 Lan", "C++ & C#"})
    void b07_normalNames_areStillAccepted(String text) {
        assertTrue(VisibleText.ok(text));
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
        VIDEO_JAVASCRIPT(doc -> annotate(doc, dict("Subtype", "/Screen", "A", dict("S", "/Rendition", "JS", "app.alert(1)")))),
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

    /** Liên kết web trong chứng chỉ là bình thường, không được chặn nhầm. */
    @Test void r01_upload_pdfWithWebLink_isAccepted() throws Exception {
        byte[] data = pdf(doc -> ActiveContent.annotate(doc, dict("Subtype", "/Link", "A", dict("S", "/URI", "URI", "https://example.com"))));
        assertEquals(1, inspector().validate("application/pdf", data));
    }

    /** Tệp vài KB vẽ rất nhiều hình phủ kín trang. */
    static byte[] heavyPdf(int shapes) throws Exception {
        return pdf(doc -> {
            try {
                var stream = new PDStream(doc);
                try (var out = stream.createOutputStream(COSName.FLATE_DECODE)) {
                    out.write("0 0 600 700 re f\n".repeat(shapes).getBytes(US_ASCII));
                }
                doc.getPage(0).setContents(stream);
            } catch (java.io.IOException ex) { throw new java.io.UncheckedIOException(ex); }
        });
    }

    /** R02. Dựng ảnh dừng sau 5 giây. Trước đây tệp này chạy hơn 2 phút. */
    @Test void r02_renderPdf_withHalfAMillionShapes_stopsAtTheTimeLimit() throws Exception {
        byte[] data = heavyPdf(500_000);
        assertTrue(data.length < 50_000, "Tệp thử phải nhỏ: " + data.length);
        assertTimeoutPreemptively(Duration.ofSeconds(15), () -> assertEquals("PDF_TOO_COMPLEX",
                assertThrows(DomainException.class, () -> inspector().render("application/pdf", data, 1)).code()));
    }

    /** R02. Chờ không giới hạn thì vài trăm yêu cầu chiếm hết luồng của máy chủ. Lượt thừa bị từ chối ngay. */
    @Test void r02_renderPdf_withTooManyWaiting_rejectsTheRestAtOnce() throws Exception {
        byte[] data = heavyPdf(1_000);
        var inspector = inspector();
        var results = new ArrayList<Future<String>>();
        try (var threads = Executors.newFixedThreadPool(60)) {
            for (int i = 0; i < 60; i++) results.add(threads.submit(() -> {
                try { inspector.render("application/pdf", data, 1); return "ok"; }
                catch (DomainException e) { return e.code(); }
            }));
        }
        var codes = new ArrayList<String>();
        for (var result : results) codes.add(result.get());
        assertEquals(Set.of("ok", "RENDER_BUSY"), Set.copyOf(codes));
        assertTrue(Collections.frequency(codes, "ok") >= 22, codes.toString());
    }

    /** PDF nhỏ có một đối tượng nén, bung ra mb MB. */
    static byte[] bombPdf(int mb) throws Exception {
        byte[] zeros = "0 ".repeat(512 * 1024).getBytes(US_ASCII);
        var packed = new ByteArrayOutputStream();
        try (var zip = new DeflaterOutputStream(packed)) {
            zip.write("5 0 [".getBytes(US_ASCII));
            for (int i = 0; i < mb; i++) zip.write(zeros);
            zip.write(']');
        }
        var pdf = new ByteArrayOutputStream();
        pdf.writeBytes("""
                %%PDF-1.5
                1 0 obj <</Type/Catalog/Pages 2 0 R>> endobj
                2 0 obj <</Type/Pages/Count 1/Kids[3 0 R]>> endobj
                3 0 obj <</Type/Page/Parent 2 0 R/MediaBox[0 0 200 200]/X 5 0 R>> endobj
                4 0 obj <</Type/ObjStm/N 1/First 4/Filter/FlateDecode/Length %d>> stream
                """.formatted(packed.size()).getBytes(US_ASCII));
        pdf.writeBytes(packed.toByteArray());
        pdf.writeBytes("\nendstream endobj\ntrailer <</Root 1 0 R>>\n%%EOF".getBytes(US_ASCII));
        return pdf.toByteArray();
    }

    /** R14. PDF 0,5 MB bung ra 500 MB từng làm hết bộ nhớ của cả ứng dụng. Giờ chỉ tiến trình đọc PDF hết bộ nhớ. */
    @Test void r14_uploadPdf_thatUnpacksTo500Mb_onlyStopsTheReader() throws Exception {
        assertEquals(1, inspector().validate("application/pdf", bombPdf(1)), "Tệp mẫu phải là PDF hợp lệ");
        byte[] data = bombPdf(500);
        assertTrue(data.length < 600_000, "Tệp thử phải nhỏ: " + data.length);
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> assertEquals("PDF_TOO_COMPLEX",
                assertThrows(DomainException.class, () -> inspector().validate("application/pdf", data)).code()));
        assertEquals(1, inspector().validate("application/pdf", pdf(doc -> {})), "Lượt sau vẫn đọc được");
    }

    /** R05. Mật khẩu phải được băm trước khi mở giao dịch, nếu không vài chục lần đăng nhập chiếm hết kết nối database.
     *  Lần sai không mở giao dịch nào. */
    @Test void r05_loginAndRegister_hashThePasswordBeforeOpeningATransaction() {
        var hasher = mock(PasswordHasher.class);
        when(hasher.encode(any())).thenReturn("h");
        var manager = mock(PlatformTransactionManager.class);
        var service = new TransactionalAuth(members, members, new AuthFakes.Profiles(), hasher, tokens, mail,
                new AuthFakes.Sessions(), clock, manager);
        service.register("a@example.com", "matkhau123");
        when(hasher.matches(any(), any())).thenReturn(false, true);
        rejected(() -> service.login("a@example.com", "saimatkhau1", "10.0.0.1"));
        assertNotNull(service.login("a@example.com", "matkhau123", "10.0.0.1"));
        var order = inOrder(hasher, manager);
        order.verify(hasher).encode("matkhau123");
        order.verify(manager).getTransaction(any());
        order.verify(manager).commit(any());
        order.verify(hasher).matches("saimatkhau1", "h");
        order.verify(hasher).matches("matkhau123", "h");
        order.verify(manager).getTransaction(any());
        order.verify(manager).commit(any());
        order.verifyNoMoreInteractions();
    }

    /** R05. Lượt thử được tính trước khi so mật khẩu, nên 40 lần cùng lúc cũng chỉ có 5 lần được so. */
    @Test void r05_fortyWrongLoginsAtOnce_onlyFiveAreChecked() throws Exception {
        auth.register("a@example.com", "matkhau123");
        var results = new ArrayList<Future<String>>();
        try (var threads = Executors.newFixedThreadPool(40)) {
            for (int i = 0; i < 40; i++) results.add(threads.submit(() ->
                    assertThrows(DomainException.class, () -> auth.login("a@example.com", "saimatkhau1", "10.0.0.1")).code()));
        }
        var codes = new ArrayList<String>();
        for (var result : results) codes.add(result.get());
        assertEquals(5, Collections.frequency(codes, "INVALID_CREDENTIALS"));
        assertEquals(35, Collections.frequency(codes, "TOO_MANY_LOGINS"));
    }

    /** S01. Mã trong thư xác minh từng đổi được mật khẩu, mã đặt lại mật khẩu từng xác minh được email. */
    @Test void s01_mailedCode_onlyWorksForItsOwnPurpose() {
        var id = auth.register("a@example.com", "matkhau123");
        accounts.sendVerification(id);
        auth.requestReset("a@example.com");
        String resetToken = mail.sent.getFirst().token();
        rejected(() -> auth.resetOtp("a@example.com", verifyToken, "matkhauMoi456"));
        rejected(() -> accounts.verifyOtp("a@example.com", resetToken));
        assertDoesNotThrow(() -> accounts.verifyOtp("a@example.com", verifyToken));
        assertDoesNotThrow(() -> auth.resetOtp("a@example.com", resetToken, "matkhauMoi456"));
    }

    /** Giao dịch không cần database, đủ để biết việc nào chạy trong, việc nào chạy sau giao dịch. */
    private static final class FakeTransactions extends AbstractPlatformTransactionManager {
        @Override protected Object doGetTransaction() { return new Object(); }
        @Override protected void doBegin(Object transaction, TransactionDefinition definition) {}
        @Override protected void doCommit(DefaultTransactionStatus status) {}
        @Override protected void doRollback(DefaultTransactionStatus status) {}
    }

    /** R09. Máy chủ thư treo thì API Quên mật khẩu vẫn trả lời ngay. Trả lời chậm là lộ email có thật. */
    @Test void r09_forgotPassword_neverWaitsForTheMailServer() throws Exception {
        auth.register("a@example.com", "matkhau123");
        var transactions = new FakeTransactions();
        var hanging = new CountDownLatch(1);
        var delivered = new CompletableFuture<String>();
        var service = new TransactionalAuth(members, members, new AuthFakes.Profiles(), new AuthFakes.Hasher(), tokens,
                (email, token) -> {
                    try { hanging.await(); } catch (InterruptedException e) { return; }
                    delivered.complete(email);
                }, new AuthFakes.Sessions(), clock, transactions);
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> new TransactionTemplate(transactions)
                .executeWithoutResult(status -> service.requestReset("a@example.com")));
        assertFalse(delivered.isDone());
        hanging.countDown();
        assertEquals("a@example.com", delivered.get(5, TimeUnit.SECONDS));
    }

    /** R09. Gửi thư xác minh khi giao dịch đã xong, không giữ kết nối database trong lúc chờ máy chủ thư. */
    @Test void r09_verificationMail_isSentAfterTheTransaction() {
        var id = auth.register("a@example.com", "matkhau123");
        var inside = new ArrayList<Boolean>();
        new TransactionalAccount(members, members, tokens,
                (email, token) -> inside.add(TransactionSynchronizationManager.isActualTransactionActive()), new AuthFakes.Hasher(), clock, new FakeTransactions())
                .sendVerification(id);
        assertEquals(List.of(false), inside);
        assertEquals(1, members.tokensOf(id).size());
    }

    /** R07. docs/credential-upload.md yêu cầu ghi cả lần bị từ chối xem hồ sơ. */
    @Test void r07_deniedReviewProofAndSharing_areWrittenToTheAuditLog() {
        UUID stranger = UUID.randomUUID(), id = UUID.randomUUID();
        var documents = mock(DocumentRepository.class);
        when(documents.find(id)).thenReturn(new Document(id, UUID.randomUUID(), "A", "Bằng", "java", "Java", null, false,
                "application/pdf", 1, 1, NOW, "NEW"));
        var access = mock(DocumentAccess.class); // canRead trả false
        var review = new ReviewService(documents, access, null, null, null, null, clock);
        var proof = new ProofService(mock(ProofLedger.class), null, null, documents, access, clock);
        var sharing = new SharingService(mock(SharingRepository.class), documents, null, null, null, clock);
        assertAll(List.<Runnable>of(() -> review.status(stranger, id), () -> proof.check(stranger, id), () -> sharing.setPublic(stranger, id, true))
                .stream().map(call -> (Executable) () -> {
                    clearInvocations(documents);
                    rejected(call::run);
                    verify(documents).audit(eq(stranger), eq(id), any(), eq(false));
                }));
    }

    /** R10. Mỗi chứng chỉ có tối đa 20 bản che. Lượt thừa bị từ chối trước khi dựng ảnh. */
    @Test void r10_draftNumberTwentyOne_isRefusedBeforeRendering() {
        UUID owner = UUID.randomUUID(), id = UUID.randomUUID();
        var documents = mock(DocumentRepository.class);
        when(documents.find(id)).thenReturn(new Document(id, owner, "A", "Bằng", "java", "Java", null, false,
                "application/pdf", 1, 1, NOW, "DRAFT"));
        var access = mock(DocumentAccess.class);
        when(access.canRead(owner, owner)).thenReturn(true);
        var reviews = mock(ReviewRepository.class);
        when(reviews.latest(id)).thenReturn(new Review(UUID.randomUUID(), 20, Review.State.DRAFT, null));
        var inspector = mock(DocumentInspector.class);
        var service = new ReviewService(documents, access, reviews, null, inspector, null, clock);
        var draft = new ReviewUseCase.Draft(20, List.of(List.of()));
        assertEquals("TOO_MANY_VERSIONS", assertThrows(DomainException.class, () -> service.mask(owner, id, draft)).code());
        assertEquals("TOO_MANY_VERSIONS", assertThrows(DomainException.class, () -> service.save(owner, id, 20, List.of())).code());
        verifyNoInteractions(inspector);
    }

    /** R17. Mỗi câu hỏi gọi AI tính tiền thật nên mỗi người có 20 câu mỗi giờ. */
    @Test void r17_assistantQuestionTwentyOneInAnHour_isRefused() {
        var data = mock(DataPort.class);
        when(data.speller()).thenReturn(new Speller(java.util.Map.of(), List.of("ví của tôi"), List.of("ví")));
        when(data.wallet(any())).thenReturn(new DataPort.Found("Ví", List.of()));
        var assistant = new AssistantService(mock(AiPort.class), data, mock(MeaningPort.class), clock, false, mock(ConversationPort.class));
        UUID curious = UUID.randomUUID();
        for (int i = 0; i < 20; i++) {
            assertNotNull(assistant.ask(curious, "Ví của tôi", null, 0));
            clock.advance(java.time.Duration.ofMinutes(1));
        }
        assertEquals("TOO_MANY_QUESTIONS", assertThrows(DomainException.class, () -> assistant.ask(curious, "Ví của tôi", null, 0)).code());
        assertNotNull(assistant.ask(UUID.randomUUID(), "Ví của tôi", null, 0));
    }

    /** S03. Người đề nghị đổi giờ từng phải hủy cả lịch nếu muốn rút lại. Nhận giờ mới vẫn là việc của đối tác. */
    @Test void s03_rescheduleAuthor_canWithdrawTheProposal() {
        UUID an = UUID.randomUUID(), binh = UUID.randomUUID();
        var slot = new TimeRange(NOW.plusSeconds(7200), NOW.plusSeconds(10800));
        var later = new TimeRange(NOW.plusSeconds(14400), NOW.plusSeconds(18000));
        var asked = new Booking(UUID.randomUUID(), an, binh, "Ôn Java", new SkillCode("java"), WorkMode.ONLINE, "", slot,
                Booking.Status.CONFIRMED, null, false, false, 1, NOW, NOW).reschedule(an, later, NOW);
        assertEquals("ONLY_COUNTERPART", assertThrows(DomainException.class, () -> asked.decide(an, "ACCEPT_CHANGE", NOW)).code());
        var kept = asked.decide(an, "REJECT_CHANGE", NOW);
        assertEquals(slot, kept.range());
        assertEquals(Booking.Status.CONFIRMED, kept.status());
        assertNull(kept.change());
    }

    /** R08. Mất kết nối database phải thành lỗi 500 có log, không được báo là người dùng làm sai. */
    @Test void r08_databaseFailure_isNotReportedAsAUserMistake() {
        var db = mock(JdbcTemplate.class);
        when(db.queryForList(anyString(), any(Object[].class))).thenThrow(new DataAccessResourceFailureException("mất kết nối"));
        UUID id = UUID.randomUUID();
        assertThrows(DataAccessResourceFailureException.class, () -> new JdbcRewardRepository(db).redeem(id, id, id));
        assertThrows(DataAccessResourceFailureException.class, () -> new JdbcRuling(db).resolve(id, id, id, 1, "Lý do đủ dài"));
    }
}
