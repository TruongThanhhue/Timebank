package vn.edu.timebank.identity.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import vn.edu.timebank.shared.domain.DomainException;

/** Token đặt lại mật khẩu. Chỉ lưu mã băm; token gốc chỉ nằm trong email gửi cho chủ tài khoản. */
public final class PasswordResetToken {

    public static final Duration TTL = Duration.ofMinutes(30);

    private final UUID id;
    private final UUID memberId;
    private final String tokenHash;
    private final Instant expiresAt;
    private final Instant createdAt;
    private Instant usedAt;

    private PasswordResetToken(UUID id, UUID memberId, String tokenHash,
                               Instant expiresAt, Instant usedAt, Instant createdAt) {
        this.id = id;
        this.memberId = memberId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.usedAt = usedAt;
        this.createdAt = createdAt;
    }

    public static PasswordResetToken issue(UUID id, UUID memberId, String tokenHash, Instant now) {
        return new PasswordResetToken(id, memberId, tokenHash, now.plus(TTL), null, now);
    }

    public static PasswordResetToken restore(UUID id, UUID memberId, String tokenHash,
                                             Instant expiresAt, Instant usedAt, Instant createdAt) {
        return new PasswordResetToken(id, memberId, tokenHash, expiresAt, usedAt, createdAt);
    }

    public boolean isValid(Instant now) {
        return usedAt == null && now.isBefore(expiresAt);
    }

    /** Dùng token một lần. Token đã dùng hoặc hết hạn bị từ chối. */
    public void consume(Instant now) {
        if (!isValid(now)) {
            throw DomainException.invalid("RESET_TOKEN_INVALID",
                    "Liên kết đặt lại mật khẩu không hợp lệ hoặc đã hết hạn");
        }
        usedAt = now;
    }

    public UUID id() { return id; }
    public UUID memberId() { return memberId; }
    public String tokenHash() { return tokenHash; }
    public Instant expiresAt() { return expiresAt; }
    public Instant usedAt() { return usedAt; }
    public Instant createdAt() { return createdAt; }
}
