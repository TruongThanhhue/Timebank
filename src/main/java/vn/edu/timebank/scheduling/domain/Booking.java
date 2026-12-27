package vn.edu.timebank.scheduling.domain;

import java.time.Instant;
import java.util.UUID;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.shared.domain.SkillCode;
import vn.edu.timebank.shared.domain.WorkMode;

/** Lịch đã xác nhận vẫn có hiệu lực trong khi hai bên thương lượng giờ thay thế. */
public record Booking(UUID id, UUID requester, UUID recipient, String title, SkillCode skill,
                      WorkMode mode, String note, TimeRange range, Status status, Change change,
                      boolean requesterDone, boolean recipientDone, int version,
                      Instant createdAt, Instant updatedAt) {
    public enum Status { PENDING, CONFIRMED, RESCHEDULE_PENDING, REJECTED, CANCELLED, COMPLETED }
    public record Change(UUID author, TimeRange range) {}

    public boolean involves(UUID member) {
        return requester.equals(member) || recipient.equals(member);
    }

    public boolean reserved() {
        return status == Status.CONFIRMED || status == Status.RESCHEDULE_PENDING;
    }

    public String displayedStatus(Instant now) {
        if (status == Status.PENDING && !range.start().isAfter(now)) return "EXPIRED";
        if (change != null && (!change.range().start().isAfter(now) || !range.start().isAfter(now)))
            return Status.CONFIRMED.name();
        return status.name();
    }

    private void participant(UUID actor) {
        if (!involves(actor))
            throw DomainException.notFound("BOOKING_NOT_FOUND", "Không tìm thấy lịch hẹn.");
    }

    private static DomainException invalidState() {
        return DomainException.conflict("INVALID_BOOKING_TRANSITION", "Trạng thái lịch đã thay đổi. Hãy làm mới lịch.");
    }

    private Booking update(Status next, TimeRange slot, Change proposal, boolean a, boolean b, Instant now) {
        return new Booking(id, requester, recipient, title, skill, mode, note, slot, next, proposal,
                a, b, version + 1, createdAt, now);
    }

    public Booking reschedule(UUID actor, TimeRange replacement, Instant now) {
        participant(actor);
        if (!displayedStatus(now).equals("CONFIRMED") || !range.start().isAfter(now)) throw invalidState();
        if (!replacement.start().isAfter(now) || replacement.equals(range))
            throw DomainException.invalid("INVALID_CHANGE", "Chọn một khung giờ mới trong tương lai.");
        return update(Status.RESCHEDULE_PENDING, range, new Change(actor, replacement), false, false, now);
    }

    public Booking decide(UUID actor, String decision, Instant now) {
        participant(actor);
        if ("COMPLETE".equals(decision)) {
            if (!reserved() || now.isBefore(range.end())) throw invalidState();
            boolean byRequester = actor.equals(requester);
            if (byRequester ? requesterDone : recipientDone) throw invalidState();
            boolean a = requesterDone || byRequester, b = recipientDone || !byRequester;
            return update(a && b ? Status.COMPLETED : Status.CONFIRMED, range, null, a, b, now);
        }
        if (!range.start().isAfter(now))
            throw DomainException.conflict("BOOKING_STARTED", "Lịch đã bắt đầu hoặc lời mời đã hết hạn.");
        return switch (decision == null ? "" : decision) {
            case "ACCEPT", "REJECT" -> {
                if (!actor.equals(recipient))
                    throw DomainException.forbidden("ONLY_RECIPIENT", "Chỉ người nhận được trả lời lời mời.");
                if (status != Status.PENDING) throw invalidState();
                yield update("ACCEPT".equals(decision) ? Status.CONFIRMED : Status.REJECTED,
                        range, null, false, false, now);
            }
            case "ACCEPT_CHANGE", "REJECT_CHANGE" -> {
                if (!displayedStatus(now).equals("RESCHEDULE_PENDING")) throw invalidState();
                // Người đề nghị không tự nhận giờ mới được, nhưng được rút đề nghị. Lịch khi đó giữ giờ cũ.
                if ("ACCEPT_CHANGE".equals(decision) && actor.equals(change.author()))
                    throw DomainException.forbidden("ONLY_COUNTERPART", "Chỉ đối tác được nhận giờ mới.");
                yield update(Status.CONFIRMED, "ACCEPT_CHANGE".equals(decision) ? change.range() : range,
                        null, false, false, now);
            }
            case "CANCEL" -> {
                if (!reserved() && !(status == Status.PENDING && actor.equals(requester))) throw invalidState();
                yield update(Status.CANCELLED, range, null, false, false, now);
            }
            default -> throw DomainException.invalid("INVALID_DECISION", "Thao tác lịch hẹn không hợp lệ.");
        };
    }
}
