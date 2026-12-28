package vn.edu.timebank.notification.application.port.in;

import java.util.UUID;

public interface InboxEvents {
    /** Trả về thao tác hủy đăng ký. Mọi lần lấy dữ liệu đều qua một yêu cầu có JWT mới được kiểm tra. */
    Runnable watch(UUID member, Runnable changed, Runnable heartbeat, Runnable close);
}
