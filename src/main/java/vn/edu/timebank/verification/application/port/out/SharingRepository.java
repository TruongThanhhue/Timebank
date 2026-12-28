package vn.edu.timebank.verification.application.port.out;

import java.util.List;
import java.util.UUID;

public interface SharingRepository {
    /** version: bản che đã duyệt mới nhất, null khi chưa có bản nào được duyệt. */
    record Shared(UUID document, String title, String skillCode, String skillName, UUID version, int pages) {}

    void setPublic(UUID document, boolean visible);
    /** Chỉ chứng chỉ đang công khai của tài khoản đang hoạt động. document null là lấy tất cả. */
    List<Shared> find(UUID owner, UUID document, int offset, int limit);
}
