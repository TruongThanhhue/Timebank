package vn.edu.timebank.verification.application.service;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import vn.edu.timebank.verification.application.port.out.*;
import vn.edu.timebank.verification.domain.Proof;
import vn.edu.timebank.verification.domain.Proof.Signed;

record ProofHistory(long sequence, String head, Map<UUID,Signed> latest) {
    // Caller holds the shared or exclusive V13 advisory lock for the enclosing transaction.
    static ProofHistory verify(ProofLedger ledger, ProofSignatures signatures, ProofCheckpoints checkpoints) {
        var events = ledger.history();
        long seq = 0;
        String head = Proof.GENESIS;
        Map<UUID,Signed> latest = new HashMap<>();
        for (var event : events) {
            var entry = event.entry();
            var source = entry.source();
            var last = latest.put(source.version(),event);
            if (entry.seq()!=++seq || !head.equals(entry.previous()) ||
                    !Proof.allowed(last,entry.action()) || source.owner().equals(entry.actor()) ||
                    (last!=null && !last.entry().id().equals(entry.id())) || !signatures.verify(event))
                throw Proof.invalidLedger();
            head = event.hash();
        }
        checkpoints.compare(events);
        return new ProofHistory(seq,head,Map.copyOf(latest));
    }
}
