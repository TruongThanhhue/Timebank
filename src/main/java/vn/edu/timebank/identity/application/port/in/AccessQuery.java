package vn.edu.timebank.identity.application.port.in;

import java.util.UUID;

/** Cổng cho module khác: ai đang gọi và vai trò HIỆN TẠI (đọc từ database, không từ JWT). */
public interface AccessQuery {

    String ADMIN = "ADMIN";
    String USER = "USER";

    record CurrentUser(UUID memberId, String role) {
        public boolean isAdmin() {
            return ADMIN.equals(role);
        }
    }

    /** Ném lỗi UNAUTHENTICATED nếu tài khoản không còn hoạt động. */
    CurrentUser currentUser(UUID memberId);
}
