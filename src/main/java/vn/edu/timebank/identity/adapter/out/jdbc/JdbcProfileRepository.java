package vn.edu.timebank.identity.adapter.out.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.identity.application.port.out.ProfileRepository;
import vn.edu.timebank.identity.domain.MemberSkill;
import vn.edu.timebank.identity.domain.Profile;
import vn.edu.timebank.shared.domain.SkillCode;
import vn.edu.timebank.shared.domain.WorkMode;

@Repository
public class JdbcProfileRepository implements ProfileRepository {
    private final JdbcTemplate jdbc;

    public JdbcProfileRepository(@Qualifier("businessJdbc") JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override public Optional<Profile> find(UUID id) { return read(id, false); }
    @Override public Optional<Profile> lock(UUID id) { return read(id, true); }

    private Optional<Profile> read(UUID id, boolean lock) {
        String sql = """
                select p.member_id, p.display_name, p.bio, p.preferred_mode, p.preferred_skill,
                       p.show_employer, p.updated_at
                from tb.member_profile p join tb.account a on a.id=p.member_id
                where p.member_id=? and a.active
                """ + (lock ? " for update of p" : "");
        return jdbc.query(sql, (rs, n) -> {
            String mode = rs.getString("preferred_mode");
            String skill = rs.getString("preferred_skill");
            return new Profile(id, rs.getString("display_name"), rs.getString("bio"),
                    mode == null ? WorkMode.EITHER : WorkMode.valueOf(mode),
                    skill == null ? null : new SkillCode(skill), rs.getBoolean("show_employer"),
                    JdbcTime.fromDb(rs, "updated_at"));
        }, id).stream().findFirst();
    }

    @Override
    public void update(Profile p) {
        jdbc.update("""
                update tb.member_profile
                set display_name=?, bio=?, preferred_mode=?, preferred_skill=?, show_employer=?, updated_at=?
                where member_id=?
                """, p.displayName(), p.bio(), p.preferredMode() == WorkMode.EITHER ? null : p.preferredMode().name(),
                p.preferredSkill() == null ? null : p.preferredSkill().value(), p.showEmployer(),
                JdbcTime.toDb(p.updatedAt()), p.memberId());
    }

    @Override public void touch(UUID memberId, Instant now) {
        jdbc.update("update tb.member_profile set updated_at=? where member_id=?", JdbcTime.toDb(now), memberId);
    }

    @Override public boolean exists(SkillCode code) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "select exists(select from tb.skill where code=?)", Boolean.class, code.value()));
    }

    private static Skill skill(ResultSet rs) throws SQLException {
        return new Skill(new SkillCode(rs.getString("code")), rs.getString("label"), rs.getString("category"));
    }

    @Override public List<Skill> catalog() {
        return jdbc.query("select code, label, category from tb.skill order by category, label, code",
                (rs, n) -> skill(rs));
    }

    @Override public List<SkillLevel> skills(UUID id) {
        // Chứng thực vẫn hiển thị sau khi chủ hồ sơ gỡ mức tự khai.
        return jdbc.query("""
                with verified as (
                    select skill_code, max(level) as verified_level
                    from tb.verified_skill where member_id=? group by skill_code
                ), declared as (
                    select skill_code, self_declared_level from tb.member_skill where member_id=?
                )
                select s.code, s.label, s.category, d.self_declared_level, v.verified_level
                from declared d full join verified v using (skill_code)
                join tb.skill s on s.code=coalesce(d.skill_code, v.skill_code)
                order by s.label, s.code
                """, (rs, n) -> new SkillLevel(skill(rs),
                rs.getObject("self_declared_level", Integer.class),
                rs.getObject("verified_level", Integer.class)), id, id);
    }

    @Override public void upsert(MemberSkill s) {
        jdbc.update("""
                insert into tb.member_skill(member_id, skill_code, self_declared_level) values (?,?,?)
                on conflict (member_id, skill_code)
                do update set self_declared_level=excluded.self_declared_level
                """, s.memberId(), s.code().value(), s.level());
    }

    @Override public boolean remove(UUID id, SkillCode code) {
        return jdbc.update("delete from tb.member_skill where member_id=? and skill_code=?", id, code.value()) == 1;
    }
}
