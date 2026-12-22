package vn.edu.timebank.bootstrap.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class ProofDataConfiguration {
    @Bean(destroyMethod="close")
    HikariDataSource proofPool(@Value("${timebank.business.db.url}") String url,
                              @Value("${PROOF_DB_USER:tb_signer_disabled}") String user,
                              @Value("${PROOF_DB_PASSWORD:}") String password) {
        var config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(user);
        config.setPassword(password);
        config.setPoolName("proof");
        config.setMaximumPoolSize(4);
        config.setMinimumIdle(0);
        config.setInitializationFailTimeout(-1);
        config.setConnectionTimeout(5000);
        return new HikariDataSource(config);
    }

    @Bean
    JdbcTemplate proofJdbc(@Qualifier("proofPool") DataSource pool) { return new JdbcTemplate(pool); }

    @Bean
    PlatformTransactionManager proofTx(@Qualifier("proofPool") DataSource pool) {
        return new DataSourceTransactionManager(pool);
    }
}
