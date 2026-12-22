package vn.edu.timebank.verification.application.service;

import java.time.Clock;
import java.time.Instant;
import java.util.*;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.verification.application.port.in.ProofUseCase;
import vn.edu.timebank.verification.application.port.in.VerifiedJobs;
import vn.edu.timebank.verification.application.port.out.*;
import vn.edu.timebank.verification.domain.Proof;
import vn.edu.timebank.verification.domain.Proof.*;

public final class ProofService implements ProofUseCase, VerifiedJobs {
    private final ProofLedger ledger;
    private final ProofSignatures signatures;
    private final ProofCheckpoints checkpoints;
    private final DocumentRepository documents;
    private final DocumentAccess access;
    private final Clock clock;

    public ProofService(ProofLedger ledger, ProofSignatures signatures, ProofCheckpoints checkpoints,
                        DocumentRepository documents, DocumentAccess access, Clock clock) {
        this.ledger = ledger;
        this.signatures = signatures;
        this.checkpoints = checkpoints;
        this.documents = documents;
        this.access = access;
        this.clock = clock;
    }

    private record Chain(long sequence, String head, Map<UUID,Signed> latest) {}

    private Chain replay(boolean writing) {
        ledger.lock(writing);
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
        return new Chain(seq,head,latest);
    }

    private boolean permission(UUID actor, UUID id) {
        var doc = documents.find(id);
        if (doc==null || !access.canRead(actor,doc.ownerId()))
            throw DomainException.notFound("UNKNOWN_DOCUMENT","Không tìm thấy tài liệu.");
        return access.canApprove(actor,doc.ownerId());
    }

    private Source source(UUID id) {
        var source = ledger.approved(id);
        if (source==null)
            throw DomainException.conflict("NOT_APPROVED","Cần duyệt phiên bản hiện tại trước khi ký.");
        return source;
    }

    private Status describe(Source source, Signed event, boolean admin) {
        if (event==null) {
            var state = clock.instant().isBefore(source.expires()) ? State.UNISSUED : State.EXPIRED;
            return new Status(state.name(),admin,0,null,null,source.expires(),null,null,null);
        }
        var e = event.entry();
        return new Status(event.state(clock.instant()).name(),admin,e.seq(),e.id(),e.keyId(),
                source.expires(),Instant.ofEpochMilli(e.millis()),e.reason(),event.hash());
    }

    @Override public Status check(UUID actor, UUID id) {
        boolean admin = permission(actor,id);
        var chain = replay(false);
        var source = source(id);
        return describe(source,chain.latest().get(source.version()),admin);
    }

    @Override public Status change(UUID actor, UUID id, Command command) {
        if (!permission(actor,id))
            throw DomainException.forbidden("PROOF_ADMIN","Cần ADMIN khác chủ tài liệu.");
        if (command.action()==null)
            throw DomainException.invalid("INVALID_ACTION","Chọn thao tác chứng thực.");
        var chain = replay(true);
        var source = source(id);
        var last = chain.latest().get(source.version());
        var action = Proof.Action.valueOf(command.action().name());
        if (source.revision()!=command.revision() ||
                command.expectedSequence()!=(last==null ? 0 : last.entry().seq()) ||
                !Proof.allowed(last,action) || !clock.instant().isBefore(source.expires()))
            throw DomainException.conflict("STALE_PROOF","Phiên bản hoặc hiệu lực đã thay đổi. Hãy kiểm tra lại.");
        var event = signatures.sign(new Entry(chain.sequence()+1,chain.head(),
                last==null ? UUID.randomUUID() : last.entry().id(),source,action,actor,
                Proof.reason(action,command.reason()),clock.millis(),signatures.currentKey()));
        if (!signatures.verify(event)) throw Proof.invalidLedger();
        ledger.append(event);
        // Before commit, under the same exclusive lock. A commit failure must block future use.
        checkpoints.record(event);
        return describe(source,event,true);
    }

    @Override public void apply(UUID worker, UUID job) {
        ledger.verifiedJob(replay(false).head(),job,worker,null,null);
    }

    @Override public UUID hold(UUID request, UUID employer, UUID job, UUID worker) {
        Objects.requireNonNull(request);
        Objects.requireNonNull(employer);
        return ledger.verifiedJob(replay(false).head(),job,worker,request,employer);
    }
}
