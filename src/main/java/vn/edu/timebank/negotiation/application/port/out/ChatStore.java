package vn.edu.timebank.negotiation.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import vn.edu.timebank.negotiation.domain.Offer;

/** Những gì ChatService cần từ database. */
public interface ChatStore {
    /** open: đơn còn hiệu lực. priceOpen: chưa ký quỹ nên còn đổi giá được. */
    record Room(UUID employerId, UUID workerId, boolean open, boolean priceOpen) {}

    List<Map<String, Object>> rooms(UUID me, UUID before);
    List<Map<String, Object>> messages(UUID room);
    void lock(UUID room);                                       // giữ khóa tới hết giao dịch
    Optional<Room> room(UUID room);
    Optional<Offer> offer(UUID room, long offerId);
    int sentLastMinute(UUID room, UUID me);                     // tin và đề xuất tôi gửi trong 60 giây qua
    /** Tin nhắn thường thì hours, price, startsAt là null. */
    void add(UUID room, UUID me, String text, Integer hours, Long price, Instant startsAt);
    void close(UUID room, String status);                       // đề xuất đang ở status này thành COUNTERED
    /** Cả hai còn rảnh trong khung giờ của đề xuất. Giữ khóa lịch của hai bên tới hết giao dịch. */
    boolean bothFree(UUID room, long offerId);
    void accept(UUID room, long offerId);
}
