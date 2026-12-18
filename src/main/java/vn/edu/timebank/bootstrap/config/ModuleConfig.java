package vn.edu.timebank.bootstrap.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ModuleConfig {

    /** Đồng hồ dùng chung; test thay bằng Clock cố định. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
