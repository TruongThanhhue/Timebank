package vn.edu.timebank.reward.adapter.in.web;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.reward.application.port.in.RewardUseCase;
import vn.edu.timebank.reward.application.port.in.RewardUseCase.NewReward;

/** F05 phía quản trị viên: thêm quà, thêm hàng, ẩn hoặc hiện quà, trao quà theo phiếu, hủy phiếu. */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class RewardAdminController {
    record Created(UUID id) {}
    record Stock(int add) {}
    record Visible(boolean active) {}
    record Cancel(String reason) {}

    private final RewardUseCase rewards;

    public RewardAdminController(RewardUseCase rewards) { this.rewards = rewards; }

    private static UUID admin(Principal user) { return UUID.fromString(user.getName()); }

    @GetMapping("/rewards")
    public List<Map<String, Object>> list() { return rewards.listAll(); }

    @PostMapping("/rewards") @ResponseStatus(HttpStatus.CREATED)
    public Created add(@RequestBody NewReward body) { return new Created(rewards.add(body)); }

    @PostMapping("/rewards/{id}/stock") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addStock(@PathVariable UUID id, @RequestBody Stock body) { rewards.addStock(id, body.add()); }

    @PutMapping("/rewards/{id}/active") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void show(@PathVariable UUID id, @RequestBody Visible body) { rewards.show(id, body.active()); }

    @GetMapping("/redemptions")
    public List<Map<String, Object>> vouchers(@RequestParam(defaultValue = "") String code) { return rewards.vouchers(code); }

    @PostMapping("/redemptions/{id}/use") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void use(Principal user, @PathVariable UUID id) { rewards.use(admin(user), id); }

    @PostMapping("/redemptions/{id}/cancel") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(Principal user, @RequestHeader("Idempotency-Key") UUID key, @PathVariable UUID id,
                       @RequestBody Cancel body) {
        rewards.cancel(key, admin(user), id, body.reason());
    }
}
