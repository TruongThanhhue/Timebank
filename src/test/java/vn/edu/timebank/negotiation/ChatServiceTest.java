package vn.edu.timebank.negotiation;

import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import vn.edu.timebank.negotiation.application.port.out.ChatStore;
import vn.edu.timebank.negotiation.application.service.ChatService;
import vn.edu.timebank.negotiation.domain.Offer;
import vn.edu.timebank.shared.domain.DomainException;
import static org.junit.jupiter.api.Assertions.*;

/** Thử nghiệp vụ bằng kho giả trong bộ nhớ: không cần PostgreSQL, không cần Spring. */
class ChatServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-25T00:00:00Z"), START = NOW.plusSeconds(90_000);
    private final UUID a = UUID.randomUUID(), b = UUID.randomUUID(), id = UUID.randomUUID();
    private final FakeStore store = new FakeStore();
    private final ChatService chat = at(NOW);

    private ChatService at(Instant time) { return new ChatService(store, Clock.fixed(time, ZoneOffset.UTC)); }
    private static void fails(String code, Executable action) {
        assertEquals(code, assertThrows(DomainException.class, action).code());
    }

    /** Kho giả: mỗi tin nhắn là một dòng, mã tin là vị trí trong danh sách. */
    private class FakeStore implements ChatStore {
        record Row(UUID sender, String text, String status, Instant startsAt) {}
        final List<Row> rows = new ArrayList<>();
        final List<String> calls = new ArrayList<>();
        Room room = new Room(a, b, true, true);

        private void set(int i, String status) {
            var r = rows.get(i);
            rows.set(i, new Row(r.sender(), r.text(), status, r.startsAt()));
        }
        String status(int i) { return rows.get(i).status(); }
        public List<Map<String, Object>> rooms(UUID me, UUID before) { return List.of(); }
        public List<Map<String, Object>> messages(UUID room) { return List.of(); }
        public void lock(UUID room) { calls.add("lock"); }
        public Optional<Room> room(UUID r) { calls.add("read"); return r.equals(id) ? Optional.of(room) : Optional.empty(); }
        public Optional<Offer> offer(UUID room, long i) {
            if (i < 0 || i >= rows.size() || status((int) i) == null) return Optional.empty();
            var r = rows.get((int) i);
            return Optional.of(new Offer(r.sender(), r.status(), NOW, r.startsAt()));
        }
        public int sentLastMinute(UUID room, UUID me) { return (int) rows.stream().filter(r -> r.sender().equals(me)).count(); }
        public void add(UUID room, UUID me, String text, Integer hours, Long price, Instant startsAt) {
            rows.add(new Row(me, text, hours == null ? null : "PENDING", startsAt));
        }
        Resume resume = new Resume(List.of(), null, 0, false);
        public Resume resume(UUID me) { return resume; }
        public void addProfile(UUID room, UUID me, String text) { rows.add(new Row(me, text, null, null)); }
        public Optional<byte[]> cv(UUID room, UUID sender) {
            return rows.stream().anyMatch(r -> r.sender().equals(sender) && r.text().startsWith("Kỹ năng"))
                    ? Optional.of(new byte[]{1}) : Optional.empty();
        }
        public void close(UUID room, String status) {
            for (int i = 0; i < rows.size(); i++) if (status.equals(status(i))) set(i, "COUNTERED");
        }
        boolean free = true;
        public boolean bothFree(UUID room, long i) { return free; }
        public void accept(UUID room, long i) { set((int) i, "ACCEPTED"); }
    }

    @Test void offerThenCounterThenAgree() {
        chat.offer(a, id, 2, 30, START);
        chat.offer(b, id, 3, 45, START);
        assertEquals("COUNTERED", store.status(0));
        fails("OFFER_CLOSED", () -> chat.accept(b, id, 0));     // giá cũ không chốt được nữa
        fails("OWN_OFFER", () -> chat.accept(b, id, 1));        // không tự chốt giá của mình
        chat.accept(a, id, 1);
        assertEquals("ACCEPTED", store.status(1));
        chat.offer(a, id, 4, 50, START);                        // chưa ký quỹ nên còn chốt lại được
        assertEquals("ACCEPTED", store.status(1));              // thỏa thuận cũ giữ tới khi bên kia đồng ý
        chat.accept(b, id, 2);
        assertEquals(List.of("COUNTERED", "COUNTERED", "ACCEPTED"), List.of(store.status(0), store.status(1), store.status(2)));
    }

    @Test void offerExpiresAfter24HoursOrAtTheStartTime() {
        chat.offer(a, id, 2, 30, START);
        fails("OFFER_EXPIRED", () -> at(NOW.plusSeconds(86_400)).accept(b, id, 0));
        chat.offer(a, id, 2, 30, NOW.plusSeconds(60));
        fails("SLOT_PAST", () -> at(NOW.plusSeconds(60)).accept(b, id, 1));
        chat.offer(a, id, 2, 30, START);
        at(NOW.plusSeconds(86_399)).accept(b, id, 2);
        assertEquals("ACCEPTED", store.status(2));
    }

    /** Khung giờ đã bận thì không chốt được, đề xuất vẫn chờ để hai bên đổi giờ. */
    @Test void busySlotIsNotAgreed() {
        chat.offer(a, id, 2, 30, START);
        store.free = false;
        fails("SLOT_TAKEN", () -> chat.accept(b, id, 0));
        assertEquals("PENDING", store.status(0));
        store.free = true;
        chat.accept(b, id, 0);
        assertEquals("ACCEPTED", store.status(0));
    }

    @Test void rejectsBadInput() {
        fails("INVALID_HOURS", () -> chat.offer(a, id, 0, 30, START));
        fails("INVALID_HOURS", () -> chat.offer(a, id, 25, 30, START));
        fails("INVALID_PRICE", () -> chat.offer(a, id, 1, 0, START));
        fails("INVALID_PRICE", () -> chat.offer(a, id, 1, 1_000_000_001, START));
        for (var start : new Instant[]{null, NOW, NOW.plusSeconds(366 * 86_400L)})
            fails("INVALID_START", () -> chat.offer(a, id, 1, 1, start));
        for (var text : new String[]{null, "  ", "\0", "x".repeat(1001)})
            fails("INVALID_TEXT", () -> chat.send(a, id, text));
        chat.send(a, id, " Chào\0 bạn ");
        assertEquals("Chào bạn", store.rows.getFirst().text());
        fails("OFFER_NOT_FOUND", () -> chat.accept(b, id, 0));  // tin nhắn thường không phải đề xuất
    }

    @Test void profileMessageIsWrittenByTheServer() {
        fails("EMPTY_PROFILE", () -> chat.sendProfile(b, id));  // chưa có gì để gửi
        fails("CV_NOT_FOUND", () -> chat.cv(a, id, b));
        store.resume = new ChatStore.Resume(List.of("Lập trình Java", "Excel"), "4.5/5 từ 2 lượt", 3, true);
        chat.sendProfile(b, id);
        assertEquals("Kỹ năng: Lập trình Java, Excel\nUy tín khi làm: 4.5/5 từ 2 lượt\nĐã làm xong 3 việc trên TimeBank",
                store.rows.getFirst().text());
        assertArrayEquals(new byte[]{1}, chat.cv(a, id, b));
        fails("NOT_ROOM_MEMBER", () -> chat.cv(UUID.randomUUID(), id, b));
        store.room = new ChatStore.Room(a, b, false, false);
        fails("ROOM_CLOSED", () -> chat.sendProfile(b, id));
    }

    @Test void textNobodyCanSeeIsRejected() {
        for (var text : new String[]{"\u200B", "\u200D\u2060", "\uFEFF", "\u00A0\u00A0", "\u00AD", "\u202E", "\u3164", "\u2800", "\uFE0F", "\n\t\u200B "})
            fails("INVALID_TEXT", () -> chat.send(a, id, text));
        for (var text : List.of("ok", "Đồng ý", "Đo\u0302\u0300ng y\u0301", "👍", "👨\u200D👩\u200D👧", "?", "한국어", "\u200Bxin chào",
                "\uD83E\uDEE9"))                                 // emoji mới hơn bảng Unicode của Java 21
            assertDoesNotThrow(() -> chat.send(a, id, text));
    }

    @Test void twentyMessagesAMinuteForEachPerson() {
        for (int i = 0; i < 19; i++) chat.send(a, id, "hi");
        chat.offer(a, id, 2, 30, START);                        // đề xuất cũng tính
        fails("CHAT_LIMIT", () -> chat.send(a, id, "hi"));
        fails("CHAT_LIMIT", () -> chat.offer(a, id, 2, 31, START));
        assertEquals("PENDING", store.status(19));              // bị chặn thì đề xuất cũ vẫn còn hiệu lực
        chat.send(b, id, "hi");                                 // người kia không bị vạ lây
        chat.accept(b, id, 19);                                 // chốt giá không phải gửi tin nên không bị chặn
        assertEquals("ACCEPTED", store.status(19));
    }

    @Test void onlyTwoPeopleAndOnlyWhileOpen() {
        var stranger = UUID.randomUUID();
        fails("NOT_ROOM_MEMBER", () -> chat.history(stranger, id));
        fails("NOT_ROOM_MEMBER", () -> chat.send(stranger, id, "hi"));
        fails("ROOM_NOT_FOUND", () -> chat.history(a, UUID.randomUUID()));
        store.room = new ChatStore.Room(a, b, true, false);     // đã ký quỹ: vẫn nhắn được, không đổi giá
        chat.send(a, id, "hi");
        fails("PRICE_LOCKED", () -> chat.offer(a, id, 1, 1, START));
        fails("PRICE_LOCKED", () -> chat.accept(a, id, 0));
        store.room = new ChatStore.Room(a, b, false, false);    // đơn bị từ chối: chỉ còn đọc
        fails("ROOM_CLOSED", () -> chat.send(a, id, "hi"));
        assertDoesNotThrow(() -> chat.history(b, id));
        assertEquals(1, store.rows.size());
    }

    @Test void writesLockBeforeReading() {
        chat.send(a, id, "hi");
        assertEquals(List.of("lock", "read"), store.calls);
    }
}
