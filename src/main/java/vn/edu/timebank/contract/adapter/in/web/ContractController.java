package vn.edu.timebank.contract.adapter.in.web;

import java.security.Principal;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.contract.application.port.in.ContractUseCase;
import vn.edu.timebank.contract.application.port.in.ContractUseCase.ContractDetail;

/** F14: chi tiết hợp đồng, bắt đầu, nộp kết quả (tệp/OTP) và mở tranh chấp. Ký quỹ nằm ở EscrowController (F13). */
@RestController
@RequestMapping("/api/v1/contracts")
public class ContractController {
    private static final String KEY = "Idempotency-Key";

    public record Dispute(String reason) {}
    public record Code(String code) {}

    private final ContractUseCase contracts;

    public ContractController(ContractUseCase contracts) {
        this.contracts = contracts;
    }

    private static UUID actor(Principal user) {
        return UUID.fromString(user.getName());
    }

    @GetMapping("/{id}")
    public ContractDetail detail(Principal user, @PathVariable UUID id) {
        return contracts.detail(actor(user), id);
    }

    @PostMapping("/{id}/start")
    public void start(Principal user, @RequestHeader(KEY) UUID key, @PathVariable UUID id) {
        contracts.start(key, actor(user), id);
    }

    @PostMapping("/{id}/dispute")
    public void dispute(Principal user, @RequestHeader(KEY) UUID key, @PathVariable UUID id,
                        @RequestBody(required = false) Dispute body) {
        contracts.dispute(key, actor(user), id, body == null ? null : body.reason());
    }

    /** Thân request là tệp nhị phân (application/octet-stream), tối đa 1 MB. */
    @PostMapping("/{id}/file")
    public void submitFile(Principal user, @RequestHeader(KEY) UUID key, @PathVariable UUID id,
                           @RequestBody(required = false) byte[] data) {
        contracts.submitFile(key, actor(user), id, data);
    }

    @GetMapping(value = "/{id}/file", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ResponseEntity<byte[]> downloadFile(Principal user, @PathVariable UUID id) {
        byte[] content = contracts.downloadFile(actor(user), id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDisposition(ContentDisposition.attachment().filename("ket-qua").build());
        headers.setCacheControl(CacheControl.noStore());
        headers.set("X-Content-Type-Options", "nosniff");
        return ResponseEntity.ok().headers(headers).body(content);
    }

    @PostMapping("/{id}/check-in/otp")
    public ResponseEntity<Code> issueCheckIn(Principal user, @PathVariable UUID id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new Code(contracts.issueCheckIn(actor(user), id)));
    }

    @PostMapping("/{id}/check-in/otp/verify")
    public Map<String, Boolean> verifyCheckIn(Principal user, @RequestHeader(KEY) UUID key, @PathVariable UUID id,
                                          @RequestBody(required = false) Code body) {
        boolean accepted = contracts.verifyCheckIn(key, actor(user), id, body == null ? null : body.code());
        return Map.of("accepted", accepted);
    }

    @PostMapping({"/{id}/otp", "/{id}/check-out/otp"})
    public ResponseEntity<Code> issueOtp(Principal user, @PathVariable UUID id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new Code(contracts.issueOtp(actor(user), id)));
    }

    @PostMapping({"/{id}/otp/verify", "/{id}/check-out/otp/verify"})
    public Map<String, Boolean> verifyOtp(Principal user, @RequestHeader(KEY) UUID key, @PathVariable UUID id,
                                          @RequestBody(required = false) Code body) {
        boolean accepted = contracts.verifyOtp(key, actor(user), id, body == null ? null : body.code());
        return Map.of("accepted", accepted);
    }
}
