package vn.edu.timebank.matching.application.service;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import vn.edu.timebank.matching.application.port.in.MatchUseCase;
import vn.edu.timebank.matching.application.port.out.MatchStore;
import vn.edu.timebank.matching.application.port.out.MatchStore.Candidate;
import static vn.edu.timebank.shared.domain.DomainException.*;

public final class MatchService implements MatchUseCase {
    private static final int TOP = 20;
    private static final int INVITES_PER_JOB = 10;
    private static final Comparator<Candidate> BEST =
            Comparator.comparingInt((Candidate c) -> c.fit().score()).reversed();
    private final MatchStore store;

    public MatchService(MatchStore store) { this.store = store; }

    @Override public List<Map<String, Object>> jobs(UUID me, String keyword) {
        String q = keyword.replace("\0", "").strip();           // PostgreSQL không nhận ký tự \0
        if (q.length() > 100) throw invalid("INVALID_KEYWORD", "Từ khóa tối đa 100 ký tự.");
        return top(store.jobs(me, q), Comparator.comparing(Candidate::invited).reversed().thenComparing(BEST));
    }

    @Override public List<Map<String, Object>> workers(UUID me, UUID job) {
        own(me, job);
        return top(store.workers(job), BEST);
    }

    @Override public void invite(UUID me, UUID job, UUID worker) {
        store.lock(job);                                        // KHÓA trước, ĐẾM sau
        own(me, job);
        if (!store.canInvite(job, worker))
            throw conflict("NOT_INVITABLE", "Người này đã được mời hoặc không còn trong gợi ý của tin.");
        if (store.invites(job) >= INVITES_PER_JOB)
            throw tooManyAttempts("INVITE_LIMIT", "Mỗi tin chỉ mời tối đa " + INVITES_PER_JOB + " người.");
        store.invite(job, worker);
    }

    @Override public boolean openToWork(UUID me) { return store.openToWork(me); }
    @Override public void openToWork(UUID me, boolean open) { store.openToWork(me, open); }

    private void own(UUID me, UUID job) {
        var owner = store.owner(job).orElseThrow(() -> notFound("JOB_NOT_FOUND", "Không tìm thấy tin."));
        if (!owner.equals(me)) throw forbidden("NOT_JOB_OWNER", "Chỉ chủ tin xem và mời được người làm.");
    }

    /** Lời mời còn hiệu lực luôn đủ, kể cả khi hơn 20. Bằng điểm thì giữ thứ tự của SQL, vì sorted() ổn định. */
    private static List<Map<String, Object>> top(List<Candidate> all, Comparator<Candidate> order) {
        long invited = all.stream().filter(Candidate::invited).count();
        return all.stream().sorted(order).limit(Math.max(TOP, invited)).map(c -> {
            Map<String, Object> card = new LinkedHashMap<>(c.card());
            card.put("score", c.fit().score());
            return card;
        }).toList();
    }
}
