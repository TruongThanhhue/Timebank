package vn.edu.timebank.identity.infrastructure;

import vn.edu.timebank.identity.application.port.in.AuthUseCase;
import vn.edu.timebank.identity.application.port.out.MailPort;
import vn.edu.timebank.identity.application.port.out.MemberRepository;
import vn.edu.timebank.identity.application.port.out.PasswordHasher;
import vn.edu.timebank.identity.application.port.out.ProfileInitializer;
import vn.edu.timebank.identity.application.port.out.ResetTokenRepository;
import vn.edu.timebank.identity.application.port.out.SecureTokens;
import vn.edu.timebank.identity.application.port.out.SessionIssuer;
import vn.edu.timebank.identity.application.service.AuthService;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.edu.timebank.shared.domain.DomainException;

/** Bọc AuthService (Java thuần) trong giao dịch. Mỗi lời gọi use case = một giao dịch. */
@Service
public class TransactionalAuth implements AuthUseCase {

    private final AuthService core;

    public TransactionalAuth(MemberRepository members, ResetTokenRepository resetTokens,
                             ProfileInitializer profiles, PasswordHasher hasher, SecureTokens secureTokens,
                             MailPort mail, SessionIssuer sessions, Clock clock) {
        // Chỉ gửi liên kết sau khi token được commit. Lỗi SMTP không làm lộ email đã đăng ký.
        MailPort afterCommit = (email, token) -> TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override public void afterCommit() {
                        try {
                            mail.sendPasswordReset(email, token);
                        } catch (RuntimeException e) {
                            System.getLogger(TransactionalAuth.class.getName()).log(
                                    System.Logger.Level.WARNING, "Không gửi được email đặt lại mật khẩu");
                        }
                    }
                });
        this.core = new AuthService(members, resetTokens, profiles, hasher, secureTokens,
                afterCommit, sessions, clock);
    }

    @Override
    @Transactional(transactionManager = "businessTx")
    public UUID register(String email, String password) {
        return core.register(email, password);
    }

    /** noRollbackFor: số lần đăng nhập sai phải được ghi lại dù use case ném lỗi. */
    @Override
    @Transactional(transactionManager = "businessTx", noRollbackFor = DomainException.class)
    public Session login(String email, String password) {
        return core.login(email, password);
    }

    @Override
    @Transactional(transactionManager = "businessTx")
    public void requestReset(String email) {
        core.requestReset(email);
    }

    @Override
    @Transactional(transactionManager = "businessTx")
    public void reset(String token, String newPassword) {
        core.reset(token, newPassword);
    }
}
