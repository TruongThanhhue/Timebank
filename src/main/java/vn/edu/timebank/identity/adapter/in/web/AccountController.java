package vn.edu.timebank.identity.adapter.in.web;

import java.security.Principal;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.identity.application.port.in.AccountUseCase;

@RestController
@RequestMapping("/api/v1")
public class AccountController {
    record VerifyRequest(String token) {}
    private final AccountUseCase account;
    public AccountController(AccountUseCase account) { this.account = account; }
    private static UUID actor(Principal user) { return UUID.fromString(user.getName()); }

    @GetMapping("/account")
    public Map<String, Boolean> status(Principal user) {
        return Map.of("emailVerified", account.emailVerified(actor(user)));
    }
    @PostMapping("/account/verification")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void send(Principal user) { account.sendVerification(actor(user)); }

    @PostMapping("/account/close")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void close(Principal user) { account.close(actor(user)); }

    /** Mở từ email nên không cần đăng nhập. */
    @PostMapping("/auth/email/verify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verify(@RequestBody VerifyRequest body) { account.verify(body.token()); }
}
