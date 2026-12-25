package vn.edu.timebank.identity.application.port.in;

import java.util.UUID;

/** Xác minh email và hủy tài khoản. Mở lại tài khoản đã hủy: dùng "Quên mật khẩu" của F01. */
public interface AccountUseCase {

    boolean emailVerified(UUID memberId);

    void sendVerification(UUID memberId);

    void verify(String token);

    void close(UUID memberId);
}
