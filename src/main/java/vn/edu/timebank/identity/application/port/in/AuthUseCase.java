package vn.edu.timebank.identity.application.port.in;

import java.time.Instant;
import java.util.UUID;

/** F01 - Xác thực: đăng ký, đăng nhập, quên và đặt lại mật khẩu. */
public interface AuthUseCase {

    record Session(UUID memberId, String accessToken, Instant expiresAt) {}

    UUID register(String email, String password);

    /** ip để giới hạn số lần thử sai của một người, không khóa tài khoản của chủ email. */
    Session login(String email, String password, String ip);

    /** Luôn trả về bình thường dù email có tồn tại hay không (chống dò tài khoản). */
    void requestReset(String email);

    void reset(String token, String newPassword);
}
