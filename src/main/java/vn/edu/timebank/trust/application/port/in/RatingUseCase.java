package vn.edu.timebank.trust.application.port.in;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Các việc của F07. me là người đang đăng nhập. role trong kết quả luôn là vai của người ĐƯỢC đánh giá. */
public interface RatingUseCase {
    void rate(UUID me, UUID contract, int stars, List<String> tags, String comment);
    List<Map<String, Object>> waiting(UUID me);                 // hợp đồng đã xong, còn hạn, tôi chưa đánh giá
    List<Map<String, Object>> sent(UUID me, int page);
    List<Map<String, Object>> received(UUID me, int page);      // chỉ gồm đánh giá đã hiện

    List<Map<String, Object>> reputation(UUID member);          // điểm uy tín theo từng vai
    List<Map<String, Object>> about(UUID member, int page);     // ai cũng xem được, không có tên người viết

    List<Map<String, Object>> given(UUID member, int page);     // người này đã đánh giá người khác thế nào, không có tên người được đánh giá

    void hide(UUID admin, UUID rating, boolean hidden);         // chỉ ADMIN: ẩn hoặc hiện lại lời nhận xét
}
