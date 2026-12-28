package vn.edu.timebank.trust.application.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import vn.edu.timebank.trust.application.port.in.RatingUseCase;
import vn.edu.timebank.trust.application.port.out.RatingRepository;
import vn.edu.timebank.trust.domain.Rating;
import static vn.edu.timebank.shared.domain.DomainException.*;

/** Ai được đánh giá, tới khi nào và khi nào đánh giá hiện ra: xem view tb.rating_board. */
public final class RatingService implements RatingUseCase {
    private final RatingRepository ratings;

    public RatingService(RatingRepository ratings) { this.ratings = ratings; }

    @Override public void rate(UUID me, UUID contract, int stars, List<String> tags, String comment) {
        ratings.add(contract, me, new Rating(stars, tags, comment));
    }
    @Override public List<Map<String, Object>> waiting(UUID me) { return ratings.waiting(me); }
    @Override public List<Map<String, Object>> sent(UUID me, int page) { return ratings.sent(me, offset(page)); }
    @Override public List<Map<String, Object>> received(UUID me, int page) { return ratings.received(me, offset(page)); }
    @Override public List<Map<String, Object>> reputation(UUID member) { return ratings.reputation(member); }
    @Override public List<Map<String, Object>> about(UUID member, int page) { return ratings.about(member, offset(page)); }
    @Override public List<Map<String, Object>> given(UUID member, int page) { return ratings.given(member, offset(page)); }

    @Override public void hide(UUID admin, UUID rating, boolean hidden) {
        if (!ratings.hide(admin, rating, hidden))
            throw notFound("RATING_NOT_FOUND", "Không có đánh giá này, hoặc đánh giá liên quan tới chính bạn.");
    }

    private static int offset(int page) {
        if (page < 0 || page > 1000) throw invalid("INVALID_PAGE", "Trang không hợp lệ.");
        return page * 20;
    }
}
