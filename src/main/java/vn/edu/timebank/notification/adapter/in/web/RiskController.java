package vn.edu.timebank.notification.adapter.in.web;

import java.security.Principal;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.notification.application.port.in.RiskQuery;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class RiskController {
    private final RiskQuery risk;

    public RiskController(RiskQuery risk) { this.risk=risk; }

    @GetMapping("/suspects")
    public List<RiskQuery.Pair> suspects(Principal admin) {
        return risk.suspects(UUID.fromString(admin.getName()));
    }

    @GetMapping("/clones")
    public List<RiskQuery.Group> clones(Principal admin) {
        return risk.clones(UUID.fromString(admin.getName()));
    }

    @GetMapping(value="/alerts",produces=MediaType.APPLICATION_JSON_VALUE)
    public String alerts(Principal admin) { return risk.alerts(UUID.fromString(admin.getName())); }

    /** Quét ngay, không chờ lượt quét 5 phút một lần. */
    @PostMapping("/alerts/scan")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void scan() { risk.scan(); }

    @PostMapping("/alerts/{id}/penalties")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void handle(Principal admin,@PathVariable UUID id,@RequestBody RiskQuery.Penalty body) {
        risk.handle(UUID.fromString(admin.getName()),id,body);
    }

    public record Decision(String state,String reason) {}

    @PutMapping("/alerts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void review(Principal admin,@PathVariable UUID id,@RequestBody Decision body) {
        risk.review(UUID.fromString(admin.getName()),id,body.state(),body.reason());
    }
}
