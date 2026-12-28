package vn.edu.timebank.job.adapter.out.ledger;

import java.util.UUID;
import org.springframework.stereotype.Component;
import vn.edu.timebank.job.application.port.out.JobBudget;
import vn.edu.timebank.ledger.application.port.in.StatementUseCase;

@Component
public class LedgerJobBudget implements JobBudget {
    private final StatementUseCase wallets;
    public LedgerJobBudget(StatementUseCase wallets) { this.wallets=wallets; }

    // Cùng luật với tb.hold: ví đang âm phải trả nợ trước khi thuê, còn lại được âm tới hạn mức.
    @Override public long canPay(UUID employer) {
        var wallet=wallets.wallet(employer);
        return wallet.balance()<0 ? 0 : wallet.balance()+wallet.creditLimit();
    }
}
