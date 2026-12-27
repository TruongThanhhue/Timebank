package vn.edu.timebank.contract.application.port.in;

import java.time.Instant;
import java.util.UUID;

/** Cổng vào nghiệp vụ F14: hợp đồng, tiến độ, nghiệm thu tệp/OTP và mở tranh chấp. */
public interface ContractUseCase {

    record ContractDetail(
            UUID contractId,
            UUID jobId,
            String jobTitle,
            String skillCode,
            int requiredLevel,
            UUID employerId,
            String employerName,
            UUID workerId,
            String workerName,
            boolean employer,
            long amount,
            String state,
            boolean offline,
            Instant signedAt,
            Instant startsAt,
            Instant endsAt,
            Instant submittedAt,
            Instant autoReleaseAt,
            boolean hasEvidence,
            long penaltyDue,
            long penaltyPaid,
            String terms,
            String termsHash
    ) {}

    /** Xem chi tiết hợp đồng (chỉ người thuê hoặc người làm của hợp đồng). */
    ContractDetail detail(UUID actor, UUID contractId);

    /** Người làm bắt đầu công việc trong khung giờ đã chốt. */
    void start(UUID key, UUID actor, UUID contractId);

    /** Đóng băng khoản ký quỹ và gửi lý do tranh chấp cho ADMIN. */
    void dispute(UUID key, UUID actor, UUID contractId, String reason);

    /** Người làm nộp tệp bằng chứng cho công việc trực tuyến (tối đa 1 MB). */
    void submitFile(UUID key, UUID worker, UUID contractId, byte[] data);

    /** Người thuê hoặc người làm tải tệp bằng chứng đã nộp. */
    byte[] downloadFile(UUID actor, UUID contractId);

    /** Người thuê cấp mã đầu buổi khi đến lịch hẹn tại chỗ. */
    String issueCheckIn(UUID employer, UUID contractId);

    boolean verifyCheckIn(UUID key, UUID worker, UUID contractId, String code);

    /** Người thuê cấp mã OTP 6 số cho công việc tại chỗ đang thực hiện. */
    String issueOtp(UUID employer, UUID contractId);

    /** Người làm nhập mã OTP để nộp kết quả công việc tại chỗ. */
    boolean verifyOtp(UUID key, UUID worker, UUID contractId, String code);
}
