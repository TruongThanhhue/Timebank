package vn.edu.timebank.identity.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import vn.edu.timebank.shared.domain.DomainException;

/** Tài khoản đăng nhập. Chỉ giữ thông tin xác thực; thông tin hiển thị nằm ở hồ sơ (F09). */
public final class Member {

    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    private static final int MAX_EMAIL_LENGTH = 254;
    private static final Pattern EMAIL =
            Pattern.compile("^[a-z0-9._%+-]+@[a-z0-9-]+(\\.[a-z0-9-]+)*\\.[a-z]{2,}$");

    private final UUID id;
    private final String email;
    private String passwordHash;
    private boolean active;
    private int failedAttempts;
    private Instant lockedUntil;
    private final Instant createdAt;

    private Member(UUID id, String email, String passwordHash, boolean active,
                   int failedAttempts, Instant lockedUntil, Instant createdAt) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.active = active;
        this.failedAttempts = failedAttempts;
        this.lockedUntil = lockedUntil;
        this.createdAt = createdAt;
    }

    public static Member register(UUID id, String email, String passwordHash, Instant now) {
        return new Member(id, normalizeEmail(email), requireHash(passwordHash), true, 0, null, now);
    }

    /** Dùng cho repository khi đọc từ database; không kiểm tra lại quy tắc đăng ký. */
    public static Member restore(UUID id, String email, String passwordHash, boolean active,
                                 int failedAttempts, Instant lockedUntil, Instant createdAt) {
        return new Member(id, email, passwordHash, active, failedAttempts, lockedUntil, createdAt);
    }

    /** Chuẩn hóa email (bỏ khoảng trắng, chữ thường) và kiểm tra định dạng. */
    public static String normalizeEmail(String raw) {
        if (raw == null) {
            throw DomainException.invalid("INVALID_EMAIL", "Email không hợp lệ");
        }
        String e = raw.trim().toLowerCase(Locale.ROOT);
        if (e.isEmpty() || e.length() > MAX_EMAIL_LENGTH || !EMAIL.matcher(e).matches()) {
            throw DomainException.invalid("INVALID_EMAIL", "Email không hợp lệ");
        }
        return e;
    }

    private static String requireHash(String hash) {
        if (hash == null || hash.isBlank()) {
            throw new IllegalArgumentException("passwordHash is required");
        }
        return hash;
    }

    public UUID id() { return id; }
    public String email() { return email; }
    public String passwordHash() { return passwordHash; }
    public boolean isActive() { return active; }
    public int failedAttempts() { return failedAttempts; }
    public Instant lockedUntil() { return lockedUntil; }
    public Instant createdAt() { return createdAt; }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }

    /** Đổi mật khẩu (đã băm). Đồng thời mở khóa vì chủ tài khoản đã chứng minh quyền sở hữu qua email. */
    public void changePassword(String newHash) {
        this.passwordHash = requireHash(newHash);
        this.failedAttempts = 0;
        this.lockedUntil = null;
    }

    public void recordFailedLogin(Instant now) {
        if (lockedUntil != null && !now.isBefore(lockedUntil)) { // hết hạn khóa: đếm lại từ đầu
            failedAttempts = 0;
            lockedUntil = null;
        }
        failedAttempts++;
        if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
            lockedUntil = now.plus(LOCK_DURATION);
        }
    }

    public void recordSuccessfulLogin() {
        failedAttempts = 0;
        lockedUntil = null;
    }
}
