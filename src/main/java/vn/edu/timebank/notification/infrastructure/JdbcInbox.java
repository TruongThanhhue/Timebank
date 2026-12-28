package vn.edu.timebank.notification.infrastructure;

import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.notification.application.port.in.Inbox;
import vn.edu.timebank.notification.application.port.in.RiskQuery;
import static vn.edu.timebank.shared.domain.DomainException.*;

@Repository
public class JdbcInbox implements Inbox, RiskQuery {
    private final JdbcTemplate db;

    public JdbcInbox(@Qualifier("businessJdbc") JdbcTemplate db) { this.db=db; }

    @Override public List<Item> list(UUID member, Long before, boolean unread, int size) {
        if (size < 1 || size > 50 || before != null && before < 1)
            throw invalid("INBOX_PAGE", "Hãy lấy từ 1 đến 50 thông báo mỗi lần và dùng mã trang hợp lệ.");
        String sql = "SELECT id,body,created_at,category,read_at,ref_id FROM tb.notification WHERE member_id=?"
                + (unread ? " AND read_at IS NULL" : "") + (before==null ? "" : " AND id<?")
                + " ORDER BY id DESC LIMIT ?";
        return db.query(sql, (r,n)->{
            Timestamp read = r.getTimestamp("read_at");
            return new Item(r.getString("id"),r.getString("body"),r.getTimestamp("created_at").toInstant(),
                    r.getString("category"),read==null ? null : read.toInstant(),r.getObject("ref_id",UUID.class));
        },before==null ? new Object[]{member,size} : new Object[]{member,before,size});
    }

    @Override public Status status(UUID member) {
        return db.queryForObject("""
                SELECT (SELECT count(*) FROM tb.notification WHERE member_id=? AND read_at IS NULL),
                       (SELECT max(id) FROM tb.notification WHERE member_id=?)
                """, (r,n)->new Status(r.getLong(1),r.getString(2)),member,member);
    }

    @Override public void mark(UUID member,long id) {
        if (!Boolean.TRUE.equals(db.queryForObject("SELECT tb.read_notice(?,?)",Boolean.class,member,id)))
            throw notFound("NOTICE","Không tìm thấy thông báo.");
    }

    @Override public long markThrough(UUID member,long through) {
        if (through<1) throw invalid("INBOX_ID","Mã thông báo không hợp lệ.");
        return db.queryForObject("SELECT tb.read_inbox(?,?)",Long.class,member,through);
    }

    @Override public long remind() {
        return db.queryForObject("SELECT tb.send_reminders()",Long.class);
    }

    @Override public List<Pair> suspects(UUID admin) {
        return db.query("""
                SELECT * FROM tb.risk_pairs(?) ORDER BY contracts DESC, latest DESC,member_a,member_b
                """, (r,n)->new Pair(r.getObject(1,UUID.class),r.getObject(2,UUID.class),r.getLong(3),
                        r.getLong(4),r.getLong(5),r.getString(6),r.getTimestamp(7).toInstant()),admin);
    }

    @Override public List<Group> clones(UUID admin) {
        return db.query("""
                SELECT mailbox,array_to_string(members,',') FROM tb.clone_hints(?)
                ORDER BY cardinality(members) DESC,mailbox
                """,(r,n)->new Group(r.getString(1),r.getString(2)),admin);
    }

    @Override public String alerts(UUID admin) {
        return db.queryForObject("SELECT tb.risk_alerts(?)::text",String.class,admin);
    }

    @Override public long scan() {
        return db.queryForObject("SELECT tb.scan_risks()",Long.class);
    }

    @Override public void review(UUID admin,UUID alert,String state,String reason) {
        String text=reason==null ? "" : reason.strip();
        if (!"ACKNOWLEDGED".equals(state) && !"DISMISSED".equals(state)) throw invalid("ALERT_STATE","Trạng thái không hợp lệ.");
        int length=text.codePointCount(0,text.length()); // đếm như PostgreSQL, emoji là một ký tự
        if (length>500 || state.equals("DISMISSED") && length<10)
            throw invalid("ALERT_REASON","Ghi lý do bỏ qua từ 10 đến 500 ký tự.");
        if (!Boolean.TRUE.equals(db.queryForObject("SELECT tb.review_alert(?,?,?,?)",Boolean.class,admin,alert,state,
                text.isEmpty() ? null : text)))
            throw conflict("ALERT_CHANGED","Cảnh báo không còn hoặc đã được xử lý. Hãy làm mới danh sách.");
    }

    @Override public void handle(UUID admin,UUID alert,Penalty p) {
        String text=p.reason()==null ? "" : p.reason().strip();
        int length=text.codePointCount(0,text.length());
        if (length<10 || length>500) throw invalid("ALERT_REASON","Ghi lý do xử lý từ 10 đến 500 ký tự.");
        if (p.coins()<0 || p.coins()>100) throw invalid("FINE","Phạt từ 0 đến 100 TimeCoin.");
        try {
            if (!Boolean.TRUE.equals(db.queryForObject("SELECT tb.handle_alert(?,?,?,?,?,?,?)",Boolean.class,
                    admin,alert,p.member(),p.coins(),p.stars(),p.lock(),text)))
                throw conflict("ALERT_CHANGED","Cảnh báo đã thay đổi hoặc người này đã được xử lý. Hãy làm mới danh sách.");
        } catch (DataAccessException e) {
            throw switch (e.getMostSpecificCause() instanceof SQLException cause ? String.valueOf(cause.getSQLState()) : "") {
                case "F4901" -> conflict("FINE_OVER_BALANCE","Người này không đủ TimeCoin để phạt mức đó. Hãy giảm số TimeCoin phạt.");
                case "F4902" -> conflict("ADMIN_ACCOUNT","Không khóa được tài khoản quản trị viên.");
                case "23502","23514" -> invalid("FINE","Mức phạt không hợp lệ.");
                default -> e;
            };
        }
    }
}
