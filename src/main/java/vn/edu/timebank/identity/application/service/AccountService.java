package vn.edu.timebank.identity.application.service;

import java.time.Clock;
import java.util.UUID;
import vn.edu.timebank.identity.application.port.in.AccountUseCase;
import vn.edu.timebank.identity.application.port.out.MemberRepository;
import vn.edu.timebank.identity.application.port.out.ResetTokenRepository;
import vn.edu.timebank.identity.application.port.out.SecureTokens;
import vn.edu.timebank.identity.application.port.out.VerificationMailPort;
import vn.edu.timebank.identity.domain.Member;
import vn.edu.timebank.identity.domain.PasswordResetToken;
import vn.edu.timebank.identity.domain.PasswordResetToken.Kind;
import vn.edu.timebank.shared.domain.DomainException;

/** Mã một lần gửi qua thư: ai có mã là người đọc được hộp thư. Mã này không dùng để đổi mật khẩu được. */
public final class AccountService implements AccountUseCase {

    private final MemberRepository members;
    private final ResetTokenRepository tokens;
    private final SecureTokens secure;
    private final VerificationMailPort mail;
    private final Clock clock;

    public AccountService(MemberRepository members, ResetTokenRepository tokens, SecureTokens secure,
                          VerificationMailPort mail, Clock clock) {
        this.members = members;
        this.tokens = tokens;
        this.secure = secure;
        this.mail = mail;
        this.clock = clock;
    }

    @Override public boolean emailVerified(UUID id) { return members.emailVerified(id); }

    @Override
    public void sendVerification(UUID id) { send(newCode(id)); }

    /** Thư chờ gửi. Mã gốc chỉ nằm ở đây và trong thư, database chỉ giữ mã băm. */
    public record Letter(String email, String token) {}

    public Letter newCode(UUID id) {
        Member member = members.lockById(id).filter(Member::isActive).orElseThrow(AccountService::invalidToken);
        if (members.emailVerified(id)) {
            throw DomainException.conflict("ALREADY_VERIFIED", "Email đã được xác minh.");
        }
        var now = clock.instant();
        if (tokens.lastIssuedAt(id, Kind.VERIFY).filter(t -> now.isBefore(t.plus(AuthService.RESET_COOLDOWN))).isPresent()) {
            throw DomainException.tooManyAttempts("MAIL_COOLDOWN", "Vừa gửi email. Hãy đợi 60 giây rồi thử lại.");
        }
        tokens.invalidate(id, Kind.VERIFY, now);
        String raw = secure.newToken();
        tokens.insert(PasswordResetToken.issue(Kind.VERIFY, UUID.randomUUID(), id, secure.hash(raw), now));
        return new Letter(member.email(), raw);
    }

    /** Gọi khi giao dịch đã xong, để máy chủ thư chậm không giữ kết nối database và khóa dòng tài khoản. */
    public void send(Letter letter) {
        try {
            mail.sendVerification(letter.email(), letter.token());
        } catch (RuntimeException e) {
            throw DomainException.conflict("MAIL_FAILED", "Chưa gửi được email. Hãy thử lại sau 60 giây.");
        }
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
                .filter(t -> t.kind() == Kind.VERIFY && t.isValid(clock.instant())).orElseThrow(AccountService::invalidToken);
        stored.consume(clock.instant());
        tokens.update(stored);
        members.confirmEmail(member.id());
    }

    @Override
    public void close(UUID id) {
        members.close(id);
        tokens.invalidateAllFor(id, clock.instant());
    }

    private static DomainException invalidToken() {
        return DomainException.invalid("VERIFY_TOKEN_INVALID", "Liên kết xác minh không hợp lệ hoặc đã hết hạn");
    }
}
