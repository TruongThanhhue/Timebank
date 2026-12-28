package vn.edu.timebank.notification.adapter.in.web;

import java.io.IOException;
import java.security.Principal;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import vn.edu.timebank.notification.application.port.in.Inbox;
import vn.edu.timebank.notification.application.port.in.InboxEvents;

@RestController
@RequestMapping("/api/v1/me/notifications")
public class InboxController {
    private final Inbox inbox;
    private final InboxEvents events;

    public InboxController(Inbox inbox, InboxEvents events) { this.inbox=inbox; this.events=events; }

    private static UUID member(Principal actor) { return UUID.fromString(actor.getName()); }

    @GetMapping
    public List<Inbox.Item> list(Principal actor, @RequestParam(required=false) Long before,
            @RequestParam(defaultValue="false") boolean unread, @RequestParam(defaultValue="50") int size) {
        return inbox.list(member(actor),before,unread,size);
    }

    @GetMapping("/status")
    public Inbox.Status status(Principal actor) { return inbox.status(member(actor)); }

    @PutMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(Principal actor,@PathVariable long id) { inbox.mark(member(actor),id); }

    public record Marked(long changed) {}

    @PutMapping("/read-all")
    public Marked readAll(Principal actor,@RequestParam long through) {
        return new Marked(inbox.markThrough(member(actor),through));
    }

    /** Chỉ đẩy tín hiệu. Trình duyệt gọi lại API có xác thực để nhận nội dung và số tin. */
    @GetMapping(value="/events",produces=MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> stream(JwtAuthenticationToken actor) {
        long remaining = Duration.between(Instant.now(),actor.getToken().getExpiresAt()).toMillis();
        SseEmitter emitter = new SseEmitter(Math.max(1,Math.min(120000,remaining)));
        Runnable changed = () -> send(emitter,SseEmitter.event().name("inbox").data("refresh"));
        Runnable end = events.watch(member(actor),changed,
                ()->send(emitter,SseEmitter.event().comment("ping")),emitter::complete);
        emitter.onTimeout(()->{ end.run(); emitter.complete(); });
        emitter.onError(error->end.run());
        emitter.onCompletion(end);
        changed.run();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).header("X-Accel-Buffering","no").body(emitter);
    }

    private static void send(SseEmitter emitter,SseEmitter.SseEventBuilder event) {
        try { emitter.send(event); }
        catch (IOException | IllegalStateException ex) { emitter.complete(); }
    }
}
