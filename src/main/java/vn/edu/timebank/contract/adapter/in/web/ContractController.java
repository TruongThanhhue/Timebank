package vn.edu.timebank.contract.adapter.in.web;

import java.security.Principal;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.contract.application.port.in.ContractUseCase;

@RestController
@RequestMapping("/api/v1/contracts")
public class ContractController {
    public record Hold(UUID jobId, UUID workerId) {}
    public record Progress(String action, UUID evidenceId) {}
    public record Finish(String action) {}
    public record Contract(UUID id) {}
    private final ContractUseCase contracts;
    public ContractController(ContractUseCase contracts) { this.contracts = contracts; }
    private static UUID actor(Principal user) { return UUID.fromString(user.getName()); }

    @PostMapping
    public Contract hold(Principal user, @RequestHeader("Idempotency-Key") UUID key, @RequestBody Hold body) {
        return new Contract(contracts.hold(key, actor(user), body.jobId(), body.workerId()));
    }
    // START gửi evidenceId = null; SUBMIT, DISPUTE bắt buộc có.
    @PostMapping("/{id}/progress")
    public void progress(Principal user, @RequestHeader("Idempotency-Key") UUID key, @PathVariable UUID id,
                         @RequestBody Progress body) {
        contracts.progress(key, actor(user), id, body.action(), body.evidenceId());
    }
    // ACCEPT | CANCEL | REFUND
    @PostMapping("/{id}/finish")
    public void finish(Principal user, @RequestHeader("Idempotency-Key") UUID key, @PathVariable UUID id,
                       @RequestBody Finish body) {
        contracts.finish(key, actor(user), id, body.action());
    }
}
