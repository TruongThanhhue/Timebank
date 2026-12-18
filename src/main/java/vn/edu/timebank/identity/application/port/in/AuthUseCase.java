package vn.edu.timebank.identity.application.port.in;

import java.time.Instant;
import java.util.UUID;

/** F01 - Xác thực: đăng ký, đăng nhập, quên và đặt lại mật khẩu. */
public interface AuthUseCase {

    record Session(UUID memberId, String accessToken, Instant expiresAt) {}

    UUID register(String email, String password);

    Session login(String email, String password);

    /** Luôn trả về bình thường dù email có tồn tại hay không (chống dò tài khoản). */
    void requestReset(String email);

    void reset(String token, String newPassword);
}
