package vn.edu.timebank.verification.domain;

import java.time.Instant;
import java.util.UUID;

public record ProfileConsent(UUID document, UUID owner, UUID version, UUID proof,
                             long sequence, long change, boolean enabled) {
    public boolean permits(Proof.Signed event, Instant now) {
        if (!enabled || event==null || event.state(now)!=Proof.State.ACTIVE) return false;
        var entry = event.entry();
        var source = entry.source();
        return document.equals(source.document()) && owner.equals(source.owner()) &&
                version.equals(source.version()) && proof.equals(entry.id()) && sequence==entry.seq();
    }

    public ProfileConsent withdraw() {
        return new ProfileConsent(document,owner,version,proof,sequence,change+1,false);
    }
}
