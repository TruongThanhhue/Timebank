package vn.edu.timebank.verification.application.port.in;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Chứng chỉ trên hồ sơ công khai. Chủ tự chuyển giữa Riêng tư và Công khai lúc nào cũng được. */
public interface CredentialSharing {
    /** Chưa được chứng thực, hoặc chứng thực hết hiệu lực: level, issuer, validUntil là null và pages là 0. */
    record Card(UUID id, String title, String skillCode, String skillName, Integer level, String issuer,
                LocalDate validUntil, int pages) {}
    record Page(List<Card> items, boolean hasNext) {}

    void setPublic(UUID actor, UUID document, boolean visible);
    Page list(UUID owner, int page);
    byte[] image(UUID viewer, UUID owner, UUID document, int page);
}
