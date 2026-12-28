package vn.edu.timebank.identity.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import vn.edu.timebank.shared.domain.DomainException;

/** Mã một lần gửi qua email. Chỉ lưu mã băm; mã gốc chỉ nằm trong email gửi cho chủ tài khoản. */
public final class PasswordResetToken {

    /** Thư nào: đặt lại mật khẩu, xác minh email hay đổi sang email mới. Mã mới chỉ thay mã cũ cùng loại. */
    public enum Kind { RESET, VERIFY, EMAIL }

    public static final Duration TTL = Duration.ofMinutes(30);

    private final Kind kind;
    private final UUID id;
    private final UUID memberId;
    private final String tokenHash;
    private final Instant expiresAt;
    private final Instant createdAt;
    private Instant usedAt;

    private PasswordResetToken(Kind kind, UUID id, UUID memberId, String tokenHash,
                               Instant expiresAt, Instant usedAt, Instant createdAt) {
        this.kind = kind;
        this.id = id;
        this.memberId = memberId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.usedAt = usedAt;
        this.createdAt = createdAt;
    }

    public static PasswordResetToken issue(Kind kind, UUID id, UUID memberId, String tokenHash, Instant now) {
        return new PasswordResetToken(kind, id, memberId, tokenHash, now.plus(TTL), null, now);
    }

    public static PasswordResetToken restore(Kind kind, UUID id, UUID memberId, String tokenHash,
                                             Instant expiresAt, Instant usedAt, Instant createdAt) {
        return new PasswordResetToken(kind, id, memberId, tokenHash, expiresAt, usedAt, createdAt);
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

    public Kind kind() { return kind; }
    public UUID id() { return id; }
    public UUID memberId() { return memberId; }
    public String tokenHash() { return tokenHash; }
    public Instant expiresAt() { return expiresAt; }
    public Instant usedAt() { return usedAt; }
    public Instant createdAt() { return createdAt; }
}
