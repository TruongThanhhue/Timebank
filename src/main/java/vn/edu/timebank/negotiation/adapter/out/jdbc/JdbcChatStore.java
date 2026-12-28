package vn.edu.timebank.negotiation.adapter.out.jdbc;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.negotiation.application.port.out.ChatStore;
import vn.edu.timebank.negotiation.domain.Offer;

/** Tên sau AS trong ngoặc kép chính là tên trường JSON mà giao diện đọc. */
@Repository
public class JdbcChatStore implements ChatStore {
    private final JdbcTemplate jdbc;

    public JdbcChatStore(@Qualifier("businessJdbc") JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override public List<Map<String, Object>> rooms(UUID me, UUID before) {
        return jdbc.queryForList("""
                SELECT s.id, j.title AS "jobTitle", j.price AS "jobPrice", p.display_name AS "partnerName", p.member_id AS "partnerId",
                       j.employer_id=? AS employer, s.status IN ('SUBMITTED','ACCEPTED') AS open,
                       s.status IN ('SUBMITTED','ACCEPTED') AND j.open AS "canOffer",
                       s.message AS letter, s.submitted_at AS "appliedAt",
                       m.hours AS "agreedHours", m.price AS "agreedPrice", m.starts_at AS "agreedStartsAt"
                FROM tb.job_submission s
                JOIN tb.job j ON j.id=s.job_id
                JOIN tb.member_profile p ON p.member_id IN (j.employer_id,s.worker_id) AND p.member_id<>?
                LEFT JOIN tb.negotiation_message m ON m.room_id=s.id AND m.status='ACCEPTED'
                WHERE ? IN (j.employer_id,s.worker_id) AND (?::uuid IS NULL OR (s.submitted_at,s.id) <
                      (SELECT submitted_at,id FROM tb.job_submission WHERE id=?::uuid))
                ORDER BY s.submitted_at DESC, s.id DESC LIMIT 100
                """, me, me, me, before, before);
    }

    /** 200 tin mới nhất. Đề xuất đang chờ luôn được lấy, dù đã cũ. */
    @Override public List<Map<String, Object>> messages(UUID room) {
        return jdbc.queryForList("""
                SELECT id, sender_id AS "senderId", body AS text, hours, price, starts_at AS "startsAt",
                       status, sent_at AS "sentAt", with_profile AS profile,
                       EXISTS (SELECT FROM tb.sent_cv c WHERE c.room_id=latest.room_id AND c.sender_id=latest.sender_id) AND with_profile AS cv
                FROM (SELECT * FROM tb.negotiation_message WHERE room_id=?
                      ORDER BY coalesce(status,'')='PENDING' DESC, id DESC LIMIT 200) latest
                ORDER BY id
                """, room);
    }

    @Override public void lock(UUID room) {
        jdbc.queryForList("SELECT id FROM tb.job_submission WHERE id=? FOR UPDATE", room);
    }

    @Override public Optional<Room> room(UUID room) {
        return jdbc.query("""
                SELECT j.employer_id, s.worker_id, s.status IN ('SUBMITTED','ACCEPTED'), j.open
                FROM tb.job_submission s JOIN tb.job j ON j.id=s.job_id WHERE s.id=?
                """, (r, n) -> new Room(r.getObject(1, UUID.class), r.getObject(2, UUID.class),
                r.getBoolean(3), r.getBoolean(4)), room).stream().findFirst();
    }

    @Override public Optional<Offer> offer(UUID room, long offerId) {
        return jdbc.query("""
                SELECT sender_id, status, sent_at, starts_at FROM tb.negotiation_message
                WHERE room_id=? AND id=? AND status IS NOT NULL
                """, (r, n) -> new Offer(r.getObject(1, UUID.class), r.getString(2), r.getTimestamp(3).toInstant(),
                r.getTimestamp(4) == null ? null : r.getTimestamp(4).toInstant()), room, offerId).stream().findFirst();
    }

    @Override public int sentLastMinute(UUID room, UUID me) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM tb.negotiation_message
                WHERE room_id=? AND sender_id=? AND sent_at > clock_timestamp() - interval '1 minute'
                """, Integer.class, room, me);
    }

    @Override public void add(UUID room, UUID me, String text, Integer hours, Long price, Instant startsAt) {
        jdbc.update("""
                INSERT INTO tb.negotiation_message(room_id,sender_id,body,hours,price,starts_at,status)
                VALUES(?,?,?,?,?,?,?)
                """, room, me, text, hours, price, startsAt == null ? null : Timestamp.from(startsAt),
                hours == null ? null : "PENDING");
    }

    @Override public void addProfile(UUID room, UUID me, String text) {
        jdbc.update("INSERT INTO tb.negotiation_message(room_id,sender_id,body,with_profile) VALUES(?,?,?,true)", room, me, text);
    }

    @Override public Resume resume(UUID me) {
        return jdbc.queryForObject("SELECT skills, rating, done, cv FROM tb.member_resume WHERE member_id=?",
                (r, n) -> new Resume(List.of((String[]) r.getArray(1).getArray()), r.getString(2), r.getInt(3), r.getBoolean(4)), me);
    }

    @Override public Optional<byte[]> cv(UUID room, UUID sender) {
        return jdbc.query("SELECT bytes FROM tb.sent_cv WHERE room_id=? AND sender_id=?",
                (r, n) -> r.getBytes(1), room, sender).stream().findFirst();
    }

    @Override public void close(UUID room, String status) {
        jdbc.update("UPDATE tb.negotiation_message SET status='COUNTERED' WHERE room_id=? AND status=?", room, status);
    }

    @Override public boolean bothFree(UUID room, long offerId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT tb.can_agree(?,?)", Boolean.class, room, offerId));
    }

    @Override public void accept(UUID room, long offerId) {
        jdbc.update("UPDATE tb.negotiation_message SET status='ACCEPTED' WHERE id=?", offerId);
        jdbc.queryForList("SELECT tb.sign_terms(?)", room);     // F13 chụp điều khoản kèm mã băm
    }
}
