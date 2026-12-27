package vn.edu.timebank.contract;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import vn.edu.timebank.contract.application.port.out.ContractStore;
import vn.edu.timebank.contract.application.service.ContractService;
import vn.edu.timebank.contract.domain.Contract;
import vn.edu.timebank.contract.domain.DisputeReason;
import vn.edu.timebank.contract.domain.EvidenceFile;
import vn.edu.timebank.contract.infrastructure.AutoReleaseJob;
import vn.edu.timebank.shared.domain.DomainException;

import static org.junit.jupiter.api.Assertions.*;

/** Unit test thuần Java cho F14 (chạy được với build.ps1 / mvn test không cần PostgreSQL). */
class ContractServiceTest {
    private final UUID employer = UUID.randomUUID();
    private final UUID worker = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();
    private final Instant signed = Instant.parse("2026-12-25T08:00:00Z");
    private final Instant starts = Instant.parse("2026-12-26T09:00:00Z");
    private final Instant ends = Instant.parse("2026-12-26T11:00:00Z");
    private final Instant submitted = Instant.parse("2026-12-26T10:30:00Z");

    private Contract sample(UUID id, String state, boolean canAutoRelease) {
        return sample(id, state, canAutoRelease, false, false);
    }

    private Contract sample(UUID id, String state, boolean canAutoRelease, boolean offline, boolean tooEarly) {
        return new Contract(
                id, UUID.randomUUID(), "Ôn tập Java", "java", 0,
                employer, "Minh An", worker, "Thu Hà",
                45L, state, offline, signed, starts, ends, tooEarly,
                "SUBMITTED".equals(state) ? submitted : null,
                "SUBMITTED".equals(state), canAutoRelease,
                0L, 0L, "{\"Giá\":45}", "hash-1"
        );
    }

    private static class FakeStore implements ContractStore {
        final Map<UUID, Contract> contracts = new HashMap<>();
        final Map<UUID, byte[]> files = new HashMap<>();
        String lastDisputeReason;
        String lastOtpCode;
        byte[] lastSubmittedBytes;
        int dueQueue;
        boolean failRelease;
        List<UUID> stuck = List.of();
        final AtomicInteger disputeCalls = new AtomicInteger();
        final AtomicInteger releaseCalls = new AtomicInteger();

        @Override public Optional<Contract> findById(UUID contractId) { return Optional.ofNullable(contracts.get(contractId)); }
        @Override public void start(UUID key, UUID actor, UUID contractId) {}
        @Override public void openDispute(UUID key, UUID actor, UUID contractId, DisputeReason reason) {
            disputeCalls.incrementAndGet();
            lastDisputeReason = reason.value();
        }
        @Override public void submitFile(UUID key, UUID worker, UUID contractId, EvidenceFile file) {
            lastSubmittedBytes = file.bytes();
            files.put(contractId, file.bytes());
        }
        @Override public Optional<byte[]> findFile(UUID actor, UUID contractId) { return Optional.ofNullable(files.get(contractId)); }
        @Override public String issueCheckIn(UUID employer, UUID contractId) { return "012345"; }
        @Override public boolean verifyCheckIn(UUID key, UUID worker, UUID contractId, String code) {
            return "012345".equals(code);
        }
        @Override public String issueOtp(UUID employer, UUID contractId) { return "654321"; }
        @Override public boolean verifyOtp(UUID key, UUID worker, UUID contractId, String code) {
            lastOtpCode = code;
            return "654321".equals(code);
        }
        @Override public boolean releaseNextDue() {
            releaseCalls.incrementAndGet();
            if (failRelease) throw new IllegalStateException("DB tạm mất kết nối");
            if (dueQueue > 0) { dueQueue--; return true; }
            return false;
        }
        @Override public List<UUID> stuck() { return stuck; }
    }

    @Test
    void validatesDisputeReasonControlCharsVariationSelectorsAndCodePoints() {
        var store = new FakeStore();
        var service = new ContractService(store);
        UUID contractId = UUID.randomUUID();

        List<String> rejected = List.of(
                "",
                "Quá ngắn",
                "\u00A0".repeat(12),
                "\u202F".repeat(12),
                "\u3000".repeat(12),
                "\u0085".repeat(10),                  // H10: NEL control char
                "\uFE0F".repeat(10),                  // H10: standalone variation selector
                "\u0007\u0008\u001B".repeat(5),       // H10: other control chars
                "\u0301".repeat(12),                  // H10: combining marks without readable base
                "   \u200B\u3164\uFEFF   ".repeat(5),
                "  \u00A0123456789\u202F  ",          // 9 code points
                "😀".repeat(5),                       // H12: 5 emoji = 10 UTF-16 units nhưng chỉ 5 code points
                "😀".repeat(10),                      // H10: chỉ có biểu tượng, không có chữ/số đọc được
                "a" + "😀".repeat(8),                 // H12: 9 code points (17 UTF-16 units)
                "a".repeat(1001),
                "😀".repeat(500) + "a".repeat(501)    // H12: 1001 code points
        );
        for (String bad : rejected) {
            var err = assertThrows(DomainException.class,
                    () -> service.dispute(UUID.randomUUID(), employer, contractId, bad),
                    "Phải từ chối lý do không hợp lệ");
            assertEquals("INVALID_REASON", err.code());
            assertEquals(DomainException.Kind.INVALID, err.kind());
        }
        var nullErr = assertThrows(DomainException.class,
                () -> service.dispute(UUID.randomUUID(), employer, contractId, null));
        assertEquals("INVALID_REASON", nullErr.code());
        assertEquals(0, store.disputeCalls.get()); // không ghi gì khi dữ liệu không hợp lệ

        assertEquals("1234567890", DisputeReason.of(" \u00A0\u200B1234567890\u202F\u0085\uFE0F ").value());
        assertEquals("Tiếng Việt có dấu đầy đủ", DisputeReason.of("  Tiếng Việt có dấu đầy đủ  ").value());
        assertEquals(10, DisputeReason.of("a" + "😀".repeat(9)).value().codePointCount(0, DisputeReason.of("a" + "😀".repeat(9)).value().length()));
        String maxWithEmoji = "😀".repeat(500) + "a".repeat(500);
        assertEquals(1000, DisputeReason.of(maxWithEmoji).value().codePointCount(0, DisputeReason.of(maxWithEmoji).value().length()));
    }

    /** Người làm chưa bắt đầu thì chỉ được tranh chấp khi là việc tại chỗ và đã tới giờ hẹn. Các trường hợp khác không bị chặn lây. */
    @Test
    void workerDisputesBeforeStartingOnlyOnsiteFromTheAppointment() {
        var store = new FakeStore();
        var service = new ContractService(store);
        UUID id = UUID.randomUUID();
        String reason = "Người thuê không đưa mã Check-in";

        for (var held : List.of(sample(id, "HELD", false, true, true),      // tại chỗ, chưa tới giờ
                sample(id, "HELD", false, false, true), sample(id, "HELD", false, false, false))) { // trực tuyến
            store.contracts.put(id, held);
            var early = assertThrows(DomainException.class, () -> service.dispute(UUID.randomUUID(), worker, id, reason));
            assertEquals("TOO_EARLY", early.code());
            assertEquals(DomainException.Kind.CONFLICT, early.kind());
        }
        assertEquals(0, store.disputeCalls.get());

        service.dispute(UUID.randomUUID(), employer, id, reason);
        store.contracts.put(id, sample(id, "STARTED", false, true, true));  // đã Check-in
        service.dispute(UUID.randomUUID(), worker, id, reason);
        store.contracts.put(id, sample(id, "HELD", false, true, false));    // đã tới giờ
        service.dispute(UUID.randomUUID(), worker, id, reason);
        assertEquals(3, store.disputeCalls.get());
    }

    @Test
    void validatesEvidenceFileBoundsAndDefensiveCopy() {
        var nullErr = assertThrows(DomainException.class, () -> EvidenceFile.of(null));
        assertEquals("EMPTY_FILE", nullErr.code());

        var emptyErr = assertThrows(DomainException.class, () -> EvidenceFile.of(new byte[0]));
        assertEquals("EMPTY_FILE", emptyErr.code());

        var tooBig = assertThrows(DomainException.class, () -> EvidenceFile.of(new byte[EvidenceFile.MAX_BYTES + 1]));
        assertEquals("FILE_TOO_LARGE", tooBig.code());

        byte[] raw = "bài làm".getBytes(StandardCharsets.UTF_8);
        EvidenceFile file = EvidenceFile.of(raw);
        raw[0] = 0; // sửa mảng gốc không làm đổi dữ liệu bên trong domain
        assertArrayEquals("bài làm".getBytes(StandardCharsets.UTF_8), file.bytes());
        assertEquals(EvidenceFile.MAX_BYTES, EvidenceFile.of(new byte[EvidenceFile.MAX_BYTES]).size());
    }

    @Test
    void detailAllowsOnlyPartiesKeepsSubmittedAtAndComputesAutoReleaseAt() {
        var store = new FakeStore();
        var service = new ContractService(store);
        UUID id = UUID.randomUUID();
        store.contracts.put(id, sample(id, "SUBMITTED", true));

        var asEmployer = service.detail(employer, id);
        assertTrue(asEmployer.employer());
        assertEquals(submitted, asEmployer.submittedAt());
        assertEquals(submitted.plusSeconds(48L * 3600), asEmployer.autoReleaseAt());
        assertTrue(asEmployer.hasEvidence());

        var asWorker = service.detail(worker, id);
        assertFalse(asWorker.employer());
        assertEquals(submitted, asWorker.submittedAt());

        var forbidden = assertThrows(DomainException.class, () -> service.detail(stranger, id));
        assertEquals(DomainException.Kind.FORBIDDEN, forbidden.kind());
        assertEquals("CONTRACT_FORBIDDEN", forbidden.code());

        var missing = assertThrows(DomainException.class, () -> service.detail(employer, UUID.randomUUID()));
        assertEquals(DomainException.Kind.NOT_FOUND, missing.kind());
        assertEquals("CONTRACT_NOT_FOUND", missing.code());

        // P2: khi chuyển duyệt thủ công (canAutoRelease=false), submittedAt vẫn giữ nguyên nhưng autoReleaseAt phải null
        UUID manualId = UUID.randomUUID();
        store.contracts.put(manualId, sample(manualId, "SUBMITTED", false));
        var manual = service.detail(employer, manualId);
        assertEquals(submitted, manual.submittedAt());
        assertNull(manual.autoReleaseAt());

        // Hợp đồng chưa nộp (HELD) không có submittedAt và autoReleaseAt
        UUID heldId = UUID.randomUUID();
        store.contracts.put(heldId, sample(heldId, "HELD", false));
        var held = service.detail(employer, heldId);
        assertNull(held.submittedAt());
        assertNull(held.autoReleaseAt());
    }

    @Test
    void serviceDelegatesFileDisputeAndOtpSafely() {
        var store = new FakeStore();
        var service = new ContractService(store);
        UUID id = UUID.randomUUID();

        var noFile = assertThrows(DomainException.class, () -> service.downloadFile(employer, id));
        assertEquals("NO_FILE", noFile.code());

        byte[] payload = "ket qua".getBytes(StandardCharsets.UTF_8);
        service.submitFile(UUID.randomUUID(), worker, id, payload);
        assertArrayEquals(payload, service.downloadFile(employer, id));

        service.dispute(UUID.randomUUID(), employer, id, " \u00A0Sản phẩm chưa đúng mô tả\u202F ");
        assertEquals("Sản phẩm chưa đúng mô tả", store.lastDisputeReason);
        assertEquals(1, store.disputeCalls.get());

        assertEquals("012345", service.issueCheckIn(employer, id));
        assertTrue(service.verifyCheckIn(UUID.randomUUID(), worker, id, "012345"));
        assertEquals("654321", service.issueOtp(employer, id));
        assertFalse(service.verifyOtp(UUID.randomUUID(), worker, id, null));
        assertNull(store.lastOtpCode);
        assertTrue(service.verifyOtp(UUID.randomUUID(), worker, id, "654321"));
    }

    @Test
    void autoReleaseJobRespectsBatchLimitAndHandlesErrorsWithoutCrashing() {
        var store = new FakeStore();
        store.dueQueue = 3;
        var job = new AutoReleaseJob(store);
        job.releaseDue();
        assertEquals(0, store.dueQueue);
        assertEquals(4, store.releaseCalls.get()); // 3 lần có việc + 1 lần kiểm tra thấy rỗng

        store.releaseCalls.set(0);
        store.dueQueue = 150;
        job.releaseDue();
        assertEquals(50, store.dueQueue);
        assertEquals(100, store.releaseCalls.get());

        store.failRelease = true;
        assertDoesNotThrow(job::releaseDue);
    }

    /** B10. Hợp đồng hỏng bị bỏ qua để không chặn cả hàng, nhưng mã của nó phải có trong log. */
    @Test
    void autoReleaseJobReportsContractsThatCannotBePaid() {
        var log = (ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory.getLogger(AutoReleaseJob.class);
        var events = new ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent>();
        events.start();
        log.addAppender(events);
        try {
            var store = new FakeStore();
            new AutoReleaseJob(store).releaseDue();
            assertTrue(events.list.isEmpty());
            store.stuck = List.of(UUID.randomUUID());
            new AutoReleaseJob(store).releaseDue();
            assertTrue(events.list.getFirst().getFormattedMessage().contains(store.stuck.getFirst().toString()));
        } finally { log.detachAppender(events); }
    }
}
