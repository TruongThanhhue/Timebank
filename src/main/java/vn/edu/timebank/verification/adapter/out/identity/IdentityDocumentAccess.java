package vn.edu.timebank.verification.adapter.out.identity;

import java.util.UUID;
import org.springframework.stereotype.Component;
import vn.edu.timebank.identity.application.port.in.AccessPolicy;
import vn.edu.timebank.identity.application.port.in.AccessQuery;
import vn.edu.timebank.verification.application.port.out.DocumentAccess;

@Component
public record IdentityDocumentAccess(AccessPolicy policy, AccessQuery users) implements DocumentAccess {
    @Override public boolean canRead(UUID actor, UUID owner) { return policy.canViewOriginal(actor, owner); }
    @Override public boolean isAdmin(UUID actor) { return users.currentUser(actor).isAdmin(); }
    @Override public boolean canApprove(UUID actor, UUID owner) { return policy.canApprove(actor, owner); }
}
