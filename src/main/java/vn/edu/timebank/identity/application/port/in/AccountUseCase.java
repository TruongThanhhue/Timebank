package vn.edu.timebank.identity.application.port.in;

import java.util.UUID;

/** Trang Cài đặt: xác minh email, đổi email, đổi mật khẩu, hủy tài khoản. Mở lại tài khoản đã hủy: dùng "Quên mật khẩu" của F01. */
public interface AccountUseCase {

    /** newEmail: email mới đang chờ xác nhận, hoặc null. */
    record Status(String email, boolean emailVerified, String newEmail) {}

    Status status(UUID memberId);

    /** Gửi thư tới email mới. Email chỉ đổi khi liên kết trong thư đó được mở. */
    void changeEmail(UUID memberId, String password, String newEmail);

    /** Đổi xong thì mọi phiên đăng nhập cũ hết hiệu lực. */
    void changePassword(UUID memberId, String oldPassword, String newPassword);

    /** Trình duyệt báo trang đang mở (true) hoặc vừa đóng, đăng xuất (false). */
    void presence(UUID memberId, boolean online);

    void sendVerification(UUID memberId);

    void verify(String token);

    void close(UUID memberId);
}
