package vn.edu.timebank.identity.application.port.in;

import java.util.UUID;

/**
 * Chính sách sở hữu tài nguyên cho module khác (F11 chứng chỉ, F08 tranh chấp...).
 * Luôn tra vai trò mới nhất theo actorId nên admin vừa bị hạ quyền mất quyền ngay.
 * ownerId phải lấy từ dữ liệu do máy chủ quản lý, không lấy từ request.
 */
public interface AccessPolicy {

    /** Chủ sở hữu hoặc ADMIN. */
    boolean canViewOriginal(UUID actorId, UUID ownerId);

    /** ADMIN và không phải chủ sở hữu. */
    boolean canApprove(UUID actorId, UUID ownerId);

    /** Chỉ chính chủ; ADMIN cũng không được sửa hồ sơ người khác. */
    boolean canEditProfile(UUID actorId, UUID targetId);
}
