package vn.edu.timebank.assistant.application.port.in;

import java.util.UUID;

public interface AssistantUseCase {
    String ask(UUID member, String question);
}
