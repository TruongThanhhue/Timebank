package vn.edu.timebank.identity.application.port.out;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import vn.edu.timebank.identity.domain.PasswordResetToken;

public interface ResetTokenRepository {

    void insert(PasswordResetToken token);

    Optional<UUID> findOwner(String tokenHash);

    Optional<PasswordResetToken> lockByHash(String tokenHash);

    void update(PasswordResetToken token);

    /** Vô hiệu hóa mọi token chưa dùng của thành viên. */
    void invalidateAllFor(UUID memberId, Instant now);

    Optional<Instant> lastIssuedAt(UUID memberId);
}
