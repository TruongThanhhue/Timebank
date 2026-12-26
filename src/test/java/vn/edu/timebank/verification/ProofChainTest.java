package vn.edu.timebank.verification;

import java.nio.file.Path;
import java.security.KeyPairGenerator;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.verification.adapter.out.signing.Ed25519Signatures;
import vn.edu.timebank.verification.adapter.out.signing.FileCheckpoints;
import vn.edu.timebank.verification.application.port.in.ProofUseCase.Action;
import vn.edu.timebank.verification.application.port.in.ProofUseCase.Command;
import vn.edu.timebank.verification.application.port.out.DocumentAccess;
import vn.edu.timebank.verification.application.port.out.DocumentRepository;
import vn.edu.timebank.verification.application.port.out.ProofLedger;
import vn.edu.timebank.verification.application.service.ProofService;
import vn.edu.timebank.verification.domain.Document;
import vn.edu.timebank.verification.domain.Proof;
import vn.edu.timebank.verification.domain.Proof.Entry;
import vn.edu.timebank.verification.domain.Proof.Signed;
import vn.edu.timebank.verification.domain.Proof.Source;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** PR10: sửa nhật ký đã ký bằng mọi cách đều bị phát hiện. Chữ ký và mốc đối chiếu là bản thật, chỉ giả kho lưu. */
class ProofChainTest {
    private static final UUID OWNER = UUID.randomUUID(), ADMIN = UUID.randomUUID(), DOC = UUID.randomUUID();
    private final List<Signed> events = new ArrayList<>();
    private final Source source = new Source(UUID.randomUUID(), DOC, 1, OWNER, "java", 2, "a".repeat(64), "b".repeat(64),
            ADMIN, "Học viện", Instant.now().plusSeconds(86400));
    private Ed25519Signatures signer;
    private ProofService proofs;

    private static Ed25519Signatures newSigner() throws Exception {
        var pair = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        var encoder = Base64.getEncoder();
        return new Ed25519Signatures("v1", encoder.encodeToString(pair.getPrivate().getEncoded()),
                "v1:" + encoder.encodeToString(pair.getPublic().getEncoded()));
    }

    @BeforeEach void setUp(@TempDir Path heads) throws Exception {
        signer = newSigner();
        var ledger = mock(ProofLedger.class);
        when(ledger.approved(DOC)).thenReturn(source);
        when(ledger.history()).thenAnswer(call -> List.copyOf(events));
        doAnswer(call -> events.add(call.getArgument(0))).when(ledger).append(any());
        var documents = mock(DocumentRepository.class);
        when(documents.find(DOC)).thenReturn(new Document(DOC, OWNER, "A", "Bằng", "java", "Java", 2, "PRIVATE",
                "application/pdf", 1, 1, Instant.now(), "APPROVED"));
        var access = mock(DocumentAccess.class);
        when(access.canRead(any(), any())).thenReturn(true);
        when(access.canApprove(ADMIN, OWNER)).thenReturn(true);
        proofs = new ProofService(ledger, signer, new FileCheckpoints(heads.toString()), documents, access, Clock.systemUTC());
    }

    private void change(long sequence, Action action, String reason) {
        proofs.change(ADMIN, DOC, new Command(1, sequence, action, reason));
    }

    private static String code(Runnable call) { return assertThrows(DomainException.class, call::run).code(); }

    private void issueSuspendResume() {
        change(0, Action.ISSUE, "");
        change(1, Action.SUSPEND, "Đối chiếu");
        change(2, Action.RESUME, "Đã kiểm tra");
        assertEquals("ACTIVE", proofs.check(OWNER, DOC).state());
    }

    enum Tampering { RAISE_LEVEL, EXTEND_EXPIRY, CHANGE_OWNER, CHANGE_REASON, ACTION_TO_REVOKE, DELETE_LAST, DELETE_MIDDLE, SWAP,
        FOREIGN_KEY, REWRITE_WHOLE_CHAIN }

    private Entry edit(Tampering how, Entry e) {
        var s = e.source();
        var changed = new Source(s.version(), s.document(), s.revision(),
                how == Tampering.CHANGE_OWNER ? UUID.randomUUID() : s.owner(), s.skill(),
                how == Tampering.RAISE_LEVEL ? 3 : s.level(), s.original(), s.pages(), s.reviewer(), s.issuer(),
                how == Tampering.EXTEND_EXPIRY ? s.expires().plusSeconds(86400) : s.expires());
        return new Entry(e.seq(), e.previous(), e.id(), changed,
                how == Tampering.ACTION_TO_REVOKE ? Proof.Action.REVOKE : e.action(), e.actor(),
                how == Tampering.CHANGE_REASON ? "Lý do giả" : e.reason(), e.millis(), e.keyId());
    }

    @ParameterizedTest @EnumSource(Tampering.class)
    void check_afterTheSignedLogIsAltered_returnsProofIntegrity(Tampering how) throws Exception {
        issueSuspendResume();
        switch (how) {
            case DELETE_LAST -> events.removeLast();
            case DELETE_MIDDLE -> events.remove(1);
            case SWAP -> Collections.swap(events, 1, 2);
            case FOREIGN_KEY -> events.set(2, newSigner().sign(events.get(2).entry()));
            // Kẻ tấn công có cả khóa ký: chữ ký và chuỗi băm đều đúng, chỉ mốc đối chiếu bên ngoài phát hiện được.
            case REWRITE_WHOLE_CHAIN -> {
                var first = signer.sign(edit(Tampering.RAISE_LEVEL, events.getFirst().entry()));
                events.clear();
                events.add(first);
            }
            default -> {
                var last = events.get(2);
                events.set(2, new Signed(edit(how, last.entry()), last.signature(), last.hash()));
            }
        }
        assertEquals("PROOF_INTEGRITY", code(() -> proofs.check(OWNER, DOC)));
        assertEquals("PROOF_INTEGRITY", code(() -> change(3, Action.REVOKE, "Thu hồi")));
        assertEquals("PROOF_INTEGRITY", code(() -> proofs.apply(OWNER, UUID.randomUUID())));
    }

    @ParameterizedTest @ValueSource(strings = {"", "   ", "\t\n", "có\0byte rỗng"})
    void change_withoutARealReason_isRejectedAndNothingIsSigned(String reason) {
        change(0, Action.ISSUE, "");
        assertEquals("INVALID_REASON", code(() -> change(1, Action.SUSPEND, reason)));
        assertEquals("INVALID_REASON", code(() -> change(1, Action.REVOKE, reason)));
        change(1, Action.SUSPEND, "Đối chiếu");
        assertEquals("INVALID_REASON", code(() -> change(2, Action.RESUME, reason)));
        assertEquals("INVALID_REASON", code(() -> change(2, Action.RESUME, "x".repeat(301))));
        assertEquals("INVALID_REASON", code(() -> change(2, Action.RESUME, null)));
        assertEquals(2, events.size());
    }

    @Test void change_withTransitionOutsideTheLifecycle_isStaleProof() {
        for (var action : List.of(Action.SUSPEND, Action.RESUME, Action.REVOKE))
            assertEquals("STALE_PROOF", code(() -> change(0, action, "Lý do")));
        change(0, Action.ISSUE, "");
        for (var action : List.of(Action.ISSUE, Action.RESUME))
            assertEquals("STALE_PROOF", code(() -> change(1, action, "Lý do")));
        change(1, Action.SUSPEND, "Lý do");
        for (var action : List.of(Action.ISSUE, Action.SUSPEND))
            assertEquals("STALE_PROOF", code(() -> change(2, action, "Lý do")));
        change(2, Action.REVOKE, "Lý do");
        for (var action : Action.values())
            assertEquals("STALE_PROOF", code(() -> change(3, action, "Lý do")));
        assertEquals("REVOKED", proofs.check(OWNER, DOC).state());
    }

    @Test void change_byTheOwner_isForbidden() {
        assertEquals("PROOF_ADMIN", code(() -> proofs.change(OWNER, DOC, new Command(1, 0, Action.ISSUE, ""))));
        assertTrue(events.isEmpty());
    }
}
