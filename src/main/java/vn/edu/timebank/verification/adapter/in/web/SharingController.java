package vn.edu.timebank.verification.adapter.in.web;

import java.security.Principal;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.verification.application.port.in.CredentialSharing;
import vn.edu.timebank.verification.application.port.in.CredentialSharing.Page;

@RestController
@RequestMapping("/api/v1")
public class SharingController {
    record Visibility(boolean visible) {}
    private final CredentialSharing shares;
    public SharingController(CredentialSharing shares) { this.shares = shares; }

    @PutMapping("/credentials/{id}/public") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setPublic(Principal user, @PathVariable UUID id, @RequestBody Visibility body) {
        shares.setPublic(UUID.fromString(user.getName()),id,body.visible());
    }

    @GetMapping("/profiles/{owner}/credentials")
    public ResponseEntity<Page> list(@PathVariable UUID owner, @RequestParam(defaultValue="0") int page) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(shares.list(owner,page));
    }

    @GetMapping("/profiles/{owner}/credentials/{id}/pages/{page}")
    public ResponseEntity<byte[]> image(Principal user, @PathVariable UUID owner, @PathVariable UUID id,
                                        @PathVariable int page) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_PNG)
                .body(shares.image(UUID.fromString(user.getName()),owner,id,page));
    }
}
