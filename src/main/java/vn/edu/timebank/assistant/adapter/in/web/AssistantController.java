package vn.edu.timebank.assistant.adapter.in.web;

import java.security.Principal;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import vn.edu.timebank.assistant.application.port.in.AssistantUseCase;
import vn.edu.timebank.assistant.application.port.in.AssistantUseCase.*;

@RestController
@RequestMapping("/api/v1/assistant")
public class AssistantController {
    public static final class Question {
        public String question;
        public UUID threadId;
        public Integer revision;
    }
    private final AssistantUseCase bot;
    public AssistantController(AssistantUseCase bot) { this.bot=bot; }
    private UUID me(Principal user) { return UUID.fromString(user.getName()); }

    @PostMapping public Reply ask(Principal user,@RequestBody Question q) {
        return bot.ask(me(user),q.question,q.threadId,q.revision==null?0:q.revision);
    }
    @GetMapping("/threads") public List<ThreadInfo> list(Principal user) { return bot.threads(me(user)); }
    @GetMapping("/threads/{id}") public Conversation read(Principal user,@PathVariable UUID id) { return bot.read(me(user),id); }
    @DeleteMapping("/threads/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Principal user,@PathVariable UUID id) { bot.delete(me(user),id); }
    @GetMapping("/offers") public List<Offer> offers(Principal user) { return bot.offers(me(user)); }
    @PutMapping("/offers") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void offer(Principal user,@RequestBody Offer offer) { bot.offer(me(user),offer); }
    @GetMapping("/jobs/{job}/slot") public Slot slot(Principal user,@PathVariable UUID job) { return bot.slot(me(user),job); }
    @PutMapping("/jobs/{job}/slot") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void slot(Principal user,@PathVariable UUID job,@RequestBody Slot slot) { bot.slot(me(user),job,slot.start(),slot.end()); }
    @DeleteMapping("/jobs/{job}/slot") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearSlot(Principal user,@PathVariable UUID job) { bot.slot(me(user),job,null,null); }
}
