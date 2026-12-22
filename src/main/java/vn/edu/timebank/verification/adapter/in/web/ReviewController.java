package vn.edu.timebank.verification.adapter.in.web;

import java.security.Principal;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.verification.application.port.in.ReviewUseCase;
import vn.edu.timebank.verification.application.port.in.ReviewUseCase.*;

@RestController
@RequestMapping("/api/v1/credentials/{id}/review")
public class ReviewController {
    private final ReviewUseCase reviews;
    public ReviewController(ReviewUseCase reviews) { this.reviews = reviews; }

    private static UUID actor(Principal principal) { return UUID.fromString(principal.getName()); }

    @GetMapping
    public Status status(Principal principal, @PathVariable UUID id) {
        return reviews.status(actor(principal), id);
    }

    @GetMapping("/hints")
    public Hints hints(Principal principal, @PathVariable UUID id, @RequestParam int page) {
        return reviews.suggest(actor(principal), id, page);
    }

    @PostMapping("/draft")
    public Status prepare(Principal principal, @PathVariable UUID id, @RequestBody Draft draft) {
        return reviews.prepare(actor(principal), id, draft);
    }

    @GetMapping("/{revision}/pages/{page}")
    public ResponseEntity<byte[]> page(Principal principal, @PathVariable UUID id,
                                       @PathVariable int revision, @PathVariable int page,
                                       @RequestParam(defaultValue = "false") boolean original) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_PNG)
                .body(reviews.page(actor(principal), id, revision, page, original));
    }

    @PostMapping("/submit")
    public Status submit(Principal principal, @PathVariable UUID id, @RequestBody Confirm confirm) {
        return reviews.submit(actor(principal), id, confirm);
    }

    @PostMapping("/decision")
    @PreAuthorize("hasRole('ADMIN')")
    public Status decide(Principal principal, @PathVariable UUID id, @RequestBody Decision decision) {
        return reviews.decide(actor(principal), id, decision);
    }
}
