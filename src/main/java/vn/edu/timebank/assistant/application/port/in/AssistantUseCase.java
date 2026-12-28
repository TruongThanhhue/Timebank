package vn.edu.timebank.assistant.application.port.in;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AssistantUseCase {
    record Card(String kind,String id,String title,String note) {}
    record ThreadInfo(UUID id,String title,int revision) {}
    record Message(String display,String answer,List<Card> cards,List<String> filters) {}
    record Conversation(UUID id,int revision,List<Message> turns) {}
    record Reply(String answer,List<Card> cards,boolean ai,UUID threadId,int revision,List<String> filters,boolean more,String status) {}
    record Offer(String skill,String title,String mode,long price,boolean teaching,boolean published) {}
    /** Hai mốc để trống là chưa đặt ca. */
    record Slot(Instant start,Instant end) {}
    Reply ask(UUID me,String question,UUID thread,int revision);
    List<ThreadInfo> threads(UUID me);
    Conversation read(UUID me,UUID thread);
    void delete(UUID me,UUID thread);
    List<Offer> offers(UUID me);
    void offer(UUID me,Offer offer);
    Slot slot(UUID me,UUID job);
    void slot(UUID me,UUID job,Instant start,Instant end);
}
