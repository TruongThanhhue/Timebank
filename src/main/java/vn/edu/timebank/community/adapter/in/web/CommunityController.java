package vn.edu.timebank.community.adapter.in.web;

import java.security.Principal;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.community.application.port.in.CommunityUseCase;

@RestController
@RequestMapping("/api/v1")
public class CommunityController {
    public record Report(String reason) {}
    private final CommunityUseCase app;
    public CommunityController(CommunityUseCase app) { this.app = app; }
    private static UUID actor(Principal user) { return UUID.fromString(user.getName()); }

    @PostMapping("/contracts/{id}/report")
    public void report(Principal u, @PathVariable UUID id, @RequestBody Report r) { app.report(actor(u), id, r.reason()); }
    @GetMapping("/me/notifications")
    public List<Map<String, Object>> notifications(Principal u) { return app.notifications(actor(u)); }
}
