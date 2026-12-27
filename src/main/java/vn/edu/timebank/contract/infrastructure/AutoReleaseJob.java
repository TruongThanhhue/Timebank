package vn.edu.timebank.contract.infrastructure;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.edu.timebank.contract.application.port.out.ContractStore;

/** F14: tự giải ngân các hợp đồng đã nộp đủ 48 giờ và hợp lệ (mỗi hợp đồng chạy độc lập). */
@Component
public class AutoReleaseJob {
    private static final Logger LOG = LoggerFactory.getLogger(AutoReleaseJob.class);
    static final int BATCH_LIMIT = 100;

    private final ContractStore store;

    public AutoReleaseJob(ContractStore store) {
        this.store = store;
    }

    @Scheduled(fixedDelayString = "${timebank.contract.auto-release-delay-ms:60000}")
    public void releaseDue() {
        int released = 0;
        try {
            while (released < BATCH_LIMIT && store.releaseNextDue()) {
                released++;
            }
            if (released > 0) {
                LOG.info("F14 tự giải ngân thành công {} hợp đồng.", released);
            }
            // tb.release_due bỏ qua hợp đồng hỏng để không chặn các hợp đồng sau, nên phải báo ra đây.
            var stuck = released < BATCH_LIMIT ? store.stuck() : List.of();
            if (!stuck.isEmpty()) {
                LOG.error("F14 không tự giải ngân được {}. Lý do nằm trong log của PostgreSQL.", stuck);
            }
        } catch (RuntimeException e) {
            LOG.warn("F14 tạm dừng tự giải ngân sau {} hợp đồng ({}).",
                    released, e.getClass().getSimpleName());
        }
    }
}
