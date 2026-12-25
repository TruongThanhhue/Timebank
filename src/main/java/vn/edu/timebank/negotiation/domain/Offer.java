package vn.edu.timebank.negotiation.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import static vn.edu.timebank.shared.domain.DomainException.*;

/** Một lần ra giá. Trả giá lại là tạo Offer MỚI, không sửa Offer cũ. */
public record Offer(UUID senderId, String status, Instant sentAt, Instant startsAt) {

    /** Luật 1: đề xuất gửi lên phải hợp lệ. */
    public static void check(int hours, long price, Instant startsAt, Instant now) {
        if (hours < 1 || hours > 24) throw invalid("INVALID_HOURS", "Số giờ phải từ 1 đến 24.");
        if (price < 1 || price > 1_000_000_000) throw invalid("INVALID_PRICE", "Giá phải từ 1 đến 1.000.000.000 TimeCoin.");
        if (startsAt == null || !startsAt.isAfter(now) || startsAt.isAfter(now.plus(Duration.ofDays(365))))
            throw invalid("INVALID_START", "Giờ bắt đầu phải ở tương lai và trong vòng một năm.");
    }

    /** Luật 2: chỉ NGƯỜI KIA chấp nhận được, khi đề xuất còn chờ, còn hạn 24 giờ và chưa qua giờ hẹn. */
    public void checkAccept(UUID me, Instant now) {
        if (senderId.equals(me)) throw forbidden("OWN_OFFER", "Không thể tự chấp nhận đề xuất của mình.");
        if (!status.equals("PENDING")) throw conflict("OFFER_CLOSED", "Đề xuất này không còn chờ trả lời.");
        if (!now.isBefore(sentAt.plus(Duration.ofHours(24)))) throw conflict("OFFER_EXPIRED", "Đề xuất đã quá 24 giờ.");
        if (startsAt == null || !startsAt.isAfter(now)) throw conflict("SLOT_PAST", "Giờ hẹn đã qua hoặc chưa có. Hãy gửi đề xuất mới.");
    }
}
