package vn.edu.timebank.trust.application.port.out;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import vn.edu.timebank.trust.domain.Rating;

/** Những gì RatingService cần từ database. Mỗi trang trả tối đa 21 dòng, dòng thứ 21 chỉ để biết còn trang sau. */
public interface RatingRepository {
    void add(UUID contract, UUID rater, Rating rating);
    List<Map<String, Object>> waiting(UUID rater);
    List<Map<String, Object>> sent(UUID rater, int offset);
    List<Map<String, Object>> received(UUID ratee, int offset);
    List<Map<String, Object>> reputation(UUID member);
    List<Map<String, Object>> about(UUID member, int offset);
    List<Map<String, Object>> given(UUID member, int offset);
    boolean hide(UUID admin, UUID rating, boolean hidden);      // false: không có, hoặc liên quan tới chính admin
}
