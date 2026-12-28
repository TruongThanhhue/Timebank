package vn.edu.timebank.verification.adapter.in.web;

import java.io.IOException;
import java.security.Principal;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.timebank.verification.application.port.in.CredentialUseCase;
import vn.edu.timebank.verification.application.port.in.CredentialUseCase.Content;
import vn.edu.timebank.verification.application.port.in.CredentialUseCase.Item;
import vn.edu.timebank.verification.application.port.in.CredentialUseCase.Page;
import vn.edu.timebank.verification.application.port.in.CredentialUseCase.Upload;

import static org.springframework.http.HttpStatus.CREATED;

@RestController
@RequestMapping("/api/v1")
public class CredentialController {
    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", "jpg", "image/png", "png", "application/pdf", "pdf");
    private final CredentialUseCase credentials;

    public CredentialController(CredentialUseCase credentials) {
        this.credentials = credentials;
    }

    @PostMapping(value = "/credentials", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(CREATED)
    public Item upload(Principal principal, @RequestParam String title, @RequestParam String skillCode,
                       @RequestParam(defaultValue = "false") boolean visible, @RequestParam("file") MultipartFile file) throws IOException {
        return credentials.upload(actor(principal), input(file, title, skillCode, visible));
    }

    @PostMapping(value = "/credentials/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> previewUpload(@RequestParam("file") MultipartFile file) throws IOException {
        return png(credentials.previewUpload(input(file, null, null, false)));
    }

    @GetMapping("/credentials/me")
    public Page mine(Principal principal, @RequestParam(defaultValue = "0") int page,
                     @RequestParam(defaultValue = "10") int size) {
        return credentials.list(actor(principal), false, page, size);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/credentials")
    public Page admin(Principal principal, @RequestParam(defaultValue = "0") int page,
                      @RequestParam(defaultValue = "10") int size) {
        return credentials.list(actor(principal), true, page, size);
    }

    @GetMapping("/credentials/{id}")
    public Item detail(Principal principal, @PathVariable UUID id) {
        return credentials.detail(actor(principal), id);
    }

    @GetMapping("/credentials/{id}/original")
    public ResponseEntity<byte[]> original(Principal principal, @PathVariable UUID id) {
        Content file = credentials.original(actor(principal), id);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header("Content-Disposition", "attachment; filename=\"chung-chi." + EXTENSIONS.get(file.mediaType()) + "\"")
                .contentType(MediaType.parseMediaType(file.mediaType())).body(file.bytes());
    }

    @GetMapping("/credentials/{id}/preview")
    public ResponseEntity<byte[]> preview(Principal principal, @PathVariable UUID id,
                                          @RequestParam(defaultValue = "1") int page) {
        return png(credentials.preview(actor(principal), id, page).bytes());
    }

    private ResponseEntity<byte[]> png(byte[] data) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_PNG).body(data);
    }

    private static UUID actor(Principal principal) { return UUID.fromString(principal.getName()); }

    private static Upload input(MultipartFile file, String title, String skill, boolean visible) throws IOException {
        String name = String.valueOf(file.getOriginalFilename()).toLowerCase(Locale.ROOT).replace(".jpeg", ".jpg");
        String type = file.getContentType();
        // Đuôi tệp không khớp loại khai báo thì bỏ trống loại, CertificateInspector sẽ trả INVALID_FILE.
        if (type == null || !name.endsWith("." + EXTENSIONS.get(type))) type = null;
        return new Upload(title, skill, visible, type, file.getBytes());
    }
}
