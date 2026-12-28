package vn.edu.timebank.scheduling.infrastructure;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.scheduling.application.port.in.SchedulingUseCase;
import vn.edu.timebank.scheduling.application.port.out.ActiveMembers;
import vn.edu.timebank.scheduling.application.port.out.ScheduleStore;
import vn.edu.timebank.scheduling.application.service.SchedulingService;

@Service
@Transactional(transactionManager="businessTx", readOnly=true)
public class TransactionalScheduling implements SchedulingUseCase {
    private final SchedulingService core;
    public TransactionalScheduling(ScheduleStore store, ActiveMembers members, Clock clock) {
        core = new SchedulingService(store,members,clock);
    }
    @Override public List<AvailabilityView> availability(UUID a, Instant f, Instant t) { return core.availability(a,f,t); }
    @Override public List<WorkSlot> work(UUID a) { return core.work(a); }
    @Override public List<Slot> suggestions(UUID a, UUID p, Instant f, Instant t, int m, int l,
                                            Instant preferred, UUID replaceId) {
        return core.suggestions(a,p,f,t,m,l,preferred,replaceId);
    }
    @Override public BookingView details(UUID a, UUID id) { return core.details(a,id); }
    @Override public List<BookingView> bookings(UUID a, Instant f, Instant t) { return core.bookings(a,f,t); }

    @Override @Transactional(transactionManager="businessTx", isolation=Isolation.READ_COMMITTED)
    public AvailabilityView addAvailability(UUID a, Instant f, Instant t, boolean b) { return core.addAvailability(a,f,t,b); }
    @Override @Transactional(transactionManager="businessTx", isolation=Isolation.READ_COMMITTED)
    public void removeAvailability(UUID a, UUID id) { core.removeAvailability(a,id); }
    @Override @Transactional(transactionManager="businessTx", isolation=Isolation.READ_COMMITTED)
    public BookingView propose(UUID actor, Invitation invitation) { return core.propose(actor, invitation); }

    @Override @Transactional(transactionManager="businessTx", isolation=Isolation.READ_COMMITTED)
    public BookingView decide(UUID actor, UUID id, String decision, Integer version) {
        return core.decide(actor, id, decision, version);
    }

    @Override @Transactional(transactionManager="businessTx", isolation=Isolation.READ_COMMITTED)
    public BookingView reschedule(UUID actor, UUID id, Instant from, Instant to, Integer version) {
        return core.reschedule(actor, id, from, to, version);
    }
}
