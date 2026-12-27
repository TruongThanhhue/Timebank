package vn.edu.timebank.community.application.port.in;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Cổng vào giám sát gian lận cho ADMIN (F15). Các thao tác nghiệm thu hợp đồng đã gom về module contract (F14). */
public interface AcceptanceUseCase {
    List<Map<String, Object>> suspects(UUID admin);

    List<Map<String, Object>> clones(UUID admin);
}
