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
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Bọc AuthService (Java thuần) trong giao dịch. Mỗi lời gọi use case = một giao dịch. */
@Service
public class TransactionalAuth implements AuthUseCase {

    private final AuthService core;
    private final TransactionTemplate tx;

    public TransactionalAuth(MemberRepository members, ResetTokenRepository resetTokens,
                             ProfileInitializer profiles, PasswordHasher hasher, SecureTokens secureTokens,
                             MailPort mail, SessionIssuer sessions, Clock clock,
                             @Qualifier("businessTx") PlatformTransactionManager manager) {
        tx = new TransactionTemplate(manager);
        // Gửi thư sau khi mã đã được lưu, ở luồng riêng: người gửi yêu cầu không phải chờ máy chủ thư,
        // nên không thể nhìn thời gian phản hồi mà đoán email nào có thật.
        MailPort afterCommit = (email, token) -> TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override public void afterCommit() { Thread.startVirtualThread(() -> send(mail, email, token)); }
                });
        this.core = new AuthService(members, resetTokens, profiles, hasher, secureTokens,
                afterCommit, sessions, clock);
    }

    private static void send(MailPort mail, String email, String token) {
        try {
            mail.sendPasswordReset(email, token);
        } catch (RuntimeException e) {
            System.getLogger(TransactionalAuth.class.getName()).log(System.Logger.Level.WARNING,
                    "Không gửi được email đặt lại mật khẩu (" + e.getClass().getSimpleName() + ")");
        }
    }

    // Hai hàm dưới băm mật khẩu trước rồi mới mở giao dịch, để nhiều lần đăng nhập không chiếm hết kết nối.
    @Override
    public UUID register(String email, String password) {
        var member = core.newMember(email, password);
        return tx.execute(status -> core.save(member));
    }

    @Override
    @Transactional(transactionManager = "businessTx")
    public UUID createAdmin(UUID actorId, String email, String displayName) {
        return core.createAdmin(actorId, email, displayName);
    }

    @Override
    public Session login(String email, String password, String ip) {
        var member = core.checkPassword(email, password, ip);
        return tx.execute(status -> core.finishLogin(member));
    }

    @Override
    @Transactional(transactionManager = "businessTx")
    public void requestReset(String email) {
        core.requestReset(email);
    }

    @Override
    @Transactional(transactionManager = "businessTx")
    public void resetOtp(String email, String otp, String newPassword) {
        core.resetOtp(email, otp, newPassword);
    }

    @Override
    @Transactional(transactionManager = "businessTx")
    public void reset(String token, String newPassword) {
        core.reset(token, newPassword);
    }
}
