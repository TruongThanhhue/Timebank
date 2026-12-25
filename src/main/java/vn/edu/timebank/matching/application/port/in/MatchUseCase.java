package vn.edu.timebank.matching.application.port.in;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 5 việc của F02. me là người đang đăng nhập. */
public interface MatchUseCase {
    List<Map<String, Object>> jobs(UUID me, String keyword);    // việc hợp với tôi, tin mời tôi đứng trước
    List<Map<String, Object>> workers(UUID me, UUID job);       // người hợp với tin của tôi
    void invite(UUID me, UUID job, UUID worker);                // mời một người trong danh sách đó
    boolean openToWork(UUID me);                                // chủ tin có thấy tôi trong gợi ý không
    void openToWork(UUID me, boolean open);
}
