package vn.edu.timebank.bootstrap.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Bật tác vụ nền (F14 tự giải ngân sau 48 giờ). Có thể tắt riêng khi chạy test bằng timebank.scheduling.enabled=false. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "timebank.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}
