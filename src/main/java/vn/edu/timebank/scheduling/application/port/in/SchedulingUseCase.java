package vn.edu.timebank.scheduling.application.port.in;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface SchedulingUseCase {
    record Slot(Instant startsAt, Instant endsAt) {}
    record AvailabilityView(UUID id, Instant startsAt, Instant endsAt, boolean busy) {}
    /** Giờ bận tự động từ việc đã chốt trong chat. held: đã ký quỹ. */
    record WorkSlot(String title, Instant startsAt, Instant endsAt, boolean held) {}
    record Invitation(UUID peerId, String title, String skillCode, String mode, String note,
                      Instant startsAt, Instant endsAt) {}
    record ProposedChange(UUID author, Instant startsAt, Instant endsAt) {}
    record BookingView(UUID id, UUID requester, UUID recipient, String title, String skillCode,
                       String mode, String note, Instant startsAt, Instant endsAt, String status,
                       ProposedChange change, boolean requesterDone, boolean recipientDone,
                       int version, Instant createdAt, Instant updatedAt) {}
    List<AvailabilityView> availability(UUID actor, Instant from, Instant to);
    AvailabilityView addAvailability(UUID actor, Instant from, Instant to, boolean busy);
    void removeAvailability(UUID actor, UUID id);
    List<WorkSlot> work(UUID actor);
    List<Slot> suggestions(UUID actor, UUID peer, Instant from, Instant to, int durationMinutes, int limit,
                           Instant preferredAt, UUID replaceId);
    BookingView propose(UUID actor, Invitation invitation);
    List<BookingView> bookings(UUID actor, Instant from, Instant to);
    BookingView details(UUID actor, UUID id);
    BookingView decide(UUID actor, UUID id, String decision, Integer version);
    BookingView reschedule(UUID actor, UUID id, Instant start, Instant end, Integer version);
}
