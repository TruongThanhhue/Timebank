package vn.edu.timebank.portfolio.application.port.in;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Ảnh đại diện (avatar), ảnh bìa (cover), CV và công việc trong hồ sơ. */
public interface PortfolioUseCase {
    void upload(UUID me, String kind, byte[] bytes);            // ảnh JPEG hoặc PNG, CV là PDF
    void remove(UUID me, String kind);
    byte[] file(UUID viewer, UUID member, String kind);         // null khi chưa có. CV chỉ chủ xem được ở đây

    /** done=true: đã làm xong và nhận coin. done=false: đã đăng tuyển. 21 dòng, dòng cuối chỉ để biết còn trang sau. */
    List<Map<String, Object>> work(UUID member, boolean done, int page);
}
