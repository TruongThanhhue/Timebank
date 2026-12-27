package vn.edu.timebank.verification.application.port.out;

import java.util.Map;
import java.util.UUID;
import vn.edu.timebank.verification.domain.Proof.Signed;

/** Sự kiện mới nhất của từng phiên bản, sau khi đã kiểm tra toàn bộ chữ ký và mốc đối chiếu. */
public interface VerifiedProofs {
    Map<UUID, Signed> latest();
}
