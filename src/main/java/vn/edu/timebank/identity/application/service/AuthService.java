package vn.edu.timebank.identity.application.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import vn.edu.timebank.identity.application.port.in.AuthUseCase;
import vn.edu.timebank.identity.application.port.out.MailPort;
import vn.edu.timebank.identity.application.port.out.MemberRepository;
import vn.edu.timebank.identity.application.port.out.PasswordHasher;
import vn.edu.timebank.identity.application.port.out.ProfileInitializer;
import vn.edu.timebank.identity.application.port.out.ResetTokenRepository;
import vn.edu.timebank.identity.application.port.out.SecureTokens;
import vn.edu.timebank.identity.application.port.out.SessionIssuer;
import vn.edu.timebank.identity.domain.Member;
import vn.edu.timebank.identity.domain.PasswordPolicy;
import vn.edu.timebank.identity.domain.PasswordResetToken;
import vn.edu.timebank.identity.domain.PasswordResetToken.Kind;
import vn.edu.timebank.shared.domain.DomainException;

/** Nghiệp vụ xác thực. Java thuần: không import Spring hay JDBC. */
public final class AuthService implements AuthUseCase {

    private static final System.Logger LOG = System.getLogger(AuthService.class.getName());
    /** Tên hiển thị tạm cho đến khi người dùng tự đặt ở F09. */
    public static final String DEFAULT_DISPLAY_NAME = "Thành viên";
    static final Duration RESET_COOLDOWN = Duration.ofSeconds(60);

    private final MemberRepository members;
    private final ResetTokenRepository resetTokens;
    private final ProfileInitializer profiles;
    private final PasswordHasher hasher;
    private final SecureTokens secureTokens;
    private final MailPort mail;
    private final SessionIssuer sessions;
    private final Clock clock;
    /** Băm giả để đăng nhập email không tồn tại cũng tốn thời gian tương đương. */
    private final String dummyHash;

    public AuthService(MemberRepository members, ResetTokenRepository resetTokens,
                       ProfileInitializer profiles, PasswordHasher hasher, SecureTokens secureTokens,
                       MailPort mail, SessionIssuer sessions, Clock clock) {
        this.members = members;
        this.resetTokens = resetTokens;
        this.profiles = profiles;
        this.hasher = hasher;
        this.secureTokens = secureTokens;
        this.mail = mail;
        this.sessions = sessions;
        this.clock = clock;
        this.dummyHash = hasher.encode("timebank-dummy-password-1");
    }

    @Override
    public UUID register(String email, String password) {
        return save(newMember(email, password));
    }

    /** Băm mật khẩu rất chậm nên bước này chạy trước khi mở giao dịch, không giữ kết nối database. */
    public Member newMember(String email, String password) {
        String normalized = Member.normalizeEmail(email);
        PasswordPolicy.validate(password);
        if (members.findByEmail(normalized).isPresent()) {
            throw emailTaken();
        }
        return Member.register(UUID.randomUUID(), normalized, hasher.encode(password), clock.instant());
    }

    public UUID save(Member member) {
        members.insert(member);
        profiles.createDefault(member.id(), DEFAULT_DISPLAY_NAME, member.createdAt());
        return member.id();
    }

    @Override
    public Session login(String email, String password) {
        return finishLogin(checkPassword(email, password)).orElseThrow(AuthService::loginFailed);
    }

    /** Kết quả so mật khẩu, kèm mã băm đã so để nhận ra mật khẩu vừa bị đổi. */
    public record Attempt(String email, String hash, boolean matches) {}

    /** Cũng chạy trước khi mở giao dịch, giống newMember. */
    public Attempt checkPassword(String email, String password) {
        String normalized;
        try {
            normalized = Member.normalizeEmail(email);
        } catch (DomainException e) {
            throw loginFailed(); // email sai định dạng cũng trả lỗi chung
        }
        if (password == null || !PasswordPolicy.fitsBcrypt(password)) {
            throw loginFailed();
        }
        String hash = members.findByEmail(normalized).map(Member::passwordHash).orElse(dummyHash);
        return new Attempt(normalized, hash, hasher.matches(password, hash));
    }

    /** Rỗng nghĩa là sai mật khẩu. Không ném lỗi vì lần sai vừa ghi phải được lưu lại. */
    public Optional<Session> finishLogin(Attempt attempt) {
        Member member = members.lockByEmail(attempt.email()).orElseThrow(AuthService::loginFailed);
        Instant now = clock.instant();
        if (member.isLocked(now)) {
            throw DomainException.tooManyAttempts("ACCOUNT_LOCKED",
                    "Tài khoản tạm khóa do đăng nhập sai nhiều lần. Vui lòng thử lại sau");
        }
        if (!attempt.matches() || !attempt.hash().equals(member.passwordHash())) {
            member.recordFailedLogin(now);
            members.update(member);
            return Optional.empty();
        }
        if (!member.isActive()) {
            throw loginFailed();
        }
        if (member.failedAttempts() > 0 || member.lockedUntil() != null) {
            member.recordSuccessfulLogin();
            members.update(member);
        }
        SessionIssuer.IssuedSession issued = sessions.issue(member.id(), now);
        return Optional.of(new Session(member.id(), issued.accessToken(), issued.expiresAt()));
    }

    @Override
    public void requestReset(String email) {
        String normalized;
        try {
            normalized = Member.normalizeEmail(email);
        } catch (DomainException e) {
            return;
        }
        Optional<Member> found = members.lockByEmail(normalized);
        if (found.isEmpty() || !canReset(found.get())) {
            return;
        }
        Member member = found.get();
        Instant now = clock.instant();
        Optional<Instant> last = resetTokens.lastIssuedAt(member.id(), Kind.RESET);
        if (last.isPresent() && now.isBefore(last.get().plus(RESET_COOLDOWN))) {
            return; // chống spam email
        }
        resetTokens.invalidate(member.id(), Kind.RESET, now);
        String raw = secureTokens.newToken();
        resetTokens.insert(PasswordResetToken.issue(
                Kind.RESET, UUID.randomUUID(), member.id(), secureTokens.hash(raw), now));
        try {
            mail.sendPasswordReset(member.email(), raw);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "Không gửi được email đặt lại mật khẩu");
        }
    }

    @Override
    public void reset(String token, String newPassword) {
        if (token == null || token.isBlank()) {
            throw invalidResetToken();
        }
        PasswordPolicy.validate(newPassword); // kiểm tra trước khi tiêu thụ token
        // Cùng thứ tự khóa với requestReset để tránh hai giao dịch chờ nhau.
        String hash = secureTokens.hash(token);
        Member member = resetTokens.findOwner(hash).flatMap(members::lockById)
                .filter(this::canReset).orElseThrow(AuthService::invalidResetToken);
        PasswordResetToken stored = resetTokens.lockByHash(hash)
                .filter(t -> member.id().equals(t.memberId())).orElseThrow(AuthService::invalidResetToken);
        Instant now = clock.instant();
        stored.consume(now);
        member.changePassword(hasher.encode(newPassword));
        members.update(member);
        resetTokens.update(stored);
        resetTokens.invalidateAllFor(member.id(), now);
        members.confirmEmail(member.id()); // có mã trong thư nghĩa là đúng chủ email
    }

    /** Tài khoản tự hủy được mở lại bằng email. Tài khoản bị vô hiệu hóa thì không. */
    private boolean canReset(Member member) {
        return member.isActive() || members.isClosed(member.id());
    }

    public static DomainException loginFailed() {
        return DomainException.unauthenticated("INVALID_CREDENTIALS", "Email hoặc mật khẩu không đúng");
    }

    private static DomainException emailTaken() {
        return DomainException.conflict("EMAIL_TAKEN", "Email đã được đăng ký. Nếu bạn từng hủy tài khoản, hãy dùng Quên mật khẩu để mở lại");
    }

    private static DomainException invalidResetToken() {
        return DomainException.invalid("RESET_TOKEN_INVALID",
                "Liên kết đặt lại mật khẩu không hợp lệ hoặc đã hết hạn");
    }
}
