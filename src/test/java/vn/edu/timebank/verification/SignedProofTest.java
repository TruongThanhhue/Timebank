package vn.edu.timebank.verification;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.verification.adapter.out.signing.Ed25519Signatures;
import vn.edu.timebank.verification.adapter.out.signing.FileCheckpoints;
import vn.edu.timebank.verification.domain.Proof;
import vn.edu.timebank.verification.domain.Proof.*;
import static org.junit.jupiter.api.Assertions.*;

class SignedProofTest {
    private static final Instant END = Instant.parse("2030-01-01T17:00:00Z");
    private final Source source = new Source(UUID.randomUUID(),UUID.randomUUID(),1,UUID.randomUUID(),"java",2,
            "a".repeat(64),"b".repeat(64),UUID.randomUUID(),"Cơ sở | A",END);
    private final Entry issue = new Entry(1,Proof.GENESIS,UUID.randomUUID(),source,Action.ISSUE,
            UUID.randomUUID(),"",1234,"v1");

    private static String pub(KeyPair pair) {
        return Base64.getEncoder().encodeToString(pair.getPublic().getEncoded());
    }

    private static Ed25519Signatures signer() throws Exception {
        var pair = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        return new Ed25519Signatures("v1",Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded()),
                "v1:"+pub(pair));
    }

    @Test void signaturesBindVersionAndEvent() throws Exception {
        var signer = signer();
        var issued = signer.sign(issue);
        assertTrue(signer.verify(issued));
        var changed = new Entry(1,Proof.GENESIS,issue.id(),source,Action.REVOKE,issue.actor(),"",1234,"v1");
        assertFalse(signer.verify(new Signed(changed,issued.signature(),issued.hash())));
        assertFalse(signer.verify(new Signed(issue,issued.signature(),Proof.GENESIS)));
        assertFalse(signer().verify(issued));
        assertFalse(new Ed25519Signatures("","","").verify(issued));
    }

    @Test void previousKeyStillVerifiesAfterRotation() throws Exception {
        var first = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        var second = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        var old = new Ed25519Signatures("v1",Base64.getEncoder().encodeToString(first.getPrivate().getEncoded()),
                "v1:"+pub(first));
        var current = new Ed25519Signatures("v2",Base64.getEncoder().encodeToString(second.getPrivate().getEncoded()),
                "v1:"+pub(first)+",v2:"+pub(second));
        assertTrue(current.verify(old.sign(issue)));
        assertThrows(DomainException.class,() -> current.sign(issue));
    }

    @Test void expirationIsExclusiveAndRevocationFinal() throws Exception {
        var active = signer().sign(issue);
        assertEquals(State.ACTIVE,active.state(END.minusMillis(1)));
        assertEquals(State.EXPIRED,active.state(END));
        var revoked = signer().sign(new Entry(2,active.hash(),issue.id(),source,Action.REVOKE,
                issue.actor(),"Thu hồi",1235,"v1"));
        for (var action : Action.values()) assertFalse(Proof.allowed(revoked,action));
    }

    @Test void independentCheckpointDetectsRollbackAndMismatch(@TempDir Path dir) throws Exception {
        var store = new FileCheckpoints(dir.toString());
        var event = signer().sign(issue);
        store.compare(List.of());
        assertThrows(DomainException.class,() -> store.compare(List.of(event)));
        store.record(event);
        store.compare(List.of(event));
        assertThrows(DomainException.class,() -> store.record(event));
        assertThrows(DomainException.class,() -> store.compare(List.of()));
        Files.writeString(dir.resolve("1.head"),Proof.GENESIS);
        assertThrows(DomainException.class,() -> store.compare(List.of(event)));
    }
}
