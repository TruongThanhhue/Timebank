package vn.edu.timebank.assistant.application.port.out;

import java.time.Instant;
import java.util.*;
import vn.edu.timebank.assistant.domain.Search;

public interface ConversationPort {
    record Head(UUID id,String title,int revision) {}
    record Turn(String display,String answer,List<DataPort.Row> cards,List<String> filters) {}
    record History(UUID id,int revision,Search context,List<Turn> turns) {}
    record Listing(String skill,String title,String mode,long price,boolean teaching,boolean published) {}
    List<Head> list(UUID me);
    History read(UUID me,UUID id);
    UUID save(UUID me,UUID id,int revision,Search context,Turn turn);
    void delete(UUID me,UUID id);
    List<Listing> offers(UUID me);
    boolean offer(UUID me,Listing listing);
    record Slot(Instant start,Instant end) {}
    Slot slot(UUID me,UUID job);
    boolean slot(UUID me,UUID job,Instant start,Instant end);
}
