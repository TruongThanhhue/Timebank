package vn.edu.timebank.shared.domain;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/** Đếm số lần thử của từng khóa trong một khoảng thời gian. Chỉ nằm trong bộ nhớ, chạy lại ứng dụng thì đếm lại từ đầu. */
public final class AttemptLimiter {
    private static final int MAX_KEYS = 10_000;
    private record Window(int used, Instant ends) {}

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final int max;
    private final Duration period;
    private final Clock clock;

    public AttemptLimiter(int max, Duration period, Clock clock) {
        this.max = max;
        this.period = period;
        this.clock = clock;
    }

    /** Lấy một lượt TRƯỚC khi làm, nên nhiều lần thử cùng lúc cũng không lọt. Trả false khi hết lượt. */
    public boolean take(String key) {
        if (windows.size() >= MAX_KEYS) windows.clear(); // chặn phình bộ nhớ
        Instant now = clock.instant();
        return windows.compute(key, (k, w) -> w == null || !now.isBefore(w.ends())
                ? new Window(1, now.plus(period)) : new Window(w.used() + 1, w.ends())).used() <= max;
    }

    /** Trả lại một lượt, khi lần thử đó đúng. */
    public void giveBack(String key) {
        windows.computeIfPresent(key, (k, w) -> new Window(Math.max(0, w.used() - 1), w.ends()));
    }

    /** Xóa bộ đếm của mọi khóa có phần đầu này. */
    public void clear(String prefix) {
        windows.keySet().removeIf(k -> k.startsWith(prefix));
    }
}
