package vn.edu.timebank.bootstrap.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import vn.edu.timebank.example.adapter.out.memory.InMemorySkillCatalog;
import vn.edu.timebank.example.application.port.in.GetSkillQuery;
import vn.edu.timebank.example.application.service.GetSkillService;

@Configuration(proxyBeanMethods = false)
@Profile("example & !example-postgres")
public class ExampleConfiguration {
    @Bean
    GetSkillQuery exampleQuery() {
        return new GetSkillService(new InMemorySkillCatalog());
    }
}
