package vn.edu.timebank.identity.infrastructure;

import java.time.Clock;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.timebank.identity.application.port.in.AccountUseCase;
import vn.edu.timebank.identity.application.port.out.MemberRepository;
import vn.edu.timebank.identity.application.port.out.PasswordHasher;
import vn.edu.timebank.identity.application.port.out.ResetTokenRepository;
import vn.edu.timebank.identity.application.port.out.SecureTokens;
import vn.edu.timebank.identity.application.port.out.VerificationMailPort;
import vn.edu.timebank.identity.application.service.AccountService;

@Service
public class TransactionalAccount implements AccountUseCase {
    private final AccountService core;
    private final TransactionTemplate tx;

    public TransactionalAccount(MemberRepository members, ResetTokenRepository tokens, SecureTokens secure,
                                VerificationMailPort mail, PasswordHasher hasher, Clock clock,
                                @Qualifier("businessTx") PlatformTransactionManager manager) {
        core = new AccountService(members, tokens, secure, mail, hasher, clock);
        tx = new TransactionTemplate(manager);
    }

    @Override public Status status(UUID id) { return core.status(id); }
    @Override public void presence(UUID id, boolean online) { core.presence(id, online); }
    @Override public void changeEmail(UUID id, String password, String newEmail) {
        core.checkPassword(id, password);
        core.send(tx.execute(status -> core.newEmailCode(id, newEmail)));
    }
    @Override public void changePassword(UUID id, String oldPassword, String newPassword) {
        var checked = core.checkPassword(id, oldPassword);
        String hash = core.newPassword(oldPassword, newPassword);
        tx.executeWithoutResult(status -> core.savePassword(checked, hash));
    }
    @Override public void sendVerification(UUID id) { core.send(tx.execute(status -> core.newCode(id))); }
    @Override public void verifyOtp(String email, String otp) { tx.executeWithoutResult(status -> core.verifyOtp(email, otp)); }
    @Override public void confirmChange(UUID id, String otp) { tx.executeWithoutResult(status -> core.confirmChange(id, otp)); }
    @Override public void resendChange(UUID id) { core.send(tx.execute(status -> core.reissueChange(id))); }
    @Override public void verify(String token) { tx.executeWithoutResult(status -> core.verify(token)); }
    @Override public void close(UUID id) { tx.executeWithoutResult(status -> core.close(id)); }
}
