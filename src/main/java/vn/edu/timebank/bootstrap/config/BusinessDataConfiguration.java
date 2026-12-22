package vn.edu.timebank.bootstrap.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Pool, JdbcTemplate và transaction manager riêng cho các module nghiệp vụ, tách khỏi pool của
 * chatbot. Mọi adapter JDBC nghiệp vụ gắn @Qualifier("businessJdbc"); lớp giao dịch dùng "businessTx".
 */
@Configuration
public class BusinessDataConfiguration {

    @Primary
    @Bean(destroyMethod = "close")
    HikariDataSource businessPool(@Value("${timebank.business.db.url}") String url,
                                  @Value("${timebank.business.db.user}") String user,
                                  @Value("${timebank.business.db.password}") String password) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(user);
        config.setPassword(password);
        config.setPoolName("business");
        config.setMaximumPoolSize(10);
        config.setInitializationFailTimeout(-1);
        return new HikariDataSource(config);
    }

    @Primary
    @Bean
    JdbcTemplate businessJdbc(@Qualifier("businessPool") DataSource businessPool) {
        return new JdbcTemplate(businessPool);
    }

    @Primary
    @Bean
    PlatformTransactionManager businessTx(@Qualifier("businessPool") DataSource businessPool) {
        return new DataSourceTransactionManager(businessPool);
    }
}
