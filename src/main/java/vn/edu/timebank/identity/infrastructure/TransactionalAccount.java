package vn.edu.timebank.identity.infrastructure;

import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.identity.application.port.in.AccountUseCase;
import vn.edu.timebank.identity.application.port.out.MemberRepository;
import vn.edu.timebank.identity.application.port.out.ResetTokenRepository;
import vn.edu.timebank.identity.application.port.out.SecureTokens;
import vn.edu.timebank.identity.application.port.out.VerificationMailPort;
import vn.edu.timebank.identity.application.service.AccountService;

@Service
@Transactional("businessTx")
public class TransactionalAccount implements AccountUseCase {
    private final AccountService core;

    public TransactionalAccount(MemberRepository members, ResetTokenRepository tokens, SecureTokens secure,
                                VerificationMailPort mail, Clock clock) {
        core = new AccountService(members, tokens, secure, mail, clock);
    }

    @Override public boolean emailVerified(UUID id) { return core.emailVerified(id); }
    @Override public void sendVerification(UUID id) { core.sendVerification(id); }
    @Override public void verify(String token) { core.verify(token); }
    @Override public void close(UUID id) { core.close(id); }
}
