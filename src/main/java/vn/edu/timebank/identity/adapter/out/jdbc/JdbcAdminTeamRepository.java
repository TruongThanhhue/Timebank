package vn.edu.timebank.identity.adapter.out.jdbc;

import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.identity.application.port.out.AdminTeamRepository;

@Repository
public class JdbcAdminTeamRepository implements AdminTeamRepository {
    private final JdbcTemplate jdbc;

    public JdbcAdminTeamRepository(@Qualifier("businessJdbc") JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override public List<Entry> admins(UUID filterId) {
        return jdbc.query("""
                select a.id, p.display_name, a.email, p.bio, s.seen_at, a.created_at,
                       s.online and s.seen_at > now() - interval '2 minutes' as online,
                       a.email_verified_at is not null as verified
                from tb.account a join tb.member_profile p on p.member_id=a.id
                left join tb.presence s on s.member_id=a.id
                where a.role='ADMIN' and a.active and (cast(? as uuid) is null or a.id=?)
                order by a.created_at desc, a.id
                """, (r,n) -> new Entry(r.getObject("id",UUID.class), r.getString("display_name"),
                r.getString("email"), r.getString("bio"), r.getBoolean("online"), JdbcTime.fromDb(r,"seen_at"),
                JdbcTime.fromDb(r,"created_at"), r.getBoolean("verified")), filterId, filterId);
    }

    @Override public boolean remove(UUID actor, UUID id) {
        return Boolean.TRUE.equals(jdbc.queryForObject("select tb.remove_admin(?,?)", Boolean.class, actor, id));
    }

    @Override public List<Line> history(UUID actor, UUID peer, long before, int limit) {
        return jdbc.query("""
                select * from (
                    select id, sender_id, body, sent_at from tb.admin_message
                    where least(sender_id,recipient_id)=least(?,?)
                      and greatest(sender_id,recipient_id)=greatest(?,?)
                      and id < ? order by id desc limit ?
                ) recent order by id
                """, (r,n) -> new Line(r.getLong("id"), r.getObject("sender_id",UUID.class),
                    r.getString("body"), JdbcTime.fromDb(r,"sent_at")), actor, peer, actor, peer, before, limit);
    }

    @Override public void send(UUID actor, UUID peer, String text) {
        jdbc.update("insert into tb.admin_message(sender_id,recipient_id,body) values(?,?,?)",actor,peer,text);
    }
}
