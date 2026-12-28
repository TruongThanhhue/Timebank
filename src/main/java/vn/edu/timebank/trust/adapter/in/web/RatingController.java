package vn.edu.timebank.trust.adapter.in.web;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.trust.application.port.in.RatingUseCase;

/** F07: đánh giá đối tác sau khi xong việc, xem điểm uy tín và nhận xét của một người. */
@RestController
@RequestMapping("/api/v1")
public class RatingController {
    record Body(int stars, List<String> tags, String comment) {}
    record Hidden(boolean hidden) {}

    private final RatingUseCase ratings;

    public RatingController(RatingUseCase ratings) { this.ratings = ratings; }

    private static UUID me(Principal user) { return UUID.fromString(user.getName()); }

    @PostMapping("/contracts/{id}/rating") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rate(Principal user, @PathVariable UUID id, @RequestBody Body body) {
        ratings.rate(me(user), id, body.stars(), body.tags(), body.comment());
    }

    @GetMapping("/me/ratings/waiting")
    public List<Map<String, Object>> waiting(Principal user) { return ratings.waiting(me(user)); }

    @GetMapping("/me/ratings/sent")
    public List<Map<String, Object>> sent(Principal user, @RequestParam(defaultValue = "0") int page) {
        return ratings.sent(me(user), page);
    }

    @GetMapping("/me/ratings/received")
    public List<Map<String, Object>> received(Principal user, @RequestParam(defaultValue = "0") int page) {
        return ratings.received(me(user), page);
    }

    @GetMapping("/members/{id}/reputation")
    public List<Map<String, Object>> reputation(@PathVariable UUID id) { return ratings.reputation(id); }

    @GetMapping("/members/{id}/ratings")
    public List<Map<String, Object>> about(@PathVariable UUID id, @RequestParam(defaultValue = "0") int page) {
        return ratings.about(id, page);
    }

    @GetMapping("/members/{id}/ratings/given")
    public List<Map<String, Object>> given(@PathVariable UUID id, @RequestParam(defaultValue = "0") int page) {
        return ratings.given(id, page);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/admin/ratings/{id}/hidden") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void hide(Principal user, @PathVariable UUID id, @RequestBody Hidden body) {
        ratings.hide(me(user), id, body.hidden());
    }
}
