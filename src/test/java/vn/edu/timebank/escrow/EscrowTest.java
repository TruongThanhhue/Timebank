package vn.edu.timebank.escrow;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.timebank.escrow.domain.*;
import vn.edu.timebank.shared.domain.DomainException;
import static org.junit.jupiter.api.Assertions.*;
import static vn.edu.timebank.escrow.domain.EscrowState.*;

class EscrowTest {
    private final UUID employer = UUID.randomUUID(), worker = UUID.randomUUID();
    private final Instant submitted = Instant.parse("2026-12-24T00:00:00Z");
    private final Instant starts = Instant.parse("2026-12-26T09:00:00Z"), ends = starts.plusSeconds(7200);
    private final CancellationPolicy policy = new CancellationPolicy(0, 1000, 3000);

    private Escrow escrow(EscrowState state) { return escrow(state, false); }
    private Escrow escrow(EscrowState state, boolean offline) { return escrow(state, offline, starts); } // đúng giờ hẹn
    private Escrow escrow(EscrowState state, boolean offline, Instant now) {
        return new Escrow(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Java", 0, employer, "A",
                worker, "B", 45, state, submitted, 4, 2, offline, policy, "{}", "hash", starts, ends, now);
    }

    @Test void penaltyGrowsWithProgress() {
        assertEquals(0, policy.penalty(HELD, 45));
        assertEquals(4, policy.penalty(STARTED, 45));   // 4,5 làm tròn xuống
        assertEquals(13, policy.penalty(SUBMITTED, 45));
        assertEquals(0, policy.penalty(RELEASED, 45));
        assertEquals(4, escrow(CANCELLED).penalty());
    }
    @Test void eachSideSeesOnlyItsActions() {
        assertEquals(List.of("HOLD"), escrow(READY).actions(employer));
        assertEquals(List.of(), escrow(READY).actions(worker));
        assertEquals(List.of("START", "REFUND"), escrow(HELD).actions(worker));
        assertEquals(List.of("RELEASE", "FILE", "DISPUTE"), escrow(SUBMITTED).actions(employer));
        assertEquals(List.of("DISPUTE"), escrow(STARTED).actions(employer));          // V37: không tự hủy
        assertEquals(List.of("OTP", "DISPUTE"), escrow(STARTED, true).actions(employer));
        assertEquals(List.of("SUBMIT", "CANCEL", "DISPUTE"), escrow(STARTED).actions(worker));
        assertEquals(List.of("CHECK_IN", "REFUND", "DISPUTE"), escrow(HELD, true).actions(worker)); // không được đưa mã thì tranh chấp
        assertEquals(List.of("CHECK_IN_CODE", "CANCEL"), escrow(HELD, true).actions(employer));
        Instant before = starts.minusMillis(1);                                         // trước giờ: chưa bắt đầu, chưa tranh chấp
        for (boolean offline : new boolean[]{false, true}) {
            assertEquals(List.of("REFUND"), escrow(HELD, offline, before).actions(worker));
            assertEquals(List.of("CANCEL"), escrow(HELD, offline, before).actions(employer));
        }
        assertEquals(List.of("REFUND"), escrow(HELD, false, ends).actions(worker));     // hết khung giờ
        assertEquals(List.of("REFUND", "DISPUTE"), escrow(HELD, true, ends).actions(worker));
        assertEquals(List.of("CANCEL"), escrow(HELD, true, ends).actions(employer));    // hết giờ thì không cấp mã nữa
        for (var state : List.of(CLOSED, FROZEN, RELEASED, REFUNDED, CANCELLED, RESOLVED))
            assertTrue(escrow(state).actions(employer).isEmpty() && escrow(state).actions(worker).isEmpty());
    }
    @Test void checksPartiesAndAutoRelease() {
        assertDoesNotThrow(() -> escrow(HELD).requireParty(worker));
        assertThrows(DomainException.class, () -> escrow(HELD).requireParty(UUID.randomUUID()));
        assertThrows(DomainException.class, () -> escrow(HELD).requireEmployer(worker));
        assertEquals(submitted.plusSeconds(48 * 3600), escrow(SUBMITTED).autoReleaseAt());
        assertNull(escrow(RELEASED).autoReleaseAt());
    }
}
