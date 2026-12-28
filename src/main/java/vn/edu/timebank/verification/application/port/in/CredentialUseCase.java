package vn.edu.timebank.verification.application.port.in;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface CredentialUseCase {
    record Upload(String title, String skillCode, boolean visible, String mediaType, byte[] bytes) {}
    /** level: cấp quản trị viên đã công nhận, null khi chưa duyệt. visible: đang công khai trên hồ sơ. */
    record Item(UUID id, UUID ownerId, String ownerName, String title, String skillCode, String skillName,
                Integer level, boolean visible, String mediaType, int byteCount, int pages, Instant createdAt, String reviewState) {}
    record Page(List<Item> items, boolean hasNext) {}
    record Content(String mediaType, byte[] bytes) {}

    Item upload(UUID actor, Upload upload);
    Page list(UUID actor, boolean admin, int page, int size);
    Item detail(UUID actor, UUID id);
    Content original(UUID actor, UUID id);
    Content preview(UUID actor, UUID id, int page);
    byte[] previewUpload(Upload upload);
}
