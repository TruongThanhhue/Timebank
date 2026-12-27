package vn.edu.timebank.reward.adapter.in.web;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.reward.application.port.in.RewardUseCase;

/** F05 phía thành viên: xem quà, đổi quà, xem phiếu của mình. */
@RestController
@RequestMapping("/api/v1/rewards")
public class RewardController {
    private final RewardUseCase rewards;

    public RewardController(RewardUseCase rewards) { this.rewards = rewards; }

    private static UUID me(Principal user) { return UUID.fromString(user.getName()); }

    @GetMapping
    public Map<String, Object> list(Principal user) { return rewards.listAvailable(me(user)); }

    /** Bấm lại vì mất mạng thì gửi cùng Idempotency-Key, máy chủ trả lại phiếu cũ chứ không trừ lần hai. */
    @PostMapping("/{id}/redeem") @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> redeem(Principal user, @RequestHeader("Idempotency-Key") UUID key, @PathVariable UUID id) {
        return rewards.redeem(key, me(user), id);
    }

    @GetMapping("/mine")
    public List<Map<String, Object>> mine(Principal user) { return rewards.myVouchers(me(user)); }
}
