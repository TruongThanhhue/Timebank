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
import vn.edu.timebank.identity.domain.Profile;
import vn.edu.timebank.identity.domain.Role;
import vn.edu.timebank.identity.domain.PasswordResetToken;
import vn.edu.timebank.identity.domain.PasswordResetToken.Kind;
import vn.edu.timebank.shared.domain.AttemptLimiter;
import vn.edu.timebank.shared.domain.DomainException;

/** Nghiệp vụ xác thực. Java thuần: không import Spring hay JDBC. */
public final class AuthService implements AuthUseCase {

    private static final System.Logger LOG = System.getLogger(AuthService.class.getName());
    /** Tên hiển thị tạm cho đến khi người dùng tự đặt ở F09. */
    public static final String DEFAULT_DISPLAY_NAME = "Thành viên";
    static final Duration RESET_COOLDOWN = Duration.ofSeconds(60);
    /** Số lần đăng nhập sai trong 15 phút của một IP: vào một email, và vào mọi email. */
    public static final int MAX_WRONG_PER_EMAIL = 5, MAX_WRONG_PER_IP = 100;
    public static final Duration WRONG_WINDOW = Duration.ofMinutes(15);

    private final MemberRepository members;
    private final ResetTokenRepository resetTokens;
    private final ProfileInitializer profiles;
    private final PasswordHasher hasher;
    private final SecureTokens secureTokens;
    private final EmailOtp otp;
    private final MailPort mail;
    private final SessionIssuer sessions;
    private final Clock clock;
    // Chặn người thử chứ không khóa tài khoản: nếu khóa tài khoản thì ai cũng khóa được tài khoản của người khác.
    private final AttemptLimiter wrongPerEmail, wrongPerIp;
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
        this.otp = new EmailOtp(resetTokens, clock, secureTokens);
        this.mail = mail;
        this.sessions = sessions;
        this.clock = clock;
        this.wrongPerEmail = new AttemptLimiter(MAX_WRONG_PER_EMAIL, WRONG_WINDOW, clock);
        this.wrongPerIp = new AttemptLimiter(MAX_WRONG_PER_IP, WRONG_WINDOW, clock);
        this.dummyHash = hasher.encode("timebank-dummy-password-1");
    }

    @Override
    public UUID register(String email, String password) {
        return save(newMember(email, password));
    }

    @Override
    public UUID createAdmin(UUID actorId, String email, String displayName) {
        if (actorId == null || members.findById(actorId)
                .filter(m -> m.isActive() && m.role() == Role.ADMIN).isEmpty()) {
            throw adminRequired();
        }
        String address = Member.normalizeEmail(email);
        String name = Profile.validateDisplayName(displayName);
        if (members.findByEmail(address).isPresent()) {
            throw DomainException.conflict("EMAIL_TAKEN", "Email đã có tài khoản. Hãy dùng một email khác.");
        }
        UUID id = UUID.randomUUID();
        // Không cấp mật khẩu dùng chung. Chỉ chủ hộp thư mới đặt được mật khẩu qua Quên mật khẩu.
        if (!members.insertAdmin(actorId, id, address, hasher.encode(secureTokens.newToken()))) {
            throw adminRequired();
        }
        profiles.createDefault(id, name, clock.instant());
        return id;
    }

    private static DomainException adminRequired() {
        return DomainException.forbidden("ADMIN_REQUIRED", "Chỉ quản trị viên đang hoạt động được tạo quản trị viên mới.");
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
    public Session login(String email, String password, String ip) {
        return finishLogin(checkPassword(email, password, ip));
    }

    /** Cũng chạy trước khi mở giao dịch, giống newMember. Email có thật hay không đều được đếm và trả lời như nhau. */
    public Member checkPassword(String email, String password, String ip) {
        String normalized;
        try {
            normalized = Member.normalizeEmail(email);
        } catch (DomainException e) {
            throw loginFailed(); // email sai định dạng cũng trả lỗi chung
        }
        if (password == null || !PasswordPolicy.fitsBcrypt(password)) {
            throw loginFailed();
        }
        String pair = normalized + " " + ip + " ";
        if (!wrongPerIp.take(ip) || !wrongPerEmail.take(pair)) {
            throw DomainException.tooManyAttempts("TOO_MANY_LOGINS",
                    "Bạn đã đăng nhập sai nhiều lần. Hãy thử lại sau 15 phút hoặc dùng Quên mật khẩu");
        }
        Optional<Member> member = members.findByEmail(normalized);
        boolean matches = hasher.matches(password, member.map(Member::passwordHash).orElse(dummyHash));
        if (matches && member.filter(m -> !m.isActive() && !members.isClosed(m.id())).isPresent()) { // đúng mật khẩu mới được biết là bị khóa
            throw DomainException.unauthenticated("ACCOUNT_LOCKED", "Tài khoản đã bị quản trị viên khóa vì vi phạm quy định.");
        }
        if (!matches || member.filter(Member::isActive).isEmpty()) {
            throw loginFailed();
        }
        wrongPerIp.giveBack(ip);
        wrongPerEmail.clear(pair);
        return member.get();
    }

    /** Khóa dòng rồi so lại, vì mật khẩu có thể vừa bị đổi hoặc tài khoản vừa bị hủy. */
    public Session finishLogin(Member checked) {
        Member member = members.lockById(checked.id())
                .filter(m -> m.isActive() && m.passwordHash().equals(checked.passwordHash()))
                .orElseThrow(AuthService::loginFailed);
        SessionIssuer.IssuedSession issued = sessions.issue(member.id(), clock.instant());
        return new Session(member.id(), issued.accessToken(), issued.expiresAt());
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
        String raw = otp.issue(member.id(), Kind.RESET, member.email());
        try {
            mail.sendPasswordReset(member.email(), raw);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "Không gửi được email đặt lại mật khẩu");
        }
    }

    @Override
    public void resetOtp(String email, String code, String newPassword) {
        PasswordPolicy.validate(newPassword);
        String address = Member.normalizeEmail(email);
        Member member = members.lockByEmail(address).filter(this::canReset)
                .orElseThrow(() -> EmailOtp.invalid(Kind.RESET));
        finishReset(member, otp.check(member.id(), Kind.RESET, address, code), newPassword);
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
                .filter(t -> t.kind() == Kind.RESET && member.id().equals(t.memberId())) // mã xác minh email không đổi được mật khẩu
                .orElseThrow(AuthService::invalidResetToken);
        finishReset(member, stored, newPassword);
    }

    private void finishReset(Member member, PasswordResetToken stored, String newPassword) {
        Instant now = clock.instant();
        stored.consume(now);
        member.changePassword(hasher.encode(newPassword));
        members.update(member);
        resetTokens.update(stored);
        resetTokens.invalidateAllFor(member.id(), now);
        members.confirmEmail(member.id()); // có mã trong thư nghĩa là đúng chủ email
        wrongPerEmail.clear(member.email() + " "); // chủ tài khoản đăng nhập lại được ngay
    }

    /** Tài khoản tự hủy được mở lại bằng email. Tài khoản bị vô hiệu hóa thì không. */
    private boolean canReset(Member member) {
        return member.isActive() || members.isClosed(member.id());
    }

    private static DomainException loginFailed() {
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
