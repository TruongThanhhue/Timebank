package vn.edu.timebank.identity.application.service;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import vn.edu.timebank.identity.application.port.in.AdminTeamUseCase;
import vn.edu.timebank.identity.application.port.out.AdminTeamRepository;
import vn.edu.timebank.identity.application.port.out.MemberRepository;
import vn.edu.timebank.identity.application.port.out.ProfileRepository;
import vn.edu.timebank.identity.domain.Role;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.shared.domain.VisibleText;

public class AdminTeamService implements AdminTeamUseCase {
    private final MemberRepository accounts;
    private final ProfileRepository profiles;
    private final AdminTeamRepository team;
    private final Clock clock;

    public AdminTeamService(MemberRepository accounts, ProfileRepository profiles, AdminTeamRepository team, Clock clock) {
        this.accounts = accounts;
        this.profiles = profiles;
        this.team = team;
        this.clock = clock;
    }

    private static DomainException missing() {
        return DomainException.notFound("ADMIN_NOT_FOUND", "Quản trị viên này không còn hoạt động.");
    }

    private void check(UUID actor, UUID id, boolean lock) {
        var member = lock ? accounts.lockById(id) : accounts.findById(id);
        if (member.filter(m -> m.isActive() && m.role() == Role.ADMIN).isEmpty()) {
            if (!actor.equals(id)) throw missing();
            throw DomainException.forbidden("ADMIN_REQUIRED", "Chỉ quản trị viên đang hoạt động mới có quyền này.");
        }
    }

    // Khóa theo cùng thứ tự với PostgreSQL để hai quản trị viên có thể gửi tin đồng thời.
    private void lockPair(UUID actor, UUID peer) {
        boolean first = actor.toString().compareTo(peer.toString()) < 0;
        check(actor, first ? actor : peer, true);
        if (!actor.equals(peer)) check(actor, first ? peer : actor, true);
    }

    private static Admin dto(AdminTeamRepository.Entry e) {
        return new Admin(e.id(), e.name(), e.email(), e.bio(), e.online(), e.seenAt(), e.createdAt(), e.verified());
    }

    @Override public List<Admin> list(UUID actor) {
        check(actor, actor, false);
        return team.admins(null).stream().map(AdminTeamService::dto).toList();
    }

    @Override public Admin detail(UUID actor, UUID id) {
        check(actor, actor, false);
        return team.admins(id).stream().findFirst().map(AdminTeamService::dto).orElseThrow(AdminTeamService::missing);
    }

    @Override public void edit(UUID actor, UUID id, String name, String bio) {
        lockPair(actor, id);
        var current = profiles.lock(id).orElseThrow(AdminTeamService::missing);
        profiles.update(current.update(name, bio, current.preferredMode().name(), clock.instant()));
    }

    @Override public void remove(UUID actor, UUID id) {
        if (actor.equals(id)) throw DomainException.conflict("ADMIN_SELF_DELETE", "Bạn không thể tự xóa tài khoản quản trị.");
        lockPair(actor, id);
        if (!team.remove(actor,id)) {
            throw DomainException.conflict("ADMIN_REMOVE_BLOCKED", "Không thể xóa. Kiểm tra dư nợ và hợp đồng đang ký quỹ.");
        }
    }

    private static void other(UUID actor, UUID peer) {
        if (actor.equals(peer)) throw DomainException.invalid("ADMIN_SELF_CHAT", "Chọn một quản trị viên khác.");
    }

    @Override public List<Message> messages(UUID actor, UUID peer, long before) {
        other(actor,peer);
        check(actor,actor,false);
        check(actor,peer,false);
        if (before <= 0) throw DomainException.invalid("INVALID_CURSOR", "Mốc tin nhắn không hợp lệ.");
        return team.history(actor, peer, before, 100).stream()
                .map(m -> new Message(m.id(),m.sender(),m.body(),m.sentAt())).toList();
    }

    @Override public void send(UUID actor, UUID peer, String text) {
        other(actor,peer);
        lockPair(actor,peer);
        String body = text == null ? "" : text.strip();
        if (body.codePointCount(0,body.length()) > 2000 || body.indexOf(0) >= 0 || !VisibleText.ok(body)) {
            throw DomainException.invalid("INVALID_MESSAGE", "Nhập nội dung tin nhắn từ 1 đến 2.000 ký tự.");
        }
        team.send(actor,peer,body);
    }
}
