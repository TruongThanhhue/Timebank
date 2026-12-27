package vn.edu.timebank.reward.application.service;

import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import vn.edu.timebank.reward.application.port.in.RewardUseCase;
import vn.edu.timebank.reward.application.port.out.RewardRepository;
import vn.edu.timebank.reward.domain.Reward;
import vn.edu.timebank.shared.domain.VisibleText;
import static vn.edu.timebank.shared.domain.DomainException.*;

/** Luật đụng tới tiền và kho (đủ TimeCoin, còn quà, đủ lượt) nằm trong tb.redeem, vì phải khóa dòng rồi mới xét. */
public final class RewardService implements RewardUseCase {
    private final RewardRepository rewards;
    private final Clock clock;

    public RewardService(RewardRepository rewards, Clock clock) {
        this.rewards = rewards;
        this.clock = clock;
    }

    @Override public Map<String, Object> listAvailable(UUID me) {
        return Map.of("coins", rewards.coins(me), "items", rewards.available(me));
    }

    @Override public Map<String, Object> redeem(UUID key, UUID me, UUID reward) {
        rewards.redeem(key, me, reward);
        return rewards.voucher(key);                            // mã phiếu chính là khóa của yêu cầu
    }

    @Override public List<Map<String, Object>> myVouchers(UUID me) { return rewards.vouchersOf(me); }

    @Override public List<Map<String, Object>> listAll() { return rewards.all(); }

    @Override public UUID add(NewReward r) {
        var reward = new Reward(r.name(), r.description(), r.cost(), r.stock(), r.perMember(), r.expiresAt());
        reward.requireFuture(clock.instant());
        return rewards.add(reward);
    }

    @Override public void addStock(UUID reward, int more) {
        if (more < 1 || more > Reward.MAX) throw invalid("INVALID_STOCK", "Số lượng thêm phải từ 1 đến 1.000.000.");
        if (!rewards.addStock(reward, more))
            throw conflict("STOCK_REJECTED", "Không có quà này, hoặc kho sẽ vượt 1.000.000.");
    }

    @Override public void show(UUID reward, boolean active) {
        if (!rewards.show(reward, active)) throw notFound("REWARD_NOT_FOUND", "Không có quà này.");
    }

    @Override public List<Map<String, Object>> vouchers(String code) {
        return rewards.vouchers(code.replaceAll("[^0-9A-Za-z]", "").toUpperCase(Locale.ROOT));
    }

    @Override public void use(UUID admin, UUID voucher) {
        if (!rewards.use(admin, voucher))
            throw conflict("VOUCHER_CLOSED", "Phiếu này đã trao quà hoặc đã hủy.");
    }

    @Override public void cancel(UUID key, UUID admin, UUID voucher, String reason) {
        String text = reason == null ? "" : reason.strip();
        int length = text.codePointCount(0, text.length());
        if (length < 10 || length > 500 || !VisibleText.ok(text))
            throw invalid("INVALID_REASON", "Lý do cần từ 10 đến 500 ký tự.");
        rewards.cancel(key, admin, voucher, text);
    }
}
