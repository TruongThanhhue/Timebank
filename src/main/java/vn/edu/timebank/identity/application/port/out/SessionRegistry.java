package vn.edu.timebank.identity.application.port.out;

import java.util.Optional;
import java.util.UUID;
import vn.edu.timebank.identity.domain.Role;

/** Phiên hiện tại của tài khoản đang hoạt động: dấu phiên và vai trò, đọc bằng một truy vấn. */
public interface SessionRegistry {

    record ActiveSession(UUID stamp, Role role) {}

    Optional<ActiveSession> activeSession(UUID memberId);

    default Optional<UUID> activeStamp(UUID memberId) {
        return activeSession(memberId).map(ActiveSession::stamp);
    }
}
