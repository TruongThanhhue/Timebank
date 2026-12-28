package vn.edu.timebank.verification.adapter.out.jdbc;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.verification.application.port.out.ReviewRepository;
import vn.edu.timebank.verification.domain.Document.SealedFile;
import vn.edu.timebank.verification.domain.Review;
import vn.edu.timebank.verification.domain.Review.State;

@Repository
public class JdbcReviewRepository implements ReviewRepository {
    private final JdbcTemplate jdbc;

    public JdbcReviewRepository(@Qualifier("businessJdbc") JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override public void lock(UUID document) {
        // Serialize even the first draft, when there is no row to lock yet.
        jdbc.query("SELECT pg_advisory_xact_lock(hashtextextended(?::text, 912))",
                (rs, i) -> true, document.toString());
    }

    @Override public Review latest(UUID document) {
        return jdbc.query("""
                SELECT id,revision,review_state,decided_at,evidence_ok,image_ok,level,issuer,valid_until,feedback
                FROM tb.latest_redaction WHERE document_id=?
                """, (r, n) -> {
            var decision = r.getTimestamp("decided_at") == null ? null : new Review.Decision(
                    r.getBoolean("evidence_ok"), r.getBoolean("image_ok"),
                    r.getObject("level", Integer.class), r.getString("issuer"),
                    r.getObject("valid_until", LocalDate.class), r.getString("feedback"));
            State state = State.valueOf(r.getString("review_state"));
            return new Review(r.getObject("id", UUID.class), r.getInt("revision"), state, decision);
        }, document).stream().findFirst().orElseGet(Review::empty);
    }

    @Override public void create(UUID document, UUID version, int revision) {
        jdbc.update("INSERT INTO tb.redaction_version(id,document_id,revision) VALUES (?,?,?)", version, document, revision);
    }
    @Override public void storePage(UUID version, int number, SealedFile file) {
        jdbc.update("INSERT INTO tb.redaction_page(version_id,page_no,digest,nonce,ciphertext) VALUES (?,?,?,?,?)",
                version, number, file.digest(), file.nonce(), file.ciphertext());
    }
    @Override public SealedFile readPage(UUID version, int number) {
        return jdbc.queryForObject("SELECT nonce,ciphertext,digest FROM tb.redaction_page WHERE version_id=? AND page_no=?",
                (r, n) -> new SealedFile(r.getBytes(1), r.getBytes(2), r.getBytes(3)), version, number);
    }
    @Override public void seen(UUID version, int page, UUID actor, boolean original) {
        jdbc.update("""
                INSERT INTO tb.redaction_seen(version_id,page_no,viewer_id,original)
                VALUES (?,?,?,?) ON CONFLICT DO NOTHING
                """, version, page, actor, original);
    }
    @Override public int countSeen(UUID version, UUID actor, boolean original) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM tb.redaction_seen WHERE version_id=? AND viewer_id=? AND original=?
                """, Integer.class, version, actor, original);
    }
    @Override public void submit(UUID version) {
        jdbc.update("INSERT INTO tb.redaction_submission(version_id) VALUES (?)", version);
    }
    @Override public void decide(UUID version, UUID reviewer, Review.Decision decision) {
        jdbc.update("""
                INSERT INTO tb.redaction_decision(version_id, reviewer_id, evidence_ok, image_ok, level, issuer, valid_until, feedback)
                VALUES (?,?,?,?,?,?,?,?)
                """, version, reviewer, decision.evidenceOk(), decision.imageOk(), decision.level(), decision.issuer(),
                decision.validUntil(), decision.feedback());
    }
}
