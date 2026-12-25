package vn.edu.timebank.matching.infrastructure;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.matching.application.port.in.MatchUseCase;
import vn.edu.timebank.matching.application.port.out.MatchStore;
import vn.edu.timebank.matching.application.service.MatchService;

/** Mỗi hàm là một giao dịch, nên khóa trong invite giữ được tới lúc ghi xong. */
@Service
@Transactional("businessTx")
public class TransactionalMatch implements MatchUseCase {
    private final MatchUseCase core;

    public TransactionalMatch(MatchStore store) { core = new MatchService(store); }

    @Override public List<Map<String, Object>> jobs(UUID me, String keyword) { return core.jobs(me, keyword); }
    @Override public List<Map<String, Object>> workers(UUID me, UUID job) { return core.workers(me, job); }
    @Override public void invite(UUID me, UUID job, UUID worker) { core.invite(me, job, worker); }
    @Override public boolean openToWork(UUID me) { return core.openToWork(me); }
    @Override public void openToWork(UUID me, boolean open) { core.openToWork(me, open); }
}
