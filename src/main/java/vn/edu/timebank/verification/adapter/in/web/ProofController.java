package vn.edu.timebank.verification.adapter.in.web;

import java.security.Principal;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.verification.application.port.in.ProofUseCase;
import vn.edu.timebank.verification.application.port.in.ProofUseCase.*;

@RestController
@RequestMapping("/api/v1/credentials/{id}/proof")
public class ProofController {
    private final ProofUseCase proofs;
    public ProofController(ProofUseCase proofs) { this.proofs = proofs; }

    @GetMapping
    public Status check(Principal principal, @PathVariable UUID id) {
        return proofs.check(UUID.fromString(principal.getName()),id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Status change(Principal principal, @PathVariable UUID id, @RequestBody Command command) {
        return proofs.change(UUID.fromString(principal.getName()),id,command);
    }
}
