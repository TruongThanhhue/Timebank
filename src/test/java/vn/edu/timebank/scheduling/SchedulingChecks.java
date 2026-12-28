package vn.edu.timebank.scheduling;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;
import java.util.UUID;
import vn.edu.timebank.scheduling.application.port.in.SchedulingUseCase.Invitation;
import vn.edu.timebank.scheduling.application.port.out.ActiveMembers;
import vn.edu.timebank.scheduling.application.port.out.ScheduleStore;
import vn.edu.timebank.scheduling.application.service.SchedulingService;
import vn.edu.timebank.scheduling.domain.Availability;
import vn.edu.timebank.scheduling.domain.Booking;
import vn.edu.timebank.scheduling.domain.TimeRange;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.shared.domain.SkillCode;

/** Cùng bộ kiểm thử cho JUnit và lệnh java độc lập. */
public final class SchedulingChecks {
    private static final Instant NOW = Instant.parse("2030-01-01T00:00:00Z");
    private static final Instant START = NOW.plusSeconds(3600), MID = START.plusSeconds(3600), END = MID.plusSeconds(3600);
    private static final UUID A = UUID.randomUUID(), B = UUID.randomUUID(), C = UUID.randomUUID();
    private static final ActiveMembers MEMBERS = new ActiveMembers() {
        public boolean isActive(UUID id) { return List.of(A,B,C).contains(id); }
        public boolean offers(UUID id, SkillCode code) { return !NO_SKILL.contains(id) && "java".equals(code.value()); }
    };
    /** Người đã gỡ kỹ năng khỏi hồ sơ. */
    private static final java.util.Set<UUID> NO_SKILL = new java.util.HashSet<>();
    private static int count;

    private static void check(boolean condition, String msg) {
        if (!condition) throw new AssertionError(msg);
        count++;
    }

    private static void error(String code, Runnable fn) {
        try { fn.run(); throw new AssertionError("Expected " + code); }
        catch (DomainException e) { check(e.code().equals(code), "Expected " + code + ", got " + e.code()); }
    }

    private static Invitation invitation(UUID peer, Instant start, Instant end) {
        return new Invitation(peer, "Học Java", "JAVA", "ONLINE", "Ôn OOP", start, end);
    }

    private static SchedulingService at(Fake store, Instant time) {
        return new SchedulingService(store, MEMBERS, Clock.fixed(time,ZoneOffset.UTC));
    }

    public static void run() {
        count = 0;
        var first = new TimeRange(START,MID);
        var next = new TimeRange(MID,END);
        check(!first.overlaps(next), "Adjacent intervals");
        check(first.overlaps(new TimeRange(START.plusSeconds(900),END)), "Overlap");
        error("INVALID_TIME_RANGE", () -> new TimeRange(END,START));
        var slots = TimeRange.suggest(List.of(new TimeRange(START.plusNanos(1),END)),60,3,null);
        check(slots.size()==3 && slots.getFirst().start().equals(START.plusSeconds(900)), "Ceil to grid");
        check(TimeRange.suggest(List.of(first),120,10,null).isEmpty(), "Never shorten a meeting");
        error("INVALID_DURATION", () -> TimeRange.suggest(List.of(first),17,10,null));
        error("INVALID_LIMIT", () -> TimeRange.suggest(List.of(first),30,0,null));
        Fake store = new Fake();
        var service = at(store,NOW);
        error("INVALID_PEER", () -> service.propose(A,invitation(A,START,MID)));
        error("PEER_NOT_FOUND", () -> service.propose(A,invitation(UUID.randomUUID(),START,MID)));
        error("MEMBER_INACTIVE", () -> service.bookings(UUID.randomUUID(),START,END));
        error("INVALID_FUTURE_TIME", () -> service.addAvailability(A,NOW.minusSeconds(60),START,false));
        error("INVALID_DURATION", () -> service.propose(A,invitation(B,START.plusSeconds(60),MID)));
        error("INVALID_TIME_RANGE", () -> service.propose(A,invitation(B,END,MID)));
        error("INVALID_MODE", () -> service.propose(A,new Invitation(B,"Java","java","EITHER",null,START,MID)));
        error("SKILL_NOT_OFFERED", () -> service.propose(A,new Invitation(B,"Java","sql","ONLINE",null,START,MID)));
        var avail = service.addAvailability(A,START,END,false);
        error("AVAILABILITY_NOT_FOUND", () -> service.removeAvailability(B,avail.id()));
        error("SLOT_UNAVAILABLE", () -> service.propose(A,invitation(B,START,MID)));
        for (var member : List.of(B,C)) service.addAvailability(member,START,END,false);
        var busy = service.addAvailability(B,START,START.plusSeconds(900),true);
        var suggestions = service.suggestions(A,B,START,END,60,1,MID,null);
        check(suggestions.size()==1 && suggestions.getFirst().startsAt().equals(MID), "Rank before limit");
        check(service.suggestions(A,B,START,END,60,10,null,null).size()==4, "Subtract busy");
        error("SLOT_UNAVAILABLE", () -> service.propose(A,invitation(B,START,MID)));
        service.removeAvailability(B,busy.id());
        var p = service.propose(A,invitation(B,START,MID));
        var q = service.propose(C,invitation(B,START,MID));
        check(p.status().equals("PENDING") && q.status().equals("PENDING"), "Invitations do not block");
        check(at(store,START).details(A,p.id()).status().equals("EXPIRED"), "Expired");
        error("BOOKING_STARTED", () -> at(store,START).decide(B,p.id(),"ACCEPT",0));
        error("DUPLICATE_BOOKING", () -> service.propose(B,invitation(A,START,MID)));
        error("ONLY_RECIPIENT", () -> service.decide(A,p.id(),"ACCEPT",0));
        error("BOOKING_NOT_FOUND", () -> service.details(C,p.id()));
        error("BOOKING_NOT_FOUND", () -> service.decide(C,p.id(),"CANCEL",0));
        check(service.decide(B,p.id(),"ACCEPT",0).status().equals("CONFIRMED"), "Recipient confirms");
        error("SLOT_UNAVAILABLE", () -> service.decide(B,q.id(),"ACCEPT",0));
        error("SLOT_UNAVAILABLE", () -> service.propose(A,invitation(C,START,MID)));
        error("CONFIRMED_OVERLAP", () -> service.addAvailability(B,START,MID,true));
        error("INVALID_BOOKING_TRANSITION", () -> service.decide(B,p.id(),"COMPLETE",1));
        error("STALE_BOOKING", () -> service.decide(A,p.id(),"CANCEL",0));
        check(service.suggestions(A,B,START,END,60,1,START,p.id()).getFirst().startsAt()
                .equals(START.plusSeconds(900)), "Skip original before limit");
        var change = service.reschedule(A,p.id(),MID,END,1);
        check(change.startsAt().equals(START) && change.change().author().equals(A), "Keep old slot");
        error("ONLY_COUNTERPART", () -> service.decide(A,p.id(),"ACCEPT_CHANGE",2));
        error("SLOT_UNAVAILABLE", () -> service.decide(B,q.id(),"ACCEPT",0));
        check(service.decide(B,p.id(),"REJECT_CHANGE",2).startsAt().equals(START), "Reject keeps original");
        service.reschedule(B,p.id(),MID,END,3);
        var clash = service.propose(C,invitation(B,MID,END));
        service.decide(B,clash.id(),"ACCEPT",0);
        error("SLOT_UNAVAILABLE", () -> service.decide(A,p.id(),"ACCEPT_CHANGE",4));
        check(service.details(B,p.id()).startsAt().equals(START), "Conflict preserves original");
        service.decide(C,clash.id(),"CANCEL",1);
        check(service.decide(A,p.id(),"ACCEPT_CHANGE",4).startsAt().equals(MID), "Move on acceptance");
        check(service.decide(B,q.id(),"ACCEPT",0).status().equals("CONFIRMED"), "Old slot freed");
        check(service.decide(B,q.id(),"CANCEL",1).status().equals("CANCELLED"), "Recipient cancels");
        var another = service.propose(A,invitation(C,START,MID));
        check(service.decide(C,another.id(),"REJECT",0).status().equals("REJECTED"), "Reject");
        var after = at(store,END);
        var half = after.decide(A,p.id(),"COMPLETE",5);
        check(half.requesterDone() && !half.recipientDone() && half.status().equals("CONFIRMED"), "First completion");
        error("INVALID_BOOKING_TRANSITION", () -> after.decide(A,p.id(),"COMPLETE",6));
        check(after.decide(B,p.id(),"COMPLETE",6).status().equals("COMPLETED"), "Both completed");
        error("BOOKING_STARTED", () -> after.decide(B,p.id(),"CANCEL",7));
        store.throttle = true;
        error("INVITATION_LIMIT", () -> service.propose(A,invitation(B,START,MID)));
        boundaries();
    }

    /** Giá trị biên của khung giờ, lịch chồng nhau và kỹ năng bị gỡ sau khi mời. */
    private static void boundaries() {
        var store = new Fake();
        var service = at(store,NOW);
        Instant quarter = NOW.plusSeconds(900);
        for (var member : List.of(A,B,C)) service.addAvailability(member,quarter,quarter.plusSeconds(12*3600),false);
        error("INVALID_TIME_RANGE", () -> service.propose(A,invitation(B,START,START)));
        error("INVALID_TIME_RANGE", () -> service.addAvailability(A,START,START,false));
        error("INVALID_TIME_RANGE", () -> service.propose(A,invitation(B,null,MID)));
        error("INVALID_FUTURE_TIME", () -> service.propose(A,invitation(B,NOW,MID)));
        error("INVALID_FUTURE_TIME", () -> service.propose(A,invitation(B,NOW.minusSeconds(900),MID)));
        error("INVALID_FUTURE_TIME", () -> service.propose(A,invitation(B,START,START.plusSeconds(495*60))));
        error("INVALID_FUTURE_TIME", () -> service.addAvailability(A,START,START.plusSeconds(24*3600+60),false));
        error("INVALID_DURATION", () -> service.propose(A,invitation(B,START,MID.plusSeconds(60))));
        error("INVALID_MINUTE", () -> service.propose(A,invitation(B,START,MID.plusNanos(1))));
        var longest = service.propose(A,invitation(B,START,START.plusSeconds(480*60)));
        service.decide(A,longest.id(),"CANCEL",0);
        var shortest = service.propose(A,invitation(B,quarter,quarter.plusSeconds(900)));
        service.decide(A,shortest.id(),"CANCEL",0);

        // B đã nhận MID đến END. Mọi kiểu chồng giờ bị chặn, hai khung sát nhau thì không.
        var fixed = service.propose(A,invitation(B,MID,END));
        var partial = service.propose(C,invitation(B,MID.plusSeconds(900),END.plusSeconds(900)));
        var inside = service.propose(C,invitation(B,MID.plusSeconds(900),END.minusSeconds(900)));
        var around = service.propose(C,invitation(B,MID.minusSeconds(900),END.plusSeconds(900)));
        var before = service.propose(C,invitation(B,START,MID));
        var after = service.propose(C,invitation(B,END,END.plusSeconds(3600)));
        service.decide(B,fixed.id(),"ACCEPT",0);
        for (var clash : List.of(partial,inside,around))
            error("SLOT_UNAVAILABLE", () -> service.decide(B,clash.id(),"ACCEPT",0));
        for (var touching : List.of(before,after))
            check(service.decide(B,touching.id(),"ACCEPT",0).status().equals("CONFIRMED"), "Adjacent slot is free");

        var late = service.propose(A,invitation(C,END.plusSeconds(7200),END.plusSeconds(10800)));
        NO_SKILL.add(C);
        error("SKILL_NOT_OFFERED", () -> service.decide(C,late.id(),"ACCEPT",0));
        error("SKILL_NOT_OFFERED", () -> service.propose(A,invitation(C,END.plusSeconds(3600),END.plusSeconds(7200))));
        NO_SKILL.clear();
        error("STALE_BOOKING", () -> service.decide(C,late.id(),"ACCEPT",null));
        check(service.decide(C,late.id(),"ACCEPT",0).status().equals("CONFIRMED"), "Skill is back");
    }

    public static void main(String[] args) {
        run();
        System.out.println("PASS: " + count + " F04 checks");
    }

    private static final class Fake implements ScheduleStore {
        final HashMap<UUID,Availability> slots = new HashMap<>();
        final HashMap<UUID,Booking> reservations = new HashMap<>();
        boolean throttle;
        public void lockMembers(List<UUID> ids) {}
        public int recentInvitations(UUID actor,Instant since) { return throttle ? 10 : 0; }
        public List<Availability> availability(UUID m,TimeRange w) {
            return slots.values().stream().filter(a -> a.member().equals(m) && a.range().overlaps(w)).toList();
        }
        public List<Work> work(UUID m) { return List.of(); }
        public Availability add(Availability a) { slots.put(a.id(),a); return a; }
        public boolean remove(UUID m,UUID id) {
            var a = slots.get(id);
            if (a==null || !a.member().equals(m)) return false;
            slots.remove(id);
            return true;
        }
        // Chia tại các biên, sau đó gộp các phần rảnh liền nhau.
        public List<TimeRange> commonFree(UUID a,UUID b,TimeRange w,UUID omit) {
            var points = new TreeSet<>(List.of(w.start(),w.end()));
            slots.values().forEach(s -> { points.add(s.range().start()); points.add(s.range().end()); });
            reservations.values().forEach(s -> { points.add(s.range().start()); points.add(s.range().end()); });
            var result = new ArrayList<TimeRange>();
            Instant previous = null;
            for (Instant point : points.subSet(w.start(),true,w.end(),true)) {
                if (previous != null) {
                    var part = new TimeRange(previous,point);
                    if (free(a,part,omit) && free(b,part,omit)) {
                        var start = !result.isEmpty() && result.getLast().end().equals(previous)
                                ? result.removeLast().start() : previous;
                        result.add(new TimeRange(start,point));
                    }
                }
                previous = point;
            }
            return result;
        }
        private boolean free(UUID m,TimeRange w,UUID omit) {
            var entries = availability(m,w);
            return !entries.isEmpty() && entries.stream().noneMatch(Availability::busy)
                    && reservations.values().stream().noneMatch(b -> b.reserved() && b.involves(m)
                        && !b.id().equals(omit) && b.range().overlaps(w));
        }
        public boolean hasConfirmedOverlap(UUID m,TimeRange w) {
            return reservations.values().stream().anyMatch(b -> b.involves(m) && b.reserved() && b.range().overlaps(w));
        }
        public boolean hasPendingDuplicate(Booking b) {
            return reservations.values().stream().anyMatch(x -> x.involves(b.requester()) && x.involves(b.recipient())
                    && x.range().equals(b.range()) && x.status()==Booking.Status.PENDING);
        }
        public void insert(Booking b) { reservations.put(b.id(),b); }
        public Optional<Booking> find(UUID a,UUID id) { return Optional.ofNullable(reservations.get(id)).filter(b -> b.involves(a)); }
        public void update(Booking b,UUID actor,String action) { reservations.put(b.id(),b); }
        public List<Booking> bookings(UUID a,TimeRange w) {
            return reservations.values().stream().filter(b -> b.involves(a) && b.range().overlaps(w)).toList();
        }
    }
}
