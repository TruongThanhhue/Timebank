package vn.edu.timebank.community.adapter.in.web;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.timebank.community.application.port.in.AcceptanceUseCase;

/** Giám sát gian lận cho ADMIN (F15). API nghiệm thu /api/v1/contracts/{id}/file và /otp thuộc ContractController (F14). */
@RestController
@RequestMapping("/api/v1")
public class AcceptanceController {
    private final AcceptanceUseCase app;

    public AcceptanceController(AcceptanceUseCase app) {
        this.app = app;
    }

    private static UUID actor(Principal user) {
        return UUID.fromString(user.getName());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/clones")
    public List<Map<String, Object>> clones(Principal u) {
        return app.clones(actor(u));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/suspects")
    public List<Map<String, Object>> suspects(Principal u) {
        return app.suspects(actor(u));
    }
}
