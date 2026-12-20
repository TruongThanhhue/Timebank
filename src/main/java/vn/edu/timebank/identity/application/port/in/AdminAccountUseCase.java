package vn.edu.timebank.identity.application.port.in;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Trang quản trị, chỉ đọc. Cấp hoặc thu hồi quyền ADMIN làm bằng ops/promote-admin.sql. */
public interface AdminAccountUseCase {

    record AccountSummary(UUID memberId, String email, String role, boolean active, Instant createdAt) {}

    List<AccountSummary> list(UUID actorId, int page, int size);
}
