package vn.edu.timebank.identity.application.port.in;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Trang quản trị, chỉ đọc, tài khoản mới nhất trước. Cấp hoặc thu hồi quyền ADMIN làm bằng ops/promote-admin.sql. */
public interface AdminAccountUseCase {

    /** active giữ để tương thích. accountStatus: INACTIVE, TEMPORARILY_LOCKED hoặc ACTIVE. */
    record AccountSummary(UUID memberId, String email, String role, boolean active, String accountStatus,
                          Instant createdAt) {}

    List<AccountSummary> list(UUID actorId, int page, int size);
}
