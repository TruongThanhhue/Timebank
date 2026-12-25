package vn.edu.timebank.matching.adapter.in.web;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.matching.application.port.in.MatchUseCase;

@RestController
@RequestMapping("/api/v1/matching")
public class MatchController {
    record Open(boolean open) {}

    private final MatchUseCase match;

    public MatchController(MatchUseCase match) { this.match = match; }

    /** Người gọi lấy từ JWT, không nhận từ đường dẫn nên không xem hộ người khác được. */
    private static UUID me(Principal user) { return UUID.fromString(user.getName()); }

    @GetMapping("/jobs")
    public List<Map<String, Object>> jobs(Principal user, @RequestParam(defaultValue = "") String keyword) {
        return match.jobs(me(user), keyword);
    }

    @GetMapping("/jobs/{job}/workers")
    public List<Map<String, Object>> workers(Principal user, @PathVariable UUID job) {
        return match.workers(me(user), job);
    }

    @PostMapping("/jobs/{job}/workers/{worker}/invite") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void invite(Principal user, @PathVariable UUID job, @PathVariable UUID worker) {
        match.invite(me(user), job, worker);
    }

    @GetMapping("/open-to-work")
    public Open openToWork(Principal user) { return new Open(match.openToWork(me(user))); }

    @PutMapping("/open-to-work") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void openToWork(Principal user, @RequestBody Open body) { match.openToWork(me(user), body.open()); }
}
