package vn.edu.timebank.matching.application.port.out;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import vn.edu.timebank.matching.domain.Fit;

/** Những gì MatchService cần từ database. */
public interface MatchStore {
    /** card: các trường gửi ra giao diện. fit: số liệu để chấm điểm. */
    record Candidate(Map<String, Object> card, boolean invited, Fit fit) {}

    List<Candidate> jobs(UUID worker, String keyword);          // keyword rỗng: tin đúng kỹ năng của người này và tin mời họ
    List<Candidate> workers(UUID job);                          // chỉ người đã bật gợi ý
    Optional<UUID> owner(UUID job);
    void lock(UUID job);                                        // giữ khóa tới hết giao dịch
    int invites(UUID job);
    boolean canInvite(UUID job, UUID worker);                   // còn trong danh sách gợi ý và chưa được mời
    void invite(UUID job, UUID worker);
    boolean openToWork(UUID member);
    void openToWork(UUID member, boolean open);
}
