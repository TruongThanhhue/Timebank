package vn.edu.timebank.identity.application.port.in;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Trang quản trị, tài khoản mới nhất trước. Khóa tài khoản làm ở phần Gian lận và Tố cáo, vì phải kèm lý do. Tạo ADMIN mới qua AuthUseCase. Chỉ chủ CSDL được đổi vai trò tài khoản hiện có. */
public interface AdminAccountUseCase {

    /** accountStatus: ACTIVE, LOCKED (quản trị viên khóa) hoặc CLOSED (chủ tự hủy). online: đang mở trang web. */
    record AccountSummary(UUID memberId, String email, String role, boolean active, String accountStatus,
                          Instant createdAt, boolean online, Instant seenAt) {}

    List<AccountSummary> list(UUID actorId, int page, int size);

    void unlock(UUID actorId, UUID memberId);
}
