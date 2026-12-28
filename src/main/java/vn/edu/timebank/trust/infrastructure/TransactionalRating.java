package vn.edu.timebank.trust.infrastructure;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.trust.application.port.in.RatingUseCase;
import vn.edu.timebank.trust.application.port.out.RatingRepository;
import vn.edu.timebank.trust.application.service.RatingService;

/** Mỗi hàm là một giao dịch: lưu đánh giá và báo cho đối tác cùng thành công hoặc cùng hoàn tác. */
@Service
@Transactional("businessTx")
public class TransactionalRating implements RatingUseCase {
    private final RatingUseCase core;

    public TransactionalRating(RatingRepository ratings) { core = new RatingService(ratings); }

    @Override public void rate(UUID me, UUID contract, int stars, List<String> tags, String comment) {
        core.rate(me, contract, stars, tags, comment);
    }
    @Override public List<Map<String, Object>> waiting(UUID me) { return core.waiting(me); }
    @Override public List<Map<String, Object>> sent(UUID me, int page) { return core.sent(me, page); }
    @Override public List<Map<String, Object>> received(UUID me, int page) { return core.received(me, page); }
    @Override public List<Map<String, Object>> reputation(UUID member) { return core.reputation(member); }
    @Override public List<Map<String, Object>> about(UUID member, int page) { return core.about(member, page); }
    @Override public List<Map<String, Object>> given(UUID member, int page) { return core.given(member, page); }
    @Override public void hide(UUID admin, UUID rating, boolean hidden) { core.hide(admin, rating, hidden); }
}
