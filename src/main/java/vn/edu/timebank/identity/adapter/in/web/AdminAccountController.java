package vn.edu.timebank.identity.adapter.in.web;

import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.identity.application.port.in.AdminAccountUseCase;
import vn.edu.timebank.identity.application.port.in.AuthUseCase;
import vn.edu.timebank.identity.application.port.in.AdminAccountUseCase.AccountSummary;

/** Chỉ ADMIN. Hai lớp bảo vệ: luật đường dẫn trong SecurityConfig và @PreAuthorize ở đây. */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAccountController {

    private final AdminAccountUseCase accounts;

    private final AuthUseCase auth;

    public AdminAccountController(AdminAccountUseCase accounts, AuthUseCase auth) {
        this.accounts = accounts;
        this.auth = auth;
    }

    record CreateAdmin(String email, String displayName) {}
    record CreatedAdmin(UUID memberId) {}

    @PostMapping("/accounts/admins")
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedAdmin createAdmin(Principal principal, @RequestBody CreateAdmin body) {
        return new CreatedAdmin(auth.createAdmin(UUID.fromString(principal.getName()), body.email(), body.displayName()));
    }

    @GetMapping("/accounts")
    public List<AccountSummary> list(Principal principal,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size) {
        return accounts.list(UUID.fromString(principal.getName()), page, size);
    }

    @PostMapping("/accounts/{id}/unlock")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlock(Principal principal, @PathVariable UUID id) {
        accounts.unlock(UUID.fromString(principal.getName()), id);
    }
}
