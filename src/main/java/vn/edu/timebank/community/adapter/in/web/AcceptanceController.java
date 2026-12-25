package vn.edu.timebank.community.adapter.in.web;

import java.security.Principal;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.community.application.port.in.AcceptanceUseCase;

@RestController
@RequestMapping("/api/v1")
public class AcceptanceController {
    public record Code(String code) {}
    private final AcceptanceUseCase app;
    public AcceptanceController(AcceptanceUseCase app) { this.app = app; }
    private static UUID actor(Principal user) { return UUID.fromString(user.getName()); }

    // Thân request là file nhị phân (application/octet-stream), tối đa 1 MB.
    @PostMapping("/contracts/{id}/file")
    public void submit(Principal u, @RequestHeader("Idempotency-Key") UUID key, @PathVariable UUID id,
                       @RequestBody byte[] data) { app.submitFile(key, actor(u), id, data); }
    @GetMapping(value = "/contracts/{id}/file", produces = "application/octet-stream")
    public byte[] file(Principal u, @PathVariable UUID id) { return app.file(actor(u), id); }
    @PostMapping("/contracts/{id}/otp")
    public Code otp(Principal u, @PathVariable UUID id) { return new Code(app.issueOtp(actor(u), id)); }
    @PostMapping("/contracts/{id}/otp/verify")
    public Map<String, Boolean> verify(Principal u, @RequestHeader("Idempotency-Key") UUID key, @PathVariable UUID id,
                                       @RequestBody Code c) {
        return Map.of("accepted", app.useOtp(key, actor(u), id, c.code()));
    }
    @GetMapping("/admin/clones")
    public List<Map<String, Object>> clones(Principal u) { return app.clones(actor(u)); }
    @GetMapping("/admin/suspects")
    public List<Map<String, Object>> suspects(Principal u) { return app.suspects(actor(u)); }
}
