package vn.edu.timebank.scheduling.application.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import vn.edu.timebank.scheduling.domain.Availability;
import vn.edu.timebank.scheduling.domain.Booking;
import vn.edu.timebank.scheduling.domain.TimeRange;

public interface ScheduleStore {
    /** Giao dịch ghi giữ khóa đến commit; khóa nhiều thành viên theo một thứ tự toàn cục. */
    void lockMembers(List<UUID> ids);
    List<Availability> availability(UUID member, TimeRange window);
    /** Giờ làm các việc đã chốt trong chat hoặc đã ký quỹ, từ bây giờ trở đi. */
    record Work(String title, TimeRange range, boolean held) {}
    List<Work> work(UUID member);
    Availability add(Availability availability);
    boolean remove(UUID member, UUID id);
    List<TimeRange> commonFree(UUID first, UUID second, TimeRange window, UUID exceptBooking);
    boolean hasConfirmedOverlap(UUID member, TimeRange range);
    boolean hasPendingDuplicate(Booking booking);
    void insert(Booking booking);
    Optional<Booking> find(UUID actor, UUID id);
    void update(Booking booking, UUID actor, String action);
    int recentInvitations(UUID actor, java.time.Instant since);
    List<Booking> bookings(UUID actor, TimeRange window);
}
