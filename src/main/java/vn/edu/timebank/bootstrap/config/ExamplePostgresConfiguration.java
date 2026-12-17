package vn.edu.timebank.bootstrap.config;

import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import vn.edu.timebank.example.adapter.out.jdbc.JdbcSkillCatalog;
import vn.edu.timebank.example.application.port.in.GetSkillQuery;
import vn.edu.timebank.example.application.service.GetSkillService;
import vn.edu.timebank.example.infrastructure.TransactionalSkillQuery;

@Configuration(proxyBeanMethods = false)
@EnableTransactionManagement
@Profile("example-postgres")
public class ExamplePostgresConfiguration {
    @Bean
    DataSource exampleDataSource(@Value("${TB_EXAMPLE_URL}") String url,
                                 @Value("${TB_EXAMPLE_USER}") String user,
                                 @Value("${TB_EXAMPLE_PASSWORD}") String password) {
        return new DriverManagerDataSource(url, user, password);
    }

    @Bean
    DataSourceTransactionManager exampleTx(@Qualifier("exampleDataSource") DataSource source) {
        return new DataSourceTransactionManager(source);
    }

    @Bean
    GetSkillQuery postgresQuery(@Qualifier("exampleDataSource") DataSource source) {
        var catalog = new JdbcSkillCatalog(new JdbcTemplate(source));
        return new TransactionalSkillQuery(new GetSkillService(catalog));
    }
}
