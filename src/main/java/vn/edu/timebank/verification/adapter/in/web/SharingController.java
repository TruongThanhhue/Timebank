package vn.edu.timebank.verification.adapter.in.web;

import java.security.Principal;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.verification.application.port.in.CredentialSharing;
import vn.edu.timebank.verification.application.port.in.CredentialSharing.*;

@RestController
@RequestMapping("/api/v1")
@PreAuthorize("isAuthenticated()")
public class SharingController {
    private final CredentialSharing shares;
    public SharingController(CredentialSharing shares) { this.shares = shares; }

    @GetMapping("/credentials/{id}/sharing")
    public Setting setting(Principal user, @PathVariable UUID id) {
        return shares.setting(UUID.fromString(user.getName()),id);
    }

    @PutMapping("/credentials/{id}/sharing")
    public Setting publish(Principal user, @PathVariable UUID id, @RequestBody Publish command) {
        return shares.publish(UUID.fromString(user.getName()),id,command);
    }

    @DeleteMapping("/credentials/{id}/sharing")
    public Setting withdraw(Principal user, @PathVariable UUID id) {
        return shares.withdraw(UUID.fromString(user.getName()),id);
    }

    @GetMapping("/profiles/{owner}/credentials")
    public ResponseEntity<Page> list(@PathVariable UUID owner, @RequestParam(defaultValue="0") int page) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(shares.list(owner,page));
    }

    @GetMapping("/profiles/{owner}/credentials/{share}/pages/{page}")
    public ResponseEntity<byte[]> image(Principal user, @PathVariable UUID owner, @PathVariable UUID share,
                                        @PathVariable int page) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_PNG)
                .body(shares.image(UUID.fromString(user.getName()),owner,share,page));
    }
}
