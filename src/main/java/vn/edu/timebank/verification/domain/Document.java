package vn.edu.timebank.verification.domain;

import java.time.Instant;
import java.util.UUID;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.shared.domain.VisibleText;

public record Document(UUID id, UUID ownerId, String ownerName, String title, String skillCode, String skillName,
                       Integer level, boolean visible, String mediaType, int byteCount, int pages, Instant createdAt, String reviewState) {

    public static String checkedTitle(String title) {
        String value = title == null ? "" : title.strip();
        if (!VisibleText.ok(value) || value.codePointCount(0, value.length()) > 120 ||
                value.codePoints().anyMatch(Character::isISOControl)) {
            throw DomainException.invalid("INVALID_TITLE", "Tên chứng chỉ cần từ 1 đến 120 ký tự.");
        }
        return value;
    }

    public record SealedFile(byte[] nonce, byte[] ciphertext, byte[] digest) {}
    public enum Action { UPLOAD, DETAIL, PREVIEW, ORIGINAL, MY_LIST, ADMIN_LIST }
}
