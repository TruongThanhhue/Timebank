package vn.edu.timebank.identity.adapter.in.web;

import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.timebank.identity.application.port.in.AdminAccountUseCase;
import vn.edu.timebank.identity.application.port.in.AdminAccountUseCase.AccountSummary;

/** Chỉ ADMIN. Hai lớp bảo vệ: luật đường dẫn trong SecurityConfig và @PreAuthorize ở đây. */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAccountController {

    private final AdminAccountUseCase accounts;

    public AdminAccountController(AdminAccountUseCase accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/accounts")
    public List<AccountSummary> list(Principal principal,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size) {
        return accounts.list(UUID.fromString(principal.getName()), page, size);
    }
}
