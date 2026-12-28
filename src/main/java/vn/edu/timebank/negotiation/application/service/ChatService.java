package vn.edu.timebank.negotiation.application.service;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import vn.edu.timebank.negotiation.application.port.in.ChatUseCase;
import vn.edu.timebank.negotiation.application.port.out.ChatStore;
import vn.edu.timebank.negotiation.domain.Offer;
import static vn.edu.timebank.shared.domain.DomainException.*;

public final class ChatService implements ChatUseCase {
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));
    /** Mỗi người gửi tối đa bấy nhiêu tin (cả đề xuất) trong một phòng, trong một phút. */
    private static final int PER_MINUTE = 20;
    /** Trống, hoặc toàn ký tự không nhìn thấy (điều khiển, định dạng, khoảng trắng, dấu rời, ký tự đệm). strip() bỏ sót U+200B, U+3164. */
    private static final String INVISIBLE = "[\\p{Cc}\\p{Cf}\\p{Z}\\p{M}\u115F\u1160\u3164\uFFA0\u2800]*";
    private final ChatStore store;
    private final Clock clock;

    public ChatService(ChatStore store, Clock clock) { this.store = store; this.clock = clock; }

    @Override public List<Map<String, Object>> rooms(UUID me, UUID before) { return store.rooms(me, before); }

    @Override public List<Map<String, Object>> history(UUID me, UUID room) {
        enter(me, room);                                        // người lạ không đọc được
        return store.messages(room);
    }

    @Override public void send(UUID me, UUID room, String text) {
        write(me, room, false);
        limit(me, room);
        String body = text == null ? "" : text.replace("\0", "").strip(); // PostgreSQL không lưu được ký tự \0
        if (body.length() > 1000 || body.matches(INVISIBLE)) throw invalid("INVALID_TEXT", "Tin nhắn cần có chữ và tối đa 1000 ký tự.");
        store.add(room, me, body, null, null, null);
    }

    @Override public void sendProfile(UUID me, UUID room) {
        write(me, room, false);
        limit(me, room);
        var resume = store.resume(me);
        if (resume.skills().isEmpty() && !resume.cv())
            throw conflict("EMPTY_PROFILE", "Hồ sơ chưa có kỹ năng và CV. Hãy bổ sung trong Hồ sơ rồi gửi lại.");
        var lines = new ArrayList<String>();
        if (!resume.skills().isEmpty()) lines.add("Kỹ năng: " + String.join(", ", resume.skills()));
        if (resume.rating() != null) lines.add("Uy tín khi làm: " + resume.rating());
        lines.add("Đã làm xong " + resume.done() + " việc trên TimeBank");
        store.addProfile(room, me, String.join("\n", lines));
    }

    @Override public byte[] cv(UUID me, UUID room, UUID sender) {
        enter(me, room);
        return store.cv(room, sender).orElseThrow(() -> notFound("CV_NOT_FOUND", "Người gửi chưa có CV hoặc đã gỡ CV."));
    }

    @Override public void offer(UUID me, UUID room, int hours, long price, Instant startsAt) {
        Offer.check(hours, price, startsAt, clock.instant());
        write(me, room, true);
        limit(me, room);
        store.close(room, "PENDING");                           // đề xuất cũ hết hiệu lực
        store.add(room, me, "Đề xuất " + hours + " giờ, " + price + " TimeCoin, bắt đầu " + TIME.format(startsAt),
                hours, price, startsAt);                        // đề xuất mới thay thế
    }

    @Override public void accept(UUID me, UUID room, long offerId) {
        write(me, room, true);
        store.offer(room, offerId).orElseThrow(() -> notFound("OFFER_NOT_FOUND", "Không tìm thấy đề xuất."))
                .checkAccept(me, clock.instant());
        // Chốt xong thì khung giờ này tự thành giờ bận của cả hai (tb.work_slots), nên phải còn trống.
        if (!store.bothFree(room, offerId)) throw conflict("SLOT_TAKEN",
                "Một trong hai bên đã bận khung giờ này. Xem mục Giờ rảnh và bận trong Đặt lịch, rồi đề xuất giờ khác.");
        store.close(room, "ACCEPTED");                          // thỏa thuận cũ (nếu có) hết hiệu lực
        store.accept(room, offerId);
    }

    /** Đọc: phòng có thật và tôi là một trong hai bên. */
    private ChatStore.Room enter(UUID me, UUID id) {
        var room = store.room(id).orElseThrow(() -> notFound("ROOM_NOT_FOUND", "Không tìm thấy phòng chat."));
        if (!me.equals(room.employerId()) && !me.equals(room.workerId()))
            throw forbidden("NOT_ROOM_MEMBER", "Bạn không thuộc phòng chat này.");
        return room;
    }

    /** Ghi: KHÓA trước, ĐỌC sau, rồi mới kiểm tra phòng còn mở và giá còn đổi được. */
    private void write(UUID me, UUID id, boolean changesPrice) {
        store.lock(id);
        var room = enter(me, id);
        if (!room.open()) throw conflict("ROOM_CLOSED", "Đơn đã bị từ chối hoặc rút, không thể nhắn tiếp.");
        if (changesPrice && !room.priceOpen())
            throw conflict("PRICE_LOCKED", "Tin đã ký quỹ hoặc đã đóng nên không đổi giá được nữa.");
    }

    /** Chống spam. Gọi SAU write: phòng đã khóa nên nhiều yêu cầu cùng lúc vẫn đếm đúng. */
    private void limit(UUID me, UUID room) {
        if (store.sentLastMinute(room, me) >= PER_MINUTE)
            throw tooManyAttempts("CHAT_LIMIT", "Bạn đã gửi " + PER_MINUTE + " tin trong một phút. Hãy đợi một chút rồi gửi tiếp.");
    }
}
