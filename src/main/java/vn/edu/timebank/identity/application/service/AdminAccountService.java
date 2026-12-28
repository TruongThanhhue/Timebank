package vn.edu.timebank.identity.application.service;

import java.util.List;
import java.util.UUID;
import vn.edu.timebank.identity.application.port.in.AdminAccountUseCase;
import vn.edu.timebank.identity.application.port.out.MemberRepository;
import vn.edu.timebank.identity.domain.Member;
import vn.edu.timebank.identity.domain.Role;
import vn.edu.timebank.shared.domain.DomainException;

public final class AdminAccountService implements AdminAccountUseCase {

    public static final int MAX_PAGE_SIZE = 100;

    private final MemberRepository members;

    public AdminAccountService(MemberRepository members) {
        this.members = members;
    }

    @Override
    public List<AccountSummary> list(UUID actorId, int page, int size) {
        // Kiểm tra lại vai trò hiện tại trong database, không chỉ dựa vào đường dẫn /admin.
        boolean admin = actorId != null && members.findById(actorId)
                .filter(Member::isActive).map(m -> m.role() == Role.ADMIN).orElse(false);
        if (!admin) {
            throw DomainException.forbidden("ADMIN_REQUIRED", "Chỉ quản trị viên được thực hiện thao tác này");
        }
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE || page > Integer.MAX_VALUE / size) {
            throw DomainException.invalid("INVALID_PAGING", "page >= 0 và 1 <= size <= " + MAX_PAGE_SIZE);
        }
        return members.findPage(size, page * size).stream()
                .map(a -> new AccountSummary(a.member().id(), a.member().email(), a.member().role().name(),
                        a.member().isActive(), a.member().isActive() ? "ACTIVE" : a.closed() ? "CLOSED" : "LOCKED",
                        a.member().createdAt(), a.online(), a.seenAt()))
                .toList();
    }

    @Override
    public void unlock(UUID actorId, UUID memberId) {
        if (!members.unlock(actorId, memberId)) {
            throw DomainException.conflict("NOT_LOCKED", "Tài khoản này không bị khóa. Hãy tải lại danh sách.");
        }
    }
}
