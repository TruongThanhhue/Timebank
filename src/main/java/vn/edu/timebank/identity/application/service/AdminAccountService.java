package vn.edu.timebank.identity.application.service;

import java.time.Clock;
import java.time.Instant;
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
    private final Clock clock;

    public AdminAccountService(MemberRepository members, Clock clock) {
        this.members = members;
        this.clock = clock;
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
        Instant now = clock.instant();
        return members.findPage(size, page * size).stream()
                .map(m -> new AccountSummary(m.id(), m.email(), m.role().name(), m.isActive(),
                        statusOf(m, now), m.createdAt()))
                .toList();
    }

    /** Ưu tiên: vô hiệu hóa > tạm khóa đăng nhập > đang hoạt động (cùng quy ước với hồ sơ riêng). */
    static String statusOf(Member m, Instant now) {
        if (!m.isActive()) {
            return "INACTIVE";
        }
        return m.isLocked(now) ? "TEMPORARILY_LOCKED" : "ACTIVE";
    }
}
