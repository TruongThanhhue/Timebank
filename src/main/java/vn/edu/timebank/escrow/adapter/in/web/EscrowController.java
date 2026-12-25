package vn.edu.timebank.escrow.adapter.in.web;

import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.escrow.application.port.in.EscrowUseCase;
import vn.edu.timebank.escrow.application.port.in.EscrowUseCase.EscrowView;

@RestController
@RequestMapping("/api/v1/escrows")
public class EscrowController {
    private static final String KEY = "Idempotency-Key";
    /** termsHash là phiên bản điều khoản đã hiện trên màn hình. */
    record HoldRequest(UUID submissionId, String termsHash) {}
    record HoldResponse(UUID contractId) {}
    record CancelRequest(long penalty) {}

    private final EscrowUseCase escrows;

    public EscrowController(EscrowUseCase escrows) { this.escrows = escrows; }

    /** Người gọi luôn lấy từ JWT, không nhận từ JSON. */
    private static UUID actor(Principal user) { return UUID.fromString(user.getName()); }

    @GetMapping
    public List<EscrowView> list(Principal user, @RequestParam(required = false) UUID before,
                                 @RequestParam(required = false) String state) {
        return escrows.list(actor(user), before, state);
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public HoldResponse hold(Principal user, @RequestHeader(KEY) UUID key, @RequestBody HoldRequest body) {
        return new HoldResponse(escrows.hold(key, actor(user), body.submissionId(), body.termsHash()));
    }

    @PostMapping("/{id}/release") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(Principal user, @RequestHeader(KEY) UUID key, @PathVariable UUID id) {
        escrows.release(key, actor(user), id);
    }

    @PostMapping("/{id}/refund") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void refund(Principal user, @RequestHeader(KEY) UUID key, @PathVariable UUID id) {
        escrows.refund(key, actor(user), id);
    }

    /** penalty là mức phạt người dùng đã thấy trên màn hình khi bấm hủy. */
    @PostMapping("/{id}/cancel") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(Principal user, @RequestHeader(KEY) UUID key, @PathVariable UUID id,
                       @RequestBody CancelRequest body) {
        escrows.cancel(key, actor(user), id, body.penalty());
    }
}
