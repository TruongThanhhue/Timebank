package vn.edu.timebank.identity.application.port.in;

import java.util.Optional;
import java.util.UUID;
import vn.edu.timebank.shared.domain.WorkMode;

/** Cổng vào cho các mô-đun khác (marketplace, negotiation, ...) cần tra cứu thành viên. */
public interface MemberQuery {

    record MemberSummary(UUID id, String displayName, WorkMode preferredMode) {}

    boolean isActive(UUID memberId);

    Optional<MemberSummary> summary(UUID memberId);
}
