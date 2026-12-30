package vn.edu.timebank.identity.adapter.in.web;

import java.security.Principal;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.identity.application.port.in.AccountUseCase;

@RestController
@RequestMapping("/api/v1")
public class AccountController {
    // Accept both OTPs and outstanding links without relaxing global JSON validation.
    public static final class VerifyRequest {
        public String email, otp, token;
    }
    record ChangeCode(String otp) {}
    record EmailRequest(String password, String newEmail) {}
    record PasswordRequest(String oldPassword, String newPassword) {}
    record PresenceRequest(boolean online) {}
    private final AccountUseCase account;
    public AccountController(AccountUseCase account) { this.account = account; }
    private static UUID actor(Principal user) { return UUID.fromString(user.getName()); }

    @GetMapping("/account")
    public AccountUseCase.Status status(Principal user) { return account.status(actor(user)); }

    @PostMapping("/account/verification")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void send(Principal user) { account.sendVerification(actor(user)); }

    @PostMapping("/account/email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void email(Principal user, @RequestBody EmailRequest body) {
        account.changeEmail(actor(user), body.password(), body.newEmail());
    }
    @PostMapping("/account/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void password(Principal user, @RequestBody PasswordRequest body) {
        account.changePassword(actor(user), body.oldPassword(), body.newPassword());
    }
    @PostMapping("/account/presence")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void presence(Principal user, @RequestBody PresenceRequest body) { account.presence(actor(user), body.online()); }

    @PostMapping("/account/close")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void close(Principal user) { account.close(actor(user)); }

    @PostMapping("/account/email/resend")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resendChange(Principal user) { account.resendChange(actor(user)); }

    @PostMapping("/account/email/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirmChange(Principal user, @RequestBody ChangeCode body) {
        account.confirmChange(actor(user), body.otp());
    }

    /** Xác minh lần đầu cũng dùng được từ màn hình đăng nhập. */
    @PostMapping("/auth/email/verify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verify(@RequestBody VerifyRequest body) {
        if (body.token != null && body.otp == null) account.verify(body.token);
        else account.verifyOtp(body.email, body.otp);
    }
}
