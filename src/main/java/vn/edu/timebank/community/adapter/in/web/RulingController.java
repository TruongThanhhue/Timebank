package vn.edu.timebank.community.adapter.in.web;

import java.security.Principal;
import java.util.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.community.application.port.in.RulingUseCase;

@RestController
@RequestMapping("/api/v1")
public class RulingController {
    public record Ruling(long award, String reason) {}
    private final RulingUseCase app;
    public RulingController(RulingUseCase app) { this.app = app; }
    private static UUID actor(Principal user) { return UUID.fromString(user.getName()); }

    @GetMapping("/me/summary")
    public Map<String, Object> summary(Principal u) { return app.summary(actor(u)); }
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
