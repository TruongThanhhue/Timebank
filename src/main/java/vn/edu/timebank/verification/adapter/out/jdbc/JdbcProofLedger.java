package vn.edu.timebank.verification.adapter.out.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.verification.application.port.out.ProofLedger;
import vn.edu.timebank.verification.domain.Proof;
import vn.edu.timebank.verification.domain.Proof.*;

@Repository
public class JdbcProofLedger implements ProofLedger {
    private static final HexFormat HEX = HexFormat.of();
    private final JdbcTemplate jdbc;

    public JdbcProofLedger(@Qualifier("proofJdbc") JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override public void lock(boolean writing) {
        jdbc.query(writing ? "SELECT pg_advisory_xact_lock(131013)" :
                "SELECT pg_advisory_xact_lock_shared(131013)",(r,n) -> true);
    }

    private static Source source(ResultSet r) throws SQLException {
        var version = r.getObject("version_id",UUID.class);
        if (version==null) throw Proof.invalidLedger();
        return new Source(version,r.getObject("document_id",UUID.class),r.getInt("revision"),
                r.getObject("owner_id",UUID.class),r.getString("skill_code"),r.getInt("requested_level"),
                HEX.formatHex(r.getBytes("evidence")),HEX.formatHex(r.getBytes("redacted")),
                r.getObject("reviewer_id",UUID.class),r.getString("issuer"),r.getTimestamp("expires_at").toInstant());
    }

    @Override public Source approved(UUID document) {
        return jdbc.query("SELECT * FROM tb.proof_source WHERE document_id=?",(r,n) -> source(r),document)
                .stream().findFirst().orElse(null);
    }

    @Override public List<Signed> history() {
        return jdbc.query("SELECT * FROM tb.proof_history ORDER BY seq",(r,n) -> {
            var entry = new Entry(r.getLong("seq"),HEX.formatHex(r.getBytes("previous_hash")),
                    r.getObject("proof_id",UUID.class),source(r),Action.valueOf(r.getString("kind")),
                    r.getObject("actor",UUID.class),r.getString("reason"),r.getLong("at_ms"),r.getString("key_id"));
            String hash = HEX.formatHex(r.getBytes("event_hash"));
            if (entry.action()==Action.ISSUE && !hash.equals(HEX.formatHex(r.getBytes("commitment"))))
                throw Proof.invalidLedger();
            return new Signed(entry,HEX.formatHex(r.getBytes("signature")),hash);
        });
    }

    @Override public void append(Signed event) {
        var e = event.entry();
        jdbc.query("SELECT tb.append_proof(?,?,?,?,?,?,?,?,?,?,?)",(r,n) -> true,
                e.source().version(),e.id(),e.seq(),e.action().name(),e.actor(),e.reason(),e.millis(),e.keyId(),
                HEX.parseHex(e.previous()),HEX.parseHex(event.signature()),HEX.parseHex(event.hash()));
    }

    @Override public UUID verifiedJob(String head, UUID job, UUID worker, UUID request, UUID employer, String seenTerms) {
        return jdbc.queryForObject("SELECT tb.verified_job(?,?,?,?,?,?)",UUID.class,
                HEX.parseHex(head),job,worker,request,employer,seenTerms);
    }
}
