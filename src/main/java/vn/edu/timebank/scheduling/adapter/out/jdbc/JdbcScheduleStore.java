package vn.edu.timebank.scheduling.adapter.out.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.scheduling.application.port.out.ScheduleStore;
import vn.edu.timebank.scheduling.domain.Availability;
import vn.edu.timebank.scheduling.domain.Booking;
import vn.edu.timebank.scheduling.domain.TimeRange;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.shared.domain.SkillCode;
import vn.edu.timebank.shared.domain.WorkMode;

@Repository
public class JdbcScheduleStore implements ScheduleStore {
    private final JdbcTemplate jdbc;
    public JdbcScheduleStore(@Qualifier("businessJdbc") JdbcTemplate jdbc) { this.jdbc = jdbc; }

    private static OffsetDateTime db(Instant instant) { return instant.atOffset(ZoneOffset.UTC); }
    private static Instant time(ResultSet rs,String column) throws SQLException {
        return rs.getObject(column,OffsetDateTime.class).toInstant();
    }
    private static TimeRange range(ResultSet rs) throws SQLException {
        return new TimeRange(time(rs,"starts_at"),time(rs,"ends_at"));
    }
    private static final RowMapper<Availability> AVAILABILITY = (rs,n) ->
        new Availability(rs.getObject("id",UUID.class),rs.getObject("member_id",UUID.class),range(rs),rs.getBoolean("busy"));
    private static final RowMapper<Booking> BOOKING = (rs,n) ->
        new Booking(rs.getObject("id",UUID.class),rs.getObject("requester_id",UUID.class),
            rs.getObject("recipient_id",UUID.class),rs.getString("title"),
            new SkillCode(rs.getString("skill_code")), WorkMode.valueOf(rs.getString("work_mode")),
            rs.getString("note"), range(rs), Booking.Status.valueOf(rs.getString("status")),
            rs.getObject("change_author") == null ? null : new Booking.Change(rs.getObject("change_author",UUID.class),
                    new TimeRange(time(rs,"change_start"),time(rs,"change_end"))),
            rs.getBoolean("requester_done"), rs.getBoolean("recipient_done"), rs.getInt("version"),
            time(rs,"created_at"),time(rs,"updated_at"));

    @Override public void lockMembers(List<UUID> ids) {
        if (ids.isEmpty() || ids.size()>2) throw new IllegalArgumentException("Expected one or two members");
        jdbc.queryForList("select tb.scheduling_lock(?,?)",ids.getFirst(),ids.getLast());
    }
    @Override public List<Availability> availability(UUID member,TimeRange w) {
        return jdbc.query("select * from tb.availability where member_id=? and starts_at<? and ends_at>? order by starts_at,id",
                AVAILABILITY,member,db(w.end()),db(w.start()));
    }
    @Override public List<Work> work(UUID member) {
        return jdbc.query("select * from tb.work_calendar(?)",(rs,n)->new Work(rs.getString("title"),range(rs),rs.getBoolean("held")),member);
    }
    @Override public Availability add(Availability a) {
        try {
            jdbc.update("insert into tb.availability(id,member_id,starts_at,ends_at,busy) values (?,?,?,?,?)",
                    a.id(),a.member(),db(a.range().start()),db(a.range().end()),a.busy());
        } catch (DuplicateKeyException e) {
            throw DomainException.conflict("DUPLICATE_AVAILABILITY","Khung giờ này đã tồn tại.");
        }
        return a;
    }
    @Override public boolean remove(UUID member,UUID id) {
        return jdbc.update("delete from tb.availability where member_id=? and id=?",member,id)==1;
    }
    @Override public List<TimeRange> commonFree(UUID first,UUID second,TimeRange w,UUID exceptBooking) {
        return jdbc.query("select * from tb.scheduling_common_free(?,?,?,?,?)",(rs,n)->range(rs),
                first,second,db(w.start()),db(w.end()),exceptBooking);
    }
    @Override public boolean hasConfirmedOverlap(UUID member,TimeRange r) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
            select exists(select 1 from tb.booking where ? in (requester_id,recipient_id)
            and status in ('CONFIRMED','RESCHEDULE_PENDING') and starts_at<? and ends_at>?)
            or tb.contract_busy(?,?,?)
            """,Boolean.class,member,db(r.end()),db(r.start()),member,db(r.start()),db(r.end())));
    }
    @Override public boolean hasPendingDuplicate(Booking b) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
            select exists(select 1 from tb.booking where status='PENDING' and starts_at=? and ends_at=?
            and ((requester_id=? and recipient_id=?) or (requester_id=? and recipient_id=?)))
            """,Boolean.class,db(b.range().start()),db(b.range().end()),b.requester(),b.recipient(),b.recipient(),b.requester()));
    }
    @Override public int recentInvitations(UUID actor, Instant since) {
        return jdbc.queryForObject("select count(*) from tb.booking where requester_id=? and created_at>=?",
                Integer.class, actor, db(since));
    }

    @Override public void insert(Booking b) {
        try {
            jdbc.update("""
                insert into tb.booking(id,requester_id,recipient_id,title,skill_code,work_mode,note,
                    starts_at,ends_at,status,created_at,updated_at)
                values (?,?,?,?,?,?,?,?,?,?,?,?)
                """,b.id(),b.requester(),b.recipient(),b.title(),b.skill().value(),b.mode().name(),b.note(),
                db(b.range().start()),db(b.range().end()),
                b.status().name(),db(b.createdAt()),db(b.updatedAt()));
        } catch (DuplicateKeyException e) {
            throw DomainException.conflict("DUPLICATE_BOOKING","Lời mời đã tồn tại.");
        }
        audit(b, b.requester(), "CREATE");
    }
    @Override public Optional<Booking> find(UUID actor,UUID id) {
        return jdbc.query("select * from tb.booking where id=? and ? in (requester_id,recipient_id)",BOOKING,id,actor)
                .stream().findFirst();
    }
    @Override public void update(Booking b, UUID actor, String action) {
        var change = b.change();
        int rows = jdbc.update("""
                update tb.booking set status=?, starts_at=?, ends_at=?, updated_at=?, version=?,
                    change_author=?, change_start=?, change_end=?, requester_done=?, recipient_done=?
                where id=? and version=?
                """, b.status().name(), db(b.range().start()), db(b.range().end()), db(b.updatedAt()), b.version(),
                change == null ? null : change.author(), change == null ? null : db(change.range().start()),
                change == null ? null : db(change.range().end()), b.requesterDone(), b.recipientDone(),
                b.id(), b.version() - 1);
        if (rows != 1) throw DomainException.conflict("STALE_BOOKING", "Lịch đã thay đổi. Hãy làm mới lịch.");
        audit(b, actor, action);
    }

    private void audit(Booking b, UUID actor, String action) {
        var slot = b.change() == null ? b.range() : b.change().range();
        jdbc.update("""
                insert into tb.booking_event(booking_id,version,actor_id,action,status,starts_at,ends_at,created_at)
                values (?,?,?,?,?,?,?,?)
                """, b.id(), b.version(), actor, action, b.status().name(), db(slot.start()), db(slot.end()), db(b.updatedAt()));
    }

    @Override public List<Booking> bookings(UUID actor,TimeRange w) {
        return jdbc.query("""
            select * from tb.booking where ? in (requester_id,recipient_id) and starts_at<? and ends_at>?
            order by starts_at,id
            """,BOOKING,actor,db(w.end()),db(w.start()));
    }
}
