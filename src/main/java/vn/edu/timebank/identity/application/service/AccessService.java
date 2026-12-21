package vn.edu.timebank.identity.application.service;

import java.util.Optional;
import java.util.UUID;
import vn.edu.timebank.identity.application.port.in.AccessPolicy;
import vn.edu.timebank.identity.application.port.in.AccessQuery;
import vn.edu.timebank.identity.application.port.out.MemberRepository;
import vn.edu.timebank.identity.domain.AccessRules;
import vn.edu.timebank.identity.domain.Member;
import vn.edu.timebank.shared.domain.DomainException;

public final class AccessService implements AccessQuery, AccessPolicy {

    private final MemberRepository members;

    public AccessService(MemberRepository members) {
        this.members = members;
    }

    @Override
    public CurrentUser currentUser(UUID memberId) {
        return members.findById(memberId)
                .filter(Member::isActive)
                .map(m -> new CurrentUser(m.id(), m.role().name()))
                .orElseThrow(() -> DomainException.unauthenticated("SESSION_INVALID",
                        "Phiên đăng nhập không còn hiệu lực"));
    }

    @Override
    public boolean canViewOriginal(UUID actorId, UUID ownerId) {
        return active(actorId).map(m -> AccessRules.canViewOriginal(m.id(), m.role(), ownerId)).orElse(false);
    }

    @Override
    public boolean canApprove(UUID actorId, UUID ownerId) {
        return active(actorId).map(m -> AccessRules.canApprove(m.id(), m.role(), ownerId)).orElse(false);
    }

    @Override
    public boolean canEditProfile(UUID actorId, UUID targetId) {
        return active(actorId).map(m -> AccessRules.canEditProfile(m.id(), targetId)).orElse(false);
    }

    private Optional<Member> active(UUID actorId) {
        if (actorId == null) {
            return Optional.empty();
        }
        return members.findById(actorId).filter(Member::isActive);
    }
}
