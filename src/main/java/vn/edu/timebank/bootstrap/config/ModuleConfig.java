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

    @org.springframework.context.annotation.Bean
    vn.edu.timebank.ledger.application.port.in.StatementUseCase statementUseCase(
            vn.edu.timebank.ledger.application.port.out.LedgerPort ledger) {
        return new vn.edu.timebank.ledger.application.service.StatementService(ledger);
    }
}
