package vn.edu.timebank.identity.application.port.out;

import java.util.Optional;
import java.util.UUID;

/** Dấu phiên hiện tại của tài khoản đang hoạt động. */
public interface SessionRegistry {
    Optional<UUID> activeStamp(UUID memberId);
}
