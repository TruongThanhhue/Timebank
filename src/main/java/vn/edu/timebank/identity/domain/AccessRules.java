package vn.edu.timebank.identity.domain;

import java.util.UUID;

/**
 * Quy tắc phân quyền thuần (không phụ thuộc Spring). Admin không phải "siêu quyền":
 * mỗi nghiệp vụ có quy tắc riêng.
 */
public final class AccessRules {

    private AccessRules() {}

    /** Xem bản gốc tài nguyên riêng tư (ví dụ chứng chỉ): chủ sở hữu hoặc ADMIN. */
    public static boolean canViewOriginal(UUID actorId, Role actorRole, UUID ownerId) {
        return actorId != null && ownerId != null
                && (actorId.equals(ownerId) || actorRole == Role.ADMIN);
    }

    /** Xét duyệt: phải là ADMIN và không phải chủ sở hữu (không tự duyệt của chính mình). */
    public static boolean canApprove(UUID actorId, Role actorRole, UUID ownerId) {
        return actorId != null && ownerId != null
                && actorRole == Role.ADMIN && !actorId.equals(ownerId);
    }

    /** Sửa hồ sơ cá nhân: chỉ chính chủ; ADMIN cũng không được sửa hồ sơ người khác. */
    public static boolean canEditProfile(UUID actorId, UUID targetId) {
        return actorId != null && actorId.equals(targetId);
    }
}
