package vn.edu.timebank.identity.application.port.out;

import java.time.Instant;
import java.util.UUID;

/** Tạo hồ sơ mặc định khi đăng ký. Hồ sơ đầy đủ (sửa, kỹ năng) thuộc F09. */
public interface ProfileInitializer {
    void createDefault(UUID memberId, String displayName, Instant now);
}
