package vn.edu.timebank.identity.application.service;

import java.time.Clock;
import java.util.UUID;
import vn.edu.timebank.identity.application.port.in.AccountUseCase;
import vn.edu.timebank.identity.application.port.out.MemberRepository;
import vn.edu.timebank.identity.application.port.out.PasswordHasher;
import vn.edu.timebank.identity.application.port.out.ResetTokenRepository;
import vn.edu.timebank.identity.application.port.out.SecureTokens;
import vn.edu.timebank.identity.application.port.out.VerificationMailPort;
import vn.edu.timebank.identity.domain.Member;
import vn.edu.timebank.identity.domain.PasswordPolicy;
import vn.edu.timebank.identity.domain.PasswordResetToken;
import vn.edu.timebank.identity.domain.PasswordResetToken.Kind;
import vn.edu.timebank.shared.domain.AttemptLimiter;
import vn.edu.timebank.shared.domain.DomainException;

/** Mã một lần gửi qua thư: ai có mã là người đọc được hộp thư. Mã này không dùng để đổi mật khẩu được. */
public final class AccountService implements AccountUseCase {

    private static final System.Logger LOG = System.getLogger(AccountService.class.getName());
    private final MemberRepository members;
    private final ResetTokenRepository tokens;
    private final SecureTokens secure;
    private final EmailOtp otp;
    private final VerificationMailPort mail;
    private final PasswordHasher hasher;
    private final Clock clock;
    private final AttemptLimiter wrongPasswords;

    public AccountService(MemberRepository members, ResetTokenRepository tokens, SecureTokens secure,
                          VerificationMailPort mail, PasswordHasher hasher, Clock clock) {
        this.members = members;
        this.tokens = tokens;
        this.secure = secure;
        this.otp = new EmailOtp(tokens, clock, secure);
        this.mail = mail;
        this.hasher = hasher;
        this.clock = clock;
        this.wrongPasswords = new AttemptLimiter(AuthService.MAX_WRONG_PER_EMAIL, AuthService.WRONG_WINDOW, clock);
    }

    @Override public void presence(UUID id, boolean online) { members.presence(id, online); }

    @Override
    public Status status(UUID id) {
        String email = members.findById(id).map(Member::email).orElseThrow(AccountService::invalidToken);
        return new Status(email, members.emailVerified(id), members.newEmail(id));
    }

    @Override
    public void sendVerification(UUID id) { send(newCode(id)); }

    /** Thư chờ gửi. Mã gốc chỉ nằm ở đây và trong thư, database chỉ giữ mã băm. */
    public record Letter(String email, String code, Kind kind) {}

    public Letter newCode(UUID id) {
        Member member = members.lockById(id).filter(Member::isActive).orElseThrow(AccountService::invalidToken);
        if (members.emailVerified(id)) {
            throw DomainException.conflict("ALREADY_VERIFIED", "Email đã được xác minh.");
        }
        return issue(id, Kind.VERIFY, member.email());
    }

    private Letter issue(UUID id, Kind kind, String email) {
        var now = clock.instant();
        if (tokens.lastIssuedAt(id, kind).filter(t -> now.isBefore(t.plus(AuthService.RESET_COOLDOWN))).isPresent()) {
            throw DomainException.tooManyAttempts("MAIL_COOLDOWN", "Vừa gửi email. Hãy đợi 60 giây rồi thử lại.");
        }
        tokens.invalidate(id, kind, now);
        return new Letter(email, otp.issue(id, kind, email), kind);
    }

    @Override
    public void changeEmail(UUID id, String password, String newEmail) {
        checkPassword(id, password);
        send(newEmailCode(id, newEmail));
    }

    public Letter newEmailCode(UUID id, String newEmail) {
        Member member = members.lockById(id).filter(Member::isActive).orElseThrow(AccountService::invalidToken);
        String email = Member.normalizeEmail(newEmail);
        if (email.equals(member.email())) {
            throw DomainException.invalid("SAME_EMAIL", "Đây đang là email của bạn.");
        }
        if (members.findByEmail(email).isPresent()) {
            throw DomainException.conflict("EMAIL_TAKEN", "Email này đã có tài khoản khác dùng.");
        }
        Letter letter = issue(id, Kind.EMAIL, email);
        members.saveNewEmail(id, email);
        return letter;
    }

    @Override
    public void changePassword(UUID id, String oldPassword, String newPassword) {
        savePassword(checkPassword(id, oldPassword), newPassword(oldPassword, newPassword));
    }

    /** Băm mật khẩu rất chậm nên hai bước này chạy trước khi mở giao dịch, giống AuthService. */
    public Member checkPassword(UUID id, String password) {
        Member member = members.findById(id).filter(Member::isActive).orElseThrow(AccountService::invalidToken);
        if (!wrongPasswords.take(id.toString())) {
            throw DomainException.tooManyAttempts("TOO_MANY_LOGINS", "Bạn đã nhập sai mật khẩu nhiều lần. Hãy thử lại sau 15 phút.");
        }
        if (password == null || !PasswordPolicy.fitsBcrypt(password) || !hasher.matches(password, member.passwordHash())) {
            throw DomainException.invalid("WRONG_PASSWORD", "Mật khẩu hiện tại không đúng.");
        }
        wrongPasswords.clear(id.toString());
        return member;
    }

    public String newPassword(String oldPassword, String newPassword) {
        PasswordPolicy.validate(newPassword);
        if (newPassword.equals(oldPassword)) {
            throw DomainException.invalid("SAME_PASSWORD", "Mật khẩu mới phải khác mật khẩu hiện tại.");
        }
        return hasher.encode(newPassword);
    }

    /** Khóa dòng rồi so lại mã băm, vì mật khẩu có thể vừa được đặt lại ở nơi khác. */
    public void savePassword(Member checked, String hash) {
        Member member = members.lockById(checked.id())
                .filter(m -> m.isActive() && m.passwordHash().equals(checked.passwordHash())).orElseThrow(AccountService::invalidToken);
        member.changePassword(hash);
        members.update(member);
        tokens.invalidateAllFor(member.id(), clock.instant());
    }

    /** Gọi khi giao dịch đã xong, để máy chủ thư chậm không giữ kết nối database và khóa dòng tài khoản. */
    public void send(Letter letter) {
        try {
            if (letter.kind() == Kind.EMAIL) mail.sendEmailChange(letter.email(), letter.code());
            else mail.sendVerification(letter.email(), letter.code());
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "Không gửi được email xác minh (" + e.getClass().getSimpleName() + ")");
            throw DomainException.conflict("MAIL_FAILED", "Chưa gửi được email. Hãy thử lại sau 60 giây.");
        }
    }

    @Override
    public void verifyOtp(String email, String code) {
        String address = Member.normalizeEmail(email);
        Member member = members.lockByEmail(address).filter(Member::isActive)
                .orElseThrow(() -> EmailOtp.invalid(Kind.VERIFY));
        finishVerification(member, otp.check(member.id(), Kind.VERIFY, address, code));
    }

    @Override
    public void confirmChange(UUID id, String code) {
        Member member = members.lockById(id).filter(Member::isActive)
                .orElseThrow(() -> EmailOtp.invalid(Kind.EMAIL));
        finishVerification(member, otp.check(id, Kind.EMAIL, members.newEmail(id), code));
    }

    @Override public void resendChange(UUID id) { send(reissueChange(id)); }

    public Letter reissueChange(UUID id) {
        members.lockById(id).filter(Member::isActive).orElseThrow(AccountService::invalidToken);
        String pending = members.newEmail(id);
        if (pending == null) throw DomainException.invalid("NO_NEW_EMAIL", "Hãy nhập địa chỉ email mới trước.");
        return issue(id, Kind.EMAIL, pending);
    }

    @Override
    public void verify(String token) {
        if (token == null || token.isBlank()) {
            throw invalidToken();
        }
        String hash = secure.hash(token);
        Member member = tokens.findOwner(hash).flatMap(members::lockById)
                .filter(Member::isActive).orElseThrow(AccountService::invalidToken);
        PasswordResetToken stored = tokens.lockByHash(hash)
                .filter(t -> t.kind() != Kind.RESET && t.isValid(clock.instant())).orElseThrow(AccountService::invalidToken);
        finishVerification(member, stored);
    }

    private void finishVerification(Member member, PasswordResetToken stored) {
        stored.consume(clock.instant());
        tokens.update(stored);
        if (stored.kind() == Kind.VERIFY) {
            members.confirmEmail(member.id());
            return;
        }
        members.changeEmail(member.id());
        tokens.invalidateAllFor(member.id(), clock.instant()); // thư đã gửi tới hộp thư cũ không còn dùng được
    }

    @Override
    public void close(UUID id) {
        if (members.lockById(id).filter(m -> m.role() == vn.edu.timebank.identity.domain.Role.ADMIN).isPresent()) {
            throw DomainException.forbidden("ADMIN_SELF_DELETE", "Hãy nhờ một quản trị viên khác xóa tài khoản quản trị.");
        }
        members.close(id);
        tokens.invalidateAllFor(id, clock.instant());
    }

    private static DomainException invalidToken() {
        return DomainException.invalid("VERIFY_TOKEN_INVALID", "Liên kết xác minh không hợp lệ hoặc đã hết hạn");
    }
}
