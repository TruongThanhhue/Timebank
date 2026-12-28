package vn.edu.timebank.assistant.adapter.out.jdbc;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.sql.Timestamp;
import java.util.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.assistant.application.port.out.ConversationPort;
import vn.edu.timebank.assistant.domain.Search;
import static vn.edu.timebank.shared.domain.DomainException.*;

@Repository
public class JdbcConversations implements ConversationPort {
    private final JdbcTemplate db;
    // V7 stores an empty object when no search has been made yet.
    private final ObjectMapper json=new ObjectMapper().findAndRegisterModules()
        .disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    public JdbcConversations(@Qualifier("businessJdbc") JdbcTemplate db) { this.db=db; }
    @Override public List<Head> list(UUID me) {
        return db.query("SELECT * FROM tb.assistant_threads(?)",
            (r,n)->new Head(r.getObject(1,UUID.class),r.getString(2),r.getInt(3)),me);
    }
    @Override public History read(UUID me,UUID id) {
        var value=db.queryForObject("SELECT tb.chat_read(?,?)::text",String.class,me,id);
        if (value==null) throw notFound("THREAD","Không tìm thấy hội thoại.");
        try {
            var root=json.readTree(value);
            var ctx=root.path("context");
            return new History(id,root.path("revision").asInt(),ctx.has("kind")?json.treeToValue(ctx,Search.class):null,
                    List.of(json.treeToValue(root.path("turns"),Turn[].class)));
        } catch (JsonProcessingException ex) { throw unavailable("HISTORY","Không thể đọc lịch sử hội thoại."); }
    }
    @Override public UUID save(UUID me,UUID id,int revision,Search context,Turn turn) {
        try {
            UUID saved=db.queryForObject("SELECT tb.chat_save(?,?,?,?::jsonb,?::jsonb)",UUID.class,me,id,revision,
                    context==null?"{}":json.writeValueAsString(context),json.writeValueAsString(turn));
            if(saved==null) throw conflict("STALE_THREAD","Hội thoại vừa có câu mới ở nơi khác. Hãy gửi lại câu hỏi.");
            return saved;
        } catch(JsonProcessingException ex) { throw unavailable("HISTORY","Không thể lưu hội thoại."); }
    }
    @Override public void delete(UUID me,UUID id) {
        if (!Boolean.TRUE.equals(db.queryForObject("SELECT tb.chat_delete(?,?)",Boolean.class,me,id)))
            throw notFound("THREAD","Không tìm thấy hội thoại.");
    }
    @Scheduled(fixedDelay=3600000,initialDelay=60000)
    public void cleanup() { db.queryForList("SELECT tb.chat_cleanup()"); }

    @Override public List<Listing> offers(UUID me) {
        return db.query("SELECT * FROM tb.assistant_offers(?)",
            (r,n)->new Listing(r.getString(1),r.getString(2),r.getString(3),r.getLong(4),r.getBoolean(5),r.getBoolean(6)),me);
    }
    @Override public boolean offer(UUID me,Listing o) {
        return db.queryForObject("SELECT tb.assistant_offer(?,?,?,?,?,?,?)",Boolean.class,
            me,o.skill(),o.title(),o.mode(),o.price(),o.teaching(),o.published());
    }
    @Override public Slot slot(UUID me,UUID job) {
        return db.query("SELECT * FROM tb.assistant_slot(?,?)",
            (r,n)->new Slot(r.getTimestamp(1).toInstant(),r.getTimestamp(2).toInstant()),me,job).stream().findFirst().orElse(new Slot(null,null));
    }
    @Override public boolean slot(UUID me,UUID job,Instant start,Instant end) {
        return db.queryForObject("SELECT tb.assistant_slot(?,?,?,?)",Boolean.class,me,job,
            start==null?null:Timestamp.from(start),end==null?null:Timestamp.from(end));
    }
}
