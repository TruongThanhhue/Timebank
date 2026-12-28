package vn.edu.timebank.assistant.application.port.out;

import java.util.*;
import vn.edu.timebank.assistant.domain.*;

public interface DataPort {
    record Asked(String text, Map<String,Double> units, float[] vector, String model) {}
    record Row(String kind,String id,String title,String note) {}
    record Found(String text,List<Row> rows,String status,Long price,boolean more) {
        public Found(String text,List<Row> rows) { this(text,rows,"OK",null,false); }
    }
    record Ranked(Collection<List<UUID>> rankings,double best) {}
    record Topic(UUID id,String text) {}
    Speller speller();
    /** Mọi hướng dẫn công khai, để AI chọn một. */
    List<Topic> topics();
    Ranked rankHelp(Asked asked);
    double jobScore(UUID me,Asked asked);
    Found help(List<UUID> ids);
    Found search(UUID me,Search query,Asked asked);
    Found wallet(UUID me);
    Found contracts(UUID me);
    Found gifts(UUID me);
}
