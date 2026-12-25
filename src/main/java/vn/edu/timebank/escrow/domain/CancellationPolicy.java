package vn.edu.timebank.escrow.domain;

/** Phạt hủy kèo động: càng làm xa, hủy càng tốn. Đơn vị bps, 1000 bps = 10%. */
public record CancellationPolicy(int heldBps, int startedBps, int submittedBps) {
    public long penalty(EscrowState state, long amount) {
        int bps = switch (state) {
            case HELD -> heldBps;
            case STARTED -> startedBps;
            case SUBMITTED -> submittedBps;
            default -> 0;
        };
        return amount * bps / 10_000; // làm tròn xuống, giống tb.settle
    }
}
