package vn.edu.timebank.identity.adapter.out.jdbc;

import vn.edu.timebank.identity.application.port.out.MemberRepository;
import vn.edu.timebank.identity.application.port.out.SessionRegistry;
import vn.edu.timebank.identity.application.port.out.ResetTokenRepository;
import vn.edu.timebank.identity.domain.Member;
import vn.edu.timebank.identity.domain.PasswordResetToken;
import vn.edu.timebank.identity.domain.PasswordResetToken.Kind;
import vn.edu.timebank.identity.domain.Role;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.shared.domain.DomainException;

@Repository
public class JdbcMemberRepository implements MemberRepository, ResetTokenRepository, SessionRegistry {

    private static final String MEMBER_COLUMNS =
            "select id, email, password_hash, active, created_at, role from tb.account ";
    private static final String TOKEN_COLUMNS =
            "select kind, id, member_id, token_hash, expires_at, used_at, created_at from tb.password_reset_token ";

    private static final RowMapper<Member> MEMBER = (rs, n) -> Member.restore(
            rs.getObject("id", UUID.class),
            rs.getString("email"),
            rs.getString("password_hash"),
            rs.getBoolean("active"),
            JdbcTime.fromDb(rs, "created_at"),
            Role.valueOf(rs.getString("role")));

    private static final RowMapper<PasswordResetToken> TOKEN = (rs, n) -> PasswordResetToken.restore(
            Kind.valueOf(rs.getString("kind")),
            rs.getObject("id", UUID.class),
            rs.getObject("member_id", UUID.class),
            rs.getString("token_hash"),
            JdbcTime.fromDb(rs, "expires_at"),
            JdbcTime.fromDb(rs, "used_at"),
            JdbcTime.fromDb(rs, "created_at"));

    private final JdbcTemplate jdbc;

    public JdbcMemberRepository(@Qualifier("businessJdbc") JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<ActiveSession> activeSession(UUID memberId) {
        return jdbc.query("select session_stamp, role from tb.account where id = ? and active",
                (rs, n) -> new ActiveSession(rs.getObject("session_stamp", UUID.class),
                        Role.valueOf(rs.getString("role"))), memberId).stream().findFirst();
    }

    // ---- MemberRepository ----

    @Override
    public Optional<Member> findById(UUID id) {
        return jdbc.query(MEMBER_COLUMNS + "where id = ?", MEMBER, id).stream().findFirst();
    }

    @Override
    public Optional<Member> findByEmail(String normalizedEmail) {
        return jdbc.query(MEMBER_COLUMNS + "where email = ?", MEMBER, normalizedEmail).stream().findFirst();
    }

    @Override
    public Optional<Member> lockByEmail(String normalizedEmail) {
        return jdbc.query(MEMBER_COLUMNS + "where email = ? for update", MEMBER, normalizedEmail)
                .stream().findFirst();
    }

    @Override
    public Optional<Member> lockById(UUID id) {
        return jdbc.query(MEMBER_COLUMNS + "where id = ? for update", MEMBER, id).stream().findFirst();
    }

    @Override
    public void insert(Member m) {
        // tb.member là bảng chung (F13 gắn trigger mở ví): chỉ chèn id, không đụng cột khác.
        jdbc.update("insert into tb.member(id) values (?)", m.id());
        try {
            jdbc.update("insert into tb.account(id, email, password_hash, created_at) values (?,?,?,?)",
                    m.id(), m.email(), m.passwordHash(), JdbcTime.toDb(m.createdAt()));
        } catch (DuplicateKeyException e) {
            if (isEmailViolation(e)) {
                throw DomainException.conflict("EMAIL_TAKEN", "Email đã được đăng ký. Nếu bạn từng hủy tài khoản, hãy dùng Quên mật khẩu để mở lại");
            }
            throw e; // vi phạm khác (ví dụ trùng id) không phải lỗi email
        }
    }

    @Override
    public boolean insertAdmin(UUID actorId, UUID id, String email, String passwordHash) {
        try {
            return Boolean.TRUE.equals(jdbc.queryForObject("select tb.create_admin_account(?,?,?,?)",
                    Boolean.class, actorId, id, email, passwordHash));
        } catch (DuplicateKeyException e) {
            if (isEmailViolation(e)) {
                throw DomainException.conflict("EMAIL_TAKEN", "Email đã có tài khoản. Hãy dùng một email khác.");
            }
            throw e;
        }
    }

    /** Chỉ coi là trùng email khi đúng ràng buộc duy nhất của cột email. */
    static boolean isEmailViolation(DuplicateKeyException e) {
        return String.valueOf(e.getMostSpecificCause().getMessage()).contains("account_email_key");
    }

    @Override
    public void update(Member m) {
        jdbc.update("update tb.account set password_hash = ? where id = ?", m.passwordHash(), m.id());
    }

    @Override
    public boolean emailVerified(UUID id) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "select email_verified_at is not null from tb.account where id = ?", Boolean.class, id));
    }

    @Override
    public boolean isClosed(UUID id) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "select closed_at is not null from tb.account where id = ?", Boolean.class, id));
    }

    @Override
    public void confirmEmail(UUID id) {
        jdbc.queryForList("select tb.confirm_email(?)", id);
    }

    @Override
    public void close(UUID id) {
        try {
            jdbc.queryForList("select tb.close_account(?)", id);
        } catch (DataAccessException e) {
            String cause = String.valueOf(e.getMostSpecificCause().getMessage());
            if (cause.contains("DEBT_OPEN")) {
                throw DomainException.conflict("DEBT_OPEN", "Ví đang âm. Hãy trả hết nợ trước khi hủy tài khoản.");
            }
            if (cause.contains("ESCROW_OPEN")) {
                throw DomainException.conflict("ESCROW_OPEN", "Còn hợp đồng đang ký quỹ. Hãy hoàn tất trước khi hủy tài khoản.");
            }
            throw e;
        }
    }

    @Override
    public String newEmail(UUID id) {
        return jdbc.queryForObject("select new_email from tb.account where id = ?", String.class, id);
    }

    @Override
    public void saveNewEmail(UUID id, String email) {
        jdbc.update("update tb.account set new_email = ? where id = ?", email, id);
    }

    @Override
    public void changeEmail(UUID id) {
        try {
            jdbc.queryForList("select tb.change_email(?)", id);
        } catch (DuplicateKeyException e) {
            throw DomainException.conflict("EMAIL_TAKEN", "Email này vừa có tài khoản khác dùng. Hãy chọn email khác.");
        }
    }

    @Override
    public void presence(UUID id, boolean online) {
        jdbc.update("insert into tb.presence values (?, ?, now()) on conflict (member_id) "
                + "do update set online = excluded.online, seen_at = excluded.seen_at", id, online);
    }

    @Override
    public List<Account> findPage(int limit, int offset) {
        return jdbc.query("select a.*, a.closed_at is not null as closed, p.seen_at, "
                        + "a.active and p.online and p.seen_at > now() - interval '2 minutes' as online "
                        + "from tb.account a left join tb.presence p on p.member_id = a.id "
                        + "where a.admin_removed_at is null order by a.created_at desc, a.id desc limit ? offset ?",
                (rs, n) -> new Account(MEMBER.mapRow(rs, n), rs.getBoolean("closed"), rs.getBoolean("online"),
                        JdbcTime.fromDb(rs, "seen_at")), limit, offset);
    }

    @Override
    public boolean unlock(UUID admin, UUID id) {
        return Boolean.TRUE.equals(jdbc.queryForObject("select tb.unlock_account(?, ?)", Boolean.class, admin, id));
    }

    // ---- ResetTokenRepository ----
    @Override
    public Optional<UUID> findOwner(String tokenHash) {
        return jdbc.query("select member_id from tb.password_reset_token where token_hash = ?",
                (rs, n) -> rs.getObject(1, UUID.class), tokenHash).stream().findFirst();
    }


    @Override
    public void insert(PasswordResetToken t) {
        jdbc.update("insert into tb.password_reset_token(kind, id, member_id, token_hash, expires_at, used_at, "
                        + "created_at) values (?,?,?,?,?,?,?)",
                t.kind().name(), t.id(), t.memberId(), t.tokenHash(), JdbcTime.toDb(t.expiresAt()),
                JdbcTime.toDb(t.usedAt()), JdbcTime.toDb(t.createdAt()));
    }

    @Override
    public Optional<PasswordResetToken> lockByHash(String tokenHash) {
        return jdbc.query(TOKEN_COLUMNS + "where token_hash = ? for update", TOKEN, tokenHash)
                .stream().findFirst();
    }

    @Override
    public Optional<PasswordResetToken> lockActive(UUID memberId, Kind kind) {
        return jdbc.query(TOKEN_COLUMNS + "where member_id = ? and kind = ? and used_at is null "
                + "order by created_at desc limit 1 for update", TOKEN, memberId, kind.name()).stream().findFirst();
    }

    @Override
    public void update(PasswordResetToken t) {
        jdbc.update("update tb.password_reset_token set used_at = ? where id = ?",
                JdbcTime.toDb(t.usedAt()), t.id());
    }

    @Override
    public void invalidateAllFor(UUID memberId, Instant now) {
        jdbc.update("update tb.password_reset_token set used_at = ? where member_id = ? and used_at is null",
                JdbcTime.toDb(now), memberId);
    }

    @Override
    public void invalidate(UUID memberId, Kind kind, Instant now) {
        jdbc.update("update tb.password_reset_token set used_at = ? where member_id = ? and kind = ? and used_at is null",
                JdbcTime.toDb(now), memberId, kind.name());
    }

    @Override
    public Optional<Instant> lastIssuedAt(UUID memberId, Kind kind) {
        OffsetDateTime last = jdbc.queryForObject(
                "select max(created_at) from tb.password_reset_token where member_id = ? and kind = ?",
                OffsetDateTime.class, memberId, kind.name());
        return Optional.ofNullable(JdbcTime.fromDb(last));
    }
}
