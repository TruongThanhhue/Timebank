package vn.edu.timebank.identity.domain;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import vn.edu.timebank.shared.domain.DomainException;

/** Tài khoản đăng nhập. Chỉ giữ thông tin xác thực; thông tin hiển thị nằm ở hồ sơ (F09). */
public final class Member {

    private static final int MAX_EMAIL_LENGTH = 254;
    private static final Pattern EMAIL =
            Pattern.compile("^[a-z0-9._%+-]+@[a-z0-9-]+(\\.[a-z0-9-]+)*\\.[a-z]{2,}$");

    private final UUID id;
    private final String email;
    private String passwordHash;
    private final boolean active;
    private final Instant createdAt;
    private final Role role;

    private Member(UUID id, String email, String passwordHash, boolean active, Instant createdAt, Role role) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.active = active;
        this.createdAt = createdAt;
        this.role = role;
    }

    public static Member register(UUID id, String email, String passwordHash, Instant now) {
        // Tài khoản mới luôn là USER: không có tham số vai trò nên không ai chọn được lúc đăng ký.
        return new Member(id, normalizeEmail(email), requireHash(passwordHash), true, now, Role.USER);
    }

    /** Dùng cho repository khi đọc từ database; không kiểm tra lại quy tắc đăng ký. */
    public static Member restore(UUID id, String email, String passwordHash, boolean active,
                                 Instant createdAt, Role role) {
        return new Member(id, email, passwordHash, active, createdAt, role);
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
    public Instant createdAt() { return createdAt; }
    /** Chỉ đọc. Vai trò chỉ đổi bằng ops/promote-admin.sql; dấu phiên do trigger trong database xoay. */
    public Role role() { return role; }

    /** Đổi mật khẩu (đã băm). */
    public void changePassword(String newHash) {
        this.passwordHash = requireHash(newHash);
    }
}
