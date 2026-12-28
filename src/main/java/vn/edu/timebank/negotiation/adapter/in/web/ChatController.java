package vn.edu.timebank.negotiation.adapter.in.web;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.negotiation.application.port.in.ChatUseCase;

@RestController
@RequestMapping("/api/v1/negotiations")
public class ChatController {
    record Text(String text) {}
    record Offer(int hours, long price, Instant startsAt) {}

    private final ChatUseCase chat;

    public ChatController(ChatUseCase chat) { this.chat = chat; }

    /** Người gửi lấy từ JWT, không nhận từ JSON nên không giả mạo được. */
    private static UUID me(Principal user) { return UUID.fromString(user.getName()); }

    @GetMapping
    public List<Map<String, Object>> rooms(Principal user, @RequestParam(required = false) UUID before) {
        return chat.rooms(me(user), before);
    }

    @GetMapping("/{room}/messages")
    public List<Map<String, Object>> history(Principal user, @PathVariable UUID room) {
        return chat.history(me(user), room);
    }

    @PostMapping("/{room}/messages") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void send(Principal user, @PathVariable UUID room, @RequestBody Text body) {
        chat.send(me(user), room, body.text());
    }

    /** Gửi kỹ năng, điểm uy tín và CV của tôi vào phòng. */
    @PostMapping("/{room}/profile") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void sendProfile(Principal user, @PathVariable UUID room) { chat.sendProfile(me(user), room); }

    @GetMapping("/{room}/cv/{sender}")
    public ResponseEntity<byte[]> cv(Principal user, @PathVariable UUID room, @PathVariable UUID sender) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_PDF)
                .header("Content-Disposition", "attachment; filename=\"cv.pdf\"").body(chat.cv(me(user), room, sender));
    }

    @PostMapping("/{room}/offers") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void offer(Principal user, @PathVariable UUID room, @RequestBody Offer body) {
        chat.offer(me(user), room, body.hours(), body.price(), body.startsAt());
    }

    @PostMapping("/{room}/offers/{id}/accept") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void accept(Principal user, @PathVariable UUID room, @PathVariable long id) {
        chat.accept(me(user), room, id);
    }
}
