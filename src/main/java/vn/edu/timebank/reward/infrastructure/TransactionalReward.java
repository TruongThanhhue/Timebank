package vn.edu.timebank.reward.infrastructure;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.reward.application.port.in.RewardUseCase;
import vn.edu.timebank.reward.application.port.out.RewardRepository;
import vn.edu.timebank.reward.application.service.RewardService;

/** Mỗi hàm là một giao dịch: trừ TimeCoin, bớt kho và phát phiếu cùng thành công hoặc cùng hoàn tác. */
@Service
@Transactional("businessTx")
public class TransactionalReward implements RewardUseCase {
    private final RewardUseCase core;

    public TransactionalReward(RewardRepository rewards, Clock clock) { core = new RewardService(rewards, clock); }

    @Override public Map<String, Object> listAvailable(UUID me) { return core.listAvailable(me); }
    @Override public Map<String, Object> redeem(UUID key, UUID me, UUID reward) { return core.redeem(key, me, reward); }
    @Override public List<Map<String, Object>> myVouchers(UUID me) { return core.myVouchers(me); }
    @Override public List<Map<String, Object>> listAll() { return core.listAll(); }
    @Override public UUID add(NewReward reward) { return core.add(reward); }
    @Override public void addStock(UUID reward, int more) { core.addStock(reward, more); }
    @Override public void show(UUID reward, boolean active) { core.show(reward, active); }
    @Override public List<Map<String, Object>> vouchers(String code) { return core.vouchers(code); }
    @Override public void use(UUID admin, UUID voucher) { core.use(admin, voucher); }
    @Override public void cancel(UUID key, UUID admin, UUID voucher, String reason) { core.cancel(key, admin, voucher, reason); }
}
