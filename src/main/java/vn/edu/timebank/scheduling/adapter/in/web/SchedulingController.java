package vn.edu.timebank.scheduling.adapter.in.web;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.scheduling.application.port.in.SchedulingUseCase;

@RestController
@RequestMapping("/api/v1/scheduling")
public class SchedulingController {
    record AvailabilityRequest(Instant startsAt, Instant endsAt, boolean busy) {}
    record ChangeRequest(Instant startsAt, Instant endsAt, Integer version) {}
    record DecisionRequest(String decision, Integer version) {}

    private final SchedulingUseCase useCase;
    public SchedulingController(SchedulingUseCase useCase) { this.useCase = useCase; }

    @GetMapping("/availability")
    public List<SchedulingUseCase.AvailabilityView> availability(Principal actor, @RequestParam Instant from, @RequestParam Instant to) {
        return useCase.availability(member(actor),from,to);
    }
    @PostMapping("/availability") @ResponseStatus(HttpStatus.CREATED)
    public SchedulingUseCase.AvailabilityView add(Principal actor,@RequestBody AvailabilityRequest body) {
        return useCase.addAvailability(member(actor),body.startsAt(),body.endsAt(),body.busy());
    }
    @DeleteMapping("/availability/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(Principal actor,@PathVariable UUID id) { useCase.removeAvailability(member(actor),id); }

    @GetMapping("/work")
    public List<SchedulingUseCase.WorkSlot> work(Principal actor) { return useCase.work(member(actor)); }

    @GetMapping("/suggestions")
    public List<SchedulingUseCase.Slot> suggestions(Principal actor,@RequestParam UUID peerId,
        @RequestParam Instant from,@RequestParam Instant to,@RequestParam int durationMinutes,
        @RequestParam(defaultValue="10") int limit, @RequestParam(required=false) Instant preferredAt,
        @RequestParam(required=false) UUID replaceId) {
        return useCase.suggestions(member(actor),peerId,from,to,durationMinutes,limit,preferredAt,replaceId);
    }

    @PostMapping("/bookings") @ResponseStatus(HttpStatus.CREATED)
    public SchedulingUseCase.BookingView propose(Principal actor,@RequestBody SchedulingUseCase.Invitation body) {
        return useCase.propose(member(actor),body);
    }
    @GetMapping("/bookings")
    public List<SchedulingUseCase.BookingView> bookings(Principal actor,@RequestParam Instant from,@RequestParam Instant to) {
        return useCase.bookings(member(actor),from,to);
    }
    @GetMapping("/bookings/{id}")
    public SchedulingUseCase.BookingView details(Principal actor, @PathVariable UUID id) {
        return useCase.details(member(actor), id);
    }
    @PostMapping("/bookings/{id}/reschedule")
    public SchedulingUseCase.BookingView reschedule(Principal actor, @PathVariable UUID id, @RequestBody ChangeRequest body) {
        return useCase.reschedule(member(actor), id, body.startsAt(), body.endsAt(), body.version());
    }
    @PatchMapping("/bookings/{id}")
    public SchedulingUseCase.BookingView decide(Principal actor,@PathVariable UUID id,@RequestBody DecisionRequest body) {
        return useCase.decide(member(actor),id,body.decision(),body.version());
    }

    private static UUID member(Principal actor) { return UUID.fromString(actor.getName()); }
}
