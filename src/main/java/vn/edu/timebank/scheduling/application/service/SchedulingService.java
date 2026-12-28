package vn.edu.timebank.scheduling.application.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import vn.edu.timebank.scheduling.application.port.in.SchedulingUseCase;
import vn.edu.timebank.scheduling.application.port.out.ActiveMembers;
import vn.edu.timebank.scheduling.application.port.out.ScheduleStore;
import vn.edu.timebank.scheduling.domain.Availability;
import vn.edu.timebank.scheduling.domain.Booking;
import vn.edu.timebank.scheduling.domain.TimeRange;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.shared.domain.SkillCode;
import vn.edu.timebank.shared.domain.VisibleText;
import vn.edu.timebank.shared.domain.WorkMode;

public final class SchedulingService implements SchedulingUseCase {
    private final ScheduleStore store;
    private final ActiveMembers members;
    private final Clock clock;

    public SchedulingService(ScheduleStore store, ActiveMembers members, Clock clock) {
        this.store = store; this.members = members; this.clock = clock;
    }

    private TimeRange window(Instant from, Instant to) {
        var range = new TimeRange(from,to);
        if (range.longerThan(Duration.ofDays(31)))
            throw DomainException.invalid("WINDOW_TOO_LONG", "Khoảng tra cứu tối đa 31 ngày.");
        if (from.isBefore(Instant.EPOCH) || to.isAfter(clock.instant().plus(Duration.ofDays(373))))
            throw DomainException.invalid("WINDOW_TOO_FAR", "Khoảng tra cứu nằm ngoài giới hạn cho phép.");
        return range;
    }

    private void active(UUID actor) {
        if (actor == null || !members.isActive(actor))
            throw DomainException.forbidden("MEMBER_INACTIVE", "Tài khoản không hoạt động.");
    }

    private void pair(UUID actor, UUID peer) {
        active(actor);
        if (peer == null || actor.equals(peer))
            throw DomainException.invalid("INVALID_PEER", "Chọn một thành viên khác.");
        if (!members.isActive(peer))
            throw DomainException.notFound("PEER_NOT_FOUND", "Không tìm thấy thành viên hoạt động.");
    }

    private TimeRange future(Instant from, Instant to, Duration max) {
        var range = new TimeRange(from,to);
        Instant now = clock.instant();
        if (!from.isAfter(now) || to.isAfter(now.plus(Duration.ofDays(365))) || range.longerThan(max))
            throw DomainException.invalid("INVALID_FUTURE_TIME", "Chọn khoảng thời gian tương lai trong vòng một năm và đúng giới hạn.");
        if (from.getNano()!=0 || to.getNano()!=0 || from.getEpochSecond()%60!=0 || to.getEpochSecond()%60!=0)
            throw DomainException.invalid("INVALID_MINUTE", "Thời gian phải chính xác đến phút.");
        return range;
    }

    @Override public List<AvailabilityView> availability(UUID actor, Instant from, Instant to) {
        active(actor);
        return store.availability(actor, window(from,to)).stream().map(SchedulingService::view).toList();
    }

    @Override public AvailabilityView addAvailability(UUID actor, Instant from, Instant to, boolean busy) {
        active(actor);
        var range = future(from,to,Duration.ofHours(24));
        store.lockMembers(List.of(actor));
        if (busy && store.hasConfirmedOverlap(actor,range))
            throw DomainException.conflict("CONFIRMED_OVERLAP", "Khoảng bận trùng lịch hẹn đã xác nhận hoặc ca làm đã ký quỹ.");
        return view(store.add(new Availability(UUID.randomUUID(),actor,range,busy)));
    }

    @Override public void removeAvailability(UUID actor, UUID id) {
        active(actor); store.lockMembers(List.of(actor));
        if (!store.remove(actor,id)) throw DomainException.notFound("AVAILABILITY_NOT_FOUND","Không tìm thấy khung giờ.");
    }

    @Override public List<WorkSlot> work(UUID actor) {
        active(actor);
        return store.work(actor).stream().map(w -> new WorkSlot(w.title(),w.range().start(),w.range().end(),w.held())).toList();
    }

    @Override public List<Slot> suggestions(UUID actor, UUID peer, Instant from, Instant to, int minutes,
                                             int limit, Instant preferredAt, UUID replaceId) {
        pair(actor, peer);
        window(from, to);
        var now = clock.instant();
        if (!to.isAfter(now) || to.isAfter(now.plus(Duration.ofDays(365))))
            throw DomainException.invalid("INVALID_WINDOW", "Chọn khoảng tìm kiếm trong vòng một năm tới.");
        if (preferredAt != null && (preferredAt.isBefore(from) || !preferredAt.isBefore(to)))
            throw DomainException.invalid("INVALID_PREFERENCE", "Giờ ưu tiên phải nằm trong khoảng tìm kiếm.");
        TimeRange current = null;
        if (replaceId != null) {
            var existing = find(actor, replaceId);
            if (!existing.involves(peer) || !existing.displayedStatus(now).equals("CONFIRMED")
                    || !existing.range().start().isAfter(now))
                throw DomainException.conflict("NOT_REPLACEABLE", "Không thể đổi giờ cho lịch này.");
            current = existing.range();
        }
        // Ngay cả khi giờ hiện tại đúng mốc 15 phút, chỉ gợi ý các mốc tiếp theo.
        var lower = Instant.ofEpochSecond(now.getEpochSecond() + 1);
        if (from.isBefore(lower)) from = lower;
        if (!from.isBefore(to)) return List.of();
        var free = store.commonFree(actor, peer, new TimeRange(from, to), replaceId);
        return TimeRange.suggest(free, minutes, limit, preferredAt, current).stream()
                .map(r -> new Slot(r.start(), r.end())).toList();
    }

    private TimeRange session(Instant from, Instant to) {
        var range = future(from, to, Duration.ofHours(8));
        if (from.getEpochSecond() % 900 != 0 || to.getEpochSecond() % 900 != 0)
            throw DomainException.invalid("INVALID_DURATION", "Chọn giờ theo mốc 15 phút, thời lượng từ 15 đến 480 phút.");
        return range;
    }

    private void requireSkill(UUID peer, SkillCode skill) {
        if (!members.offers(peer, skill))
            throw DomainException.invalid("SKILL_NOT_OFFERED", "Kỹ năng này chưa có trên hồ sơ đối tác.");
    }

    @Override public BookingView propose(UUID actor, Invitation request) {
        var peer = request.peerId();
        pair(actor, peer);
        var title = request.title() == null ? "" : request.title().strip();
        var note = request.note() == null ? "" : request.note().strip();
        if (!VisibleText.ok(title) || title.codePointCount(0, title.length()) > 160 || note.codePointCount(0, note.length()) > 500 ||
                title.indexOf(0) >= 0 || note.indexOf(0) >= 0)
            throw DomainException.invalid("INVALID_TITLE", "Tiêu đề từ 1 đến 160 ký tự, ghi chú tối đa 500 ký tự.");
        SkillCode skill;
        try { skill = SkillCode.fromInput(request.skillCode()); }
        catch (IllegalArgumentException e) {
            throw DomainException.invalid("INVALID_SKILL", "Cần chọn một kỹ năng hợp lệ.");
        }
        WorkMode mode = switch (request.mode() == null ? "" : request.mode()) {
            case "ONLINE" -> WorkMode.ONLINE;
            case "OFFLINE" -> WorkMode.OFFLINE;
            default -> throw DomainException.invalid("INVALID_MODE", "Chọn trực tuyến hoặc trực tiếp.");
        };
        var range = session(request.startsAt(), request.endsAt());
        store.lockMembers(List.of(actor, peer));
        pair(actor, peer);
        requireSkill(peer, skill);
        if (store.recentInvitations(actor, clock.instant().minusSeconds(60)) >= 10)
            throw DomainException.tooManyAttempts("INVITATION_LIMIT", "Bạn đã gửi 10 lời mời trong một phút. Vui lòng chờ.");
        checkFree(actor, peer, range, null);
        var now = clock.instant();
        var booking = new Booking(UUID.randomUUID(), actor, peer, title, skill, mode, note, range,
                Booking.Status.PENDING, null, false, false, 0, now, now);
        if (store.hasPendingDuplicate(booking))
            throw DomainException.conflict("DUPLICATE_BOOKING", "Đã có lời mời đang chờ cho hai người trong khung giờ này.");
        store.insert(booking);
        return view(booking, now);
    }

    @Override public List<BookingView> bookings(UUID actor, Instant from, Instant to) {
        active(actor);
        Instant now = clock.instant();
        return store.bookings(actor, window(from, to)).stream().map(b -> view(b, now)).toList();
    }

    @Override public BookingView details(UUID actor, UUID id) {
        active(actor);
        return view(find(actor, id), clock.instant());
    }

    private Booking locked(UUID actor, UUID id, Integer version) {
        active(actor);
        var first = find(actor, id);
        store.lockMembers(List.of(first.requester(), first.recipient()));
        var booking = find(actor, id);
        if (version == null || booking.version() != version)
            throw DomainException.conflict("STALE_BOOKING", "Lịch đã thay đổi. Hãy làm mới trước khi tiếp tục.");
        return booking;
    }

    @Override public BookingView reschedule(UUID actor, UUID id, Instant start, Instant end, Integer version) {
        var b = locked(actor, id, version);
        var range = session(start, end);
        var updated = b.reschedule(actor, range, clock.instant());
        pair(b.requester(), b.recipient());
        checkFree(b.requester(), b.recipient(), range, b.id());
        store.update(updated, actor, "RESCHEDULE");
        return view(updated, clock.instant());
    }

    @Override public BookingView decide(UUID actor, UUID id, String decision, Integer version) {
        var b = locked(actor, id, version);
        var updated = b.decide(actor, decision, clock.instant());
        if ("ACCEPT".equals(decision) || "ACCEPT_CHANGE".equals(decision)) {
            pair(b.requester(), b.recipient());
            requireSkill(b.recipient(), b.skill());
            checkFree(b.requester(), b.recipient(), updated.range(), b.id());
        }
        store.update(updated, actor, decision);
        return view(updated, clock.instant());
    }

    private Booking find(UUID actor, UUID id) {
        return store.find(actor,id).orElseThrow(() -> DomainException.notFound("BOOKING_NOT_FOUND","Không tìm thấy lịch hẹn."));
    }

    private void checkFree(UUID a, UUID b, TimeRange range, UUID exceptBooking) {
        if (!range.start().isAfter(clock.instant()) ||
                store.commonFree(a, b, range, exceptBooking).stream().noneMatch(r -> r.contains(range)))
            throw DomainException.conflict("SLOT_UNAVAILABLE","Khung giờ không còn rảnh cho cả hai người. Hãy tìm giờ khác.");
    }

    private static AvailabilityView view(Availability a) {
        return new AvailabilityView(a.id(),a.range().start(),a.range().end(),a.busy());
    }

    private static BookingView view(Booking b, Instant now) {
        String status = b.displayedStatus(now);
        var proposed = "RESCHEDULE_PENDING".equals(status)
                ? new ProposedChange(b.change().author(), b.change().range().start(), b.change().range().end()) : null;
        return new BookingView(b.id(), b.requester(), b.recipient(), b.title(), b.skill().value(),
                b.mode().name(), b.note(), b.range().start(), b.range().end(), status, proposed,
                b.requesterDone(), b.recipientDone(), b.version(), b.createdAt(), b.updatedAt());
    }
}
