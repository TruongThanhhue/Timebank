package vn.edu.timebank.identity.application.service;

import java.time.Clock;
import java.util.UUID;
import vn.edu.timebank.identity.application.port.out.SecureTokens;
import vn.edu.timebank.identity.application.port.out.ResetTokenRepository;
import vn.edu.timebank.identity.domain.PasswordResetToken;
import vn.edu.timebank.identity.domain.PasswordResetToken.Kind;
import vn.edu.timebank.shared.domain.AttemptLimiter;
import vn.edu.timebank.shared.domain.DomainException;

/** Caller holds the member row lock until the transaction finishes.
 * The key and attempt budget share a lifetime. A server restart requires a fresh OTP. */
final class EmailOtp {
    private final SecureTokens secure;
    private final AttemptLimiter attempts;
    private final ResetTokenRepository tokens;
    private final Clock clock;

    EmailOtp(ResetTokenRepository tokens, Clock clock, SecureTokens secure) {
        this.secure = secure;
        this.tokens = tokens;
        this.clock = clock;
        this.attempts = new AttemptLimiter(5, PasswordResetToken.TTL, clock);
    }

    private static String payload(UUID id, UUID member, Kind kind, String email, String code) {
        return id + "|" + member + "|" + kind + "|" + email + "|" + code;
    }

    String issue(UUID member, Kind kind, String email) {
        UUID id = UUID.randomUUID();
        String code = secure.newOtp();
        String hash = secure.otpProof(payload(id, member, kind, email, code));
        tokens.insert(PasswordResetToken.issue(kind, id, member, hash, clock.instant()));
        return code;
    }

    PasswordResetToken check(UUID member, Kind kind, String email, String code) {
        if (email == null || code == null || !code.matches("[0-9]{6}")) throw invalid(kind);
        var stored = tokens.lockActive(member, kind)
                .filter(t -> t.isValid(clock.instant())).orElseThrow(() -> invalid(kind));
        if (!attempts.take(stored.id().toString())) {
            throw DomainException.tooManyAttempts("OTP_LIMIT", "Đã nhập sai 5 lần. Hãy yêu cầu mã OTP mới.");
        }
        if (!secure.matchesOtp(payload(stored.id(), member, kind, email, code), stored.tokenHash())) throw invalid(kind);
        return stored;
    }

    static DomainException invalid(Kind kind) {
        return DomainException.invalid(kind == Kind.RESET ? "RESET_TOKEN_INVALID" : "VERIFY_TOKEN_INVALID",
                "Mã OTP không đúng, đã dùng hoặc đã hết hạn. Hãy kiểm tra email và mã mới nhất.");
    }
}
