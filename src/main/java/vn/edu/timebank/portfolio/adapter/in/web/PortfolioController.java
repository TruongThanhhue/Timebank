package vn.edu.timebank.portfolio.adapter.in.web;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.portfolio.application.port.in.PortfolioUseCase;

/** Ảnh đại diện, ảnh bìa, CV và công việc trong hồ sơ. */
@RestController
@RequestMapping("/api/v1")
public class PortfolioController {
    private final PortfolioUseCase portfolio;

    public PortfolioController(PortfolioUseCase portfolio) { this.portfolio = portfolio; }

    private static UUID me(Principal user) { return UUID.fromString(user.getName()); }

    /** Thân request là chính tệp đó. */
    @PutMapping(value = "/profile/me/media/{kind}", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void upload(Principal user, @PathVariable String kind, @RequestBody byte[] bytes) {
        portfolio.upload(me(user), kind, bytes);
    }

    @DeleteMapping("/profile/me/media/{kind}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(Principal user, @PathVariable String kind) { portfolio.remove(me(user), kind); }

    /** Chưa có tệp thì trả 204, không phải lỗi. */
    @GetMapping("/members/{id}/media/{kind}")
    public ResponseEntity<byte[]> file(Principal user, @PathVariable UUID id, @PathVariable String kind) {
        byte[] bytes = portfolio.file(me(user), id, kind);
        if (bytes == null) return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
        var response = ResponseEntity.ok().cacheControl(CacheControl.noStore());
        return kind.equals("cv") ? response.contentType(MediaType.APPLICATION_PDF)
                .header("Content-Disposition", "attachment; filename=\"cv.pdf\"").body(bytes)
                : response.contentType(MediaType.IMAGE_PNG).body(bytes);
    }

    @GetMapping("/members/{id}/work")
    public List<Map<String, Object>> work(@PathVariable UUID id, @RequestParam boolean done,
                                          @RequestParam(defaultValue = "0") int page) {
        return portfolio.work(id, done, page);
    }
}
