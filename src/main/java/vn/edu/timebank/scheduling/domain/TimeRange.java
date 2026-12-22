package vn.edu.timebank.scheduling.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import vn.edu.timebank.shared.domain.DomainException;

/** Khoảng nửa mở [start,end): hai lịch liền kề không xung đột. */
public record TimeRange(Instant start, Instant end) {
    public TimeRange {
        if (start == null || end == null || !start.isBefore(end))
            throw DomainException.invalid("INVALID_TIME_RANGE", "Giờ kết thúc phải sau giờ bắt đầu.");
    }

    public boolean overlaps(TimeRange other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }

    public boolean contains(TimeRange other) {
        return !other.start.isBefore(start) && !other.end.isAfter(end);
    }

    public boolean longerThan(Duration duration) {
        return Duration.between(start, end).compareTo(duration) > 0;
    }

    /** Gợi ý theo lưới 15 phút, ưu tiên giờ mong muốn hoặc sớm nhất, không cắt ngắn buổi. */
    public static List<TimeRange> suggest(List<TimeRange> commonFree, int minutes, int limit, Instant preferredAt) {
        return suggest(commonFree, minutes, limit, preferredAt, null);
    }

    public static List<TimeRange> suggest(List<TimeRange> commonFree, int minutes, int limit,
                                          Instant preferredAt, TimeRange omit) {
        if (minutes < 15 || minutes > 480 || minutes % 15 != 0)
            throw DomainException.invalid("INVALID_DURATION", "Thời lượng 15–480 phút, bội số 15.");
        if (limit < 1 || limit > 30)
            throw DomainException.invalid("INVALID_LIMIT", "Số gợi ý từ 1 đến 30.");
        var results = new ArrayList<TimeRange>();
        for (var range : commonFree.stream().sorted(Comparator.comparing(TimeRange::start)).toList()) {
            long sec = range.start.getEpochSecond();
            long ceil = Math.floorDiv(sec, 900) * 900;
            if (ceil != sec || range.start.getNano() != 0) ceil += 900;
            Instant cursor = Instant.ofEpochSecond(ceil);
            while (!cursor.plusSeconds(minutes * 60L).isAfter(range.end)) {
                var slot = new TimeRange(cursor, cursor.plusSeconds(minutes * 60L));
                if (!slot.equals(omit)) results.add(slot);
                if (preferredAt == null && results.size() == limit) return List.copyOf(results);
                cursor = cursor.plusSeconds(900);
            }
        }
        // Xếp hạng trước khi lấy top N, nếu bằng nhau chọn giờ sớm hơn.
        if (preferredAt != null)
            results.sort(Comparator.comparing((TimeRange r) -> Duration.between(preferredAt, r.start).abs())
                    .thenComparing(TimeRange::start));
        return results.stream().limit(limit).toList();
    }
}
