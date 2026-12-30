package vn.edu.timebank.identity.application.port.out;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import vn.edu.timebank.identity.domain.PasswordResetToken;
import vn.edu.timebank.identity.domain.PasswordResetToken.Kind;

public interface ResetTokenRepository {

    void insert(PasswordResetToken token);

    Optional<UUID> findOwner(String tokenHash);

    Optional<PasswordResetToken> lockByHash(String tokenHash);

    Optional<PasswordResetToken> lockActive(UUID memberId, Kind kind);

    void update(PasswordResetToken token);

    /** Vô hiệu hóa mọi mã chưa dùng của thành viên, cả hai loại. */
    void invalidateAllFor(UUID memberId, Instant now);

    /** Vô hiệu hóa mã chưa dùng của một loại, trước khi gửi mã mới cùng loại. */
    void invalidate(UUID memberId, Kind kind, Instant now);

    Optional<Instant> lastIssuedAt(UUID memberId, Kind kind);
}
