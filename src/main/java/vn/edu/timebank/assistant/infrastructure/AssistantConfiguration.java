package vn.edu.timebank.assistant.infrastructure;

import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.edu.timebank.assistant.application.port.in.AssistantUseCase;
import vn.edu.timebank.assistant.application.port.out.*;
import vn.edu.timebank.assistant.application.service.AssistantService;

/** Không bọc giao dịch quanh cả câu hỏi: chờ AI vài giây mà giữ kết nối database thì hết kết nối. Mỗi lần đọc là một giao dịch riêng. */
@Configuration
public class AssistantConfiguration {
    @Bean AssistantUseCase assistant(AiPort ai, DataPort data, MeaningPort meaning, Clock clock, @Value("${timebank.ai.enabled}") boolean enabled, ConversationPort history) {
        return new AssistantService(ai, data, meaning, clock, enabled, history);
    }
}
