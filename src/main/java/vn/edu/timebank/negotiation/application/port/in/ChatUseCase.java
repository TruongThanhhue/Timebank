package vn.edu.timebank.negotiation.application.port.in;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Các việc của F03. me là người đang đăng nhập, room là mã đơn ứng tuyển. */
public interface ChatUseCase {
    List<Map<String, Object>> rooms(UUID me, UUID before);      // các phòng của tôi, before để lật trang
    List<Map<String, Object>> history(UUID me, UUID room);      // tin nhắn trong phòng
    void send(UUID me, UUID room, String text);                 // nhắn tin
    void sendProfile(UUID me, UUID room);                       // gửi kỹ năng, điểm uy tín và CV của tôi
    byte[] cv(UUID me, UUID room, UUID sender);                 // CV của người đã gửi hồ sơ vào phòng này
    void offer(UUID me, UUID room, int hours, long price, Instant startsAt); // ra giá hoặc trả giá
    void accept(UUID me, UUID room, long offerId);              // chốt giá
}
