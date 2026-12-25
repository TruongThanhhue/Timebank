package vn.edu.timebank.contract.adapter.in.web;

import java.security.Principal;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.contract.application.port.in.ContractUseCase;

/** F14: bắt đầu, tranh chấp. Nộp kết quả nằm ở AcceptanceController vì phải có bằng chứng. Ký quỹ và quyết toán nằm ở EscrowController (F13). */
@RestController
@RequestMapping("/api/v1/contracts")
public class ContractController {
    public record Dispute(String reason) {}
    private final ContractUseCase contracts;
    public ContractController(ContractUseCase contracts) { this.contracts = contracts; }
    private static UUID actor(Principal user) { return UUID.fromString(user.getName()); }

    @PostMapping("/{id}/start")
    public void start(Principal user, @RequestHeader("Idempotency-Key") UUID key, @PathVariable UUID id) {
        contracts.start(key, actor(user), id);
    }
    @PostMapping("/{id}/dispute")
    public void dispute(Principal user, @RequestHeader("Idempotency-Key") UUID key, @PathVariable UUID id,
                        @RequestBody Dispute body) {
        contracts.dispute(key, actor(user), id, body.reason());
    }
}
