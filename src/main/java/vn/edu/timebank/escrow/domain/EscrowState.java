package vn.edu.timebank.escrow.domain;

/** READY: đã chọn người, chưa giữ tiền. CLOSED: tin đóng trước khi giữ tiền. Bốn trạng thái cuối là đã quyết toán. */
public enum EscrowState { READY, CLOSED, HELD, STARTED, SUBMITTED, FROZEN, RELEASED, REFUNDED, CANCELLED, RESOLVED }
