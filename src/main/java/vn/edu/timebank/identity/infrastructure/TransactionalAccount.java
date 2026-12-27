package vn.edu.timebank.identity.infrastructure;

import java.time.Clock;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.timebank.identity.application.port.in.AccountUseCase;
import vn.edu.timebank.identity.application.port.out.MemberRepository;
import vn.edu.timebank.identity.application.port.out.ResetTokenRepository;
import vn.edu.timebank.identity.application.port.out.SecureTokens;
import vn.edu.timebank.identity.application.port.out.VerificationMailPort;
import vn.edu.timebank.identity.application.service.AccountService;

@Service
public class TransactionalAccount implements AccountUseCase {
    private final AccountService core;
    private final TransactionTemplate tx;

    public TransactionalAccount(MemberRepository members, ResetTokenRepository tokens, SecureTokens secure,
                                VerificationMailPort mail, Clock clock,
                                @Qualifier("businessTx") PlatformTransactionManager manager) {
        core = new AccountService(members, tokens, secure, mail, clock);
        tx = new TransactionTemplate(manager);
    }

    @Override public boolean emailVerified(UUID id) { return core.emailVerified(id); }
    @Override public void sendVerification(UUID id) { core.send(tx.execute(status -> core.newCode(id))); }
    @Override public void verify(String token) { tx.executeWithoutResult(status -> core.verify(token)); }
    @Override public void close(UUID id) { tx.executeWithoutResult(status -> core.close(id)); }
}
