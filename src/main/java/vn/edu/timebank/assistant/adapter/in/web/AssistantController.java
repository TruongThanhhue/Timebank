package vn.edu.timebank.assistant.adapter.in.web;

import java.security.Principal;
import java.util.Map;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.assistant.application.port.in.AssistantUseCase;

@RestController
@RequestMapping("/api/v1/assistant")
public class AssistantController {
    public record Question(String question) {}
    private final AssistantUseCase assistant;
    public AssistantController(AssistantUseCase assistant) { this.assistant = assistant; }

    @PostMapping
    public Map<String, String> ask(Principal user, @RequestBody Question body) {
        return Map.of("answer", assistant.ask(UUID.fromString(user.getName()), body.question()));
    }
}
