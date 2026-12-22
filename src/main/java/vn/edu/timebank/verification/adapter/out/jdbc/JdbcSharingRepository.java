package vn.edu.timebank.verification.adapter.out.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.verification.application.port.out.SharingRepository;
import vn.edu.timebank.verification.domain.ProfileConsent;

@Repository
public class JdbcSharingRepository implements SharingRepository {
    private final JdbcTemplate jdbc;

    public JdbcSharingRepository(@Qualifier("businessJdbc") JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override public void lockOwner(UUID owner, boolean writing) {
        jdbc.query(writing ? "SELECT pg_advisory_xact_lock(hashtextextended(?::text,1411))" :
                "SELECT pg_advisory_xact_lock_shared(hashtextextended(?::text,1411))",
                (r,n) -> true,owner.toString());
    }

    @Override public void lockProofs() {
        // Same database as proofJdbc. Keep V13's lock on the business transaction until commit.
        jdbc.query("SELECT pg_advisory_xact_lock_shared(131013)",(r,n) -> true);
    }

    private static ProfileConsent consent(ResultSet r) throws SQLException {
        return new ProfileConsent(r.getObject("document_id",UUID.class),r.getObject("owner_id",UUID.class),
                r.getObject("version_id",UUID.class),r.getObject("proof_id",UUID.class),
                r.getLong("proof_seq"),r.getLong("change_no"),r.getBoolean("enabled"));
    }

    @Override public ProfileConsent latest(UUID document) {
        return jdbc.query("SELECT * FROM tb.profile_consent WHERE document_id=? ORDER BY change_no DESC LIMIT 1",
                (r,n) -> consent(r),document).stream().findFirst().orElse(null);
    }

    @Override public void append(ProfileConsent c) {
        jdbc.update("""
                INSERT INTO tb.profile_consent(document_id,owner_id,version_id,proof_id,proof_seq,change_no,enabled)
                VALUES (?,?,?,?,?,?,?)
                """,c.document(),c.owner(),c.version(),c.proof(),c.sequence(),c.change(),c.enabled());
    }

    @Override public List<Candidate> find(UUID owner, UUID share, int offset, int limit) {
        return jdbc.query("""
                SELECT * FROM tb.shared_credential WHERE owner_id=? AND (?::uuid IS NULL OR share_id=?)
                ORDER BY changed_at DESC,share_id LIMIT ? OFFSET ?
                """,(r,n) -> new Candidate(r.getObject("share_id",UUID.class),consent(r),
                r.getString("label"),r.getInt("page_count")),owner,share,share,limit,offset);
    }
}
