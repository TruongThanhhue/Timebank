package vn.edu.timebank.identity.adapter.in.web;

import vn.edu.timebank.identity.application.port.in.AuthUseCase;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    record RegisterRequest(String email, String password) {}
    record LoginRequest(String email, String password) {}
    record ForgotRequest(String email) {}
    // OTP requests omit token. Previously issued links omit email and otp.
    public static final class ResetRequest {
        public String email, otp, token, password;
    }
    record LoginResponse(UUID memberId, String accessToken, String tokenType, Instant expiresAt) {}

    private final AuthUseCase auth;

    public AuthController(AuthUseCase auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, UUID>> register(@RequestBody RegisterRequest body) {
        UUID id = auth.register(body.email(), body.password());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("memberId", id));
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest body, HttpServletRequest request) {
        AuthUseCase.Session s = auth.login(body.email(), body.password(), request.getRemoteAddr());
        return new LoginResponse(s.memberId(), s.accessToken(), "Bearer", s.expiresAt());
    }

    /** Luôn 202 với cùng nội dung, dù email có tồn tại hay không. */
    @PostMapping("/password/forgot")
    public ResponseEntity<Map<String, String>> forgot(@RequestBody ForgotRequest body) {
        auth.requestReset(body.email());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of("message",
                "Nếu tài khoản tồn tại, hãy kiểm tra email để lấy mã OTP 6 số."));
    }

    @PostMapping("/password/reset")
    public ResponseEntity<Void> reset(@RequestBody ResetRequest body) {
        if (body.token != null && body.otp == null) auth.reset(body.token, body.password);
        else auth.resetOtp(body.email, body.otp, body.password);
        return ResponseEntity.noContent().build();
    }
}
