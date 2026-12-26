package vn.edu.timebank.community.adapter.in.web;

import java.security.Principal;
import java.util.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.community.application.port.in.RewardUseCase;

@RestController
@RequestMapping("/api/v1")
public class RewardController {
    public record Ruling(long award, String reason) {}
    private final RewardUseCase app;
    public RewardController(RewardUseCase app) { this.app = app; }
    private static UUID actor(Principal user) { return UUID.fromString(user.getName()); }

    public record Reversal(UUID transactionId, String reason) {}
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/reversals")
    public void reverse(Principal u, @RequestHeader("Idempotency-Key") UUID key, @RequestBody Reversal r) {
        app.reverse(key, actor(u), r.transactionId(), r.reason());
    }
    @GetMapping("/me/summary")
    public Map<String, Object> summary(Principal u) { return app.summary(actor(u)); }
    @GetMapping("/rewards")
    public List<Map<String, Object>> rewards() { return app.rewards(); }
    @PostMapping("/rewards/{id}/redeem")
    public void redeem(Principal u, @RequestHeader("Idempotency-Key") UUID key, @PathVariable UUID id) {
        app.redeem(key, actor(u), id);
    }
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/reports")
    public List<Map<String, Object>> reports(Principal u) { return app.reports(actor(u)); }
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/reports/{contract}/resolve")
    public void resolve(Principal u, @RequestHeader("Idempotency-Key") UUID key, @PathVariable UUID contract,
                        @RequestBody Ruling r) {
        app.resolve(key, actor(u), contract, r.award(), r.reason());
    }
}
