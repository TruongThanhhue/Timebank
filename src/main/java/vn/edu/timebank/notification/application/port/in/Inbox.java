package vn.edu.timebank.notification.application.port.in;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface Inbox {
    // Chuỗi giữ nguyên mã bigint khi qua JavaScript.
    record Item(String id, String body, Instant at, String category, Instant readAt, UUID ref) {}
    record Status(long unread, String newest) {}
    List<Item> list(UUID member, Long before, boolean unread, int size);
    Status status(UUID member);
    void mark(UUID member, long id);
    long markThrough(UUID member, long through);
    long remind();
}
