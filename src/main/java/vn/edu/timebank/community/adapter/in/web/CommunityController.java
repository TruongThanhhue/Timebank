package vn.edu.timebank.community.adapter.in.web;

import java.security.Principal;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.community.application.port.in.CommunityUseCase;

@RestController
@RequestMapping("/api/v1")
public class CommunityController {
    public record Message(String body) {}
    public record Rating(int stars) {}
    public record Report(String reason) {}
    private final CommunityUseCase app;
    public CommunityController(CommunityUseCase app) { this.app = app; }
    private static UUID actor(Principal user) { return UUID.fromString(user.getName()); }

    @GetMapping("/me/matches")
    public List<Map<String, Object>> matches(Principal u) { return app.matches(actor(u)); }
    @GetMapping("/jobs/{job}/chat/{worker}")
    public List<Map<String, Object>> messages(Principal u, @PathVariable UUID job, @PathVariable UUID worker) {
        return app.messages(actor(u), job, worker);
    }
    @PostMapping("/jobs/{job}/chat/{worker}")
    public void send(Principal u, @PathVariable UUID job, @PathVariable UUID worker, @RequestBody Message m) {
        app.send(actor(u), job, worker, m.body());
    }
    public record Price(long price) {}
    @GetMapping("/jobs/{job}/offer/{worker}")
    public List<Map<String, Object>> offer(Principal u, @PathVariable UUID job, @PathVariable UUID worker) {
        return app.offer(actor(u), job, worker);
    }
    @PostMapping("/jobs/{job}/offer/{worker}")
    public void propose(Principal u, @PathVariable UUID job, @PathVariable UUID worker, @RequestBody Price p) {
        app.propose(actor(u), job, worker, p.price());
    }
    @PostMapping("/jobs/{job}/offer/{worker}/accept")
    public void accept(Principal u, @PathVariable UUID job, @PathVariable UUID worker, @RequestBody Price p) {
        app.accept(actor(u), job, worker, p.price());
    }
    @PostMapping("/jobs/{job}/fixed-price")
    public void fix(Principal u, @PathVariable UUID job) { app.fix(actor(u), job); }
    @PostMapping("/contracts/{id}/rating")
    public void rate(Principal u, @PathVariable UUID id, @RequestBody Rating r) { app.rate(actor(u), id, r.stars()); }
    @PostMapping("/contracts/{id}/report")
    public void report(Principal u, @PathVariable UUID id, @RequestBody Report r) { app.report(actor(u), id, r.reason()); }
    @GetMapping("/members/{id}/reputation")
    public Map<String, Object> reputation(@PathVariable UUID id) { return app.reputation(id); }
    @GetMapping("/me/notifications")
    public List<Map<String, Object>> notifications(Principal u) { return app.notifications(actor(u)); }
}
