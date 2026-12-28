package vn.edu.timebank.verification.adapter.out.jdbc;

import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.verification.application.port.out.DocumentRepository;
import vn.edu.timebank.verification.domain.Document;
import vn.edu.timebank.verification.domain.Document.Action;
import vn.edu.timebank.verification.domain.Document.SealedFile;

@Repository
public class JdbcDocumentRepository implements DocumentRepository {
    private final JdbcTemplate jdbc;

    public JdbcDocumentRepository(@Qualifier("businessJdbc") JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final String SELECT = """
            SELECT d.id, d.owner_id, p.display_name, d.title, d.skill_code, s.label,
                   CASE WHEN rv.review_state='APPROVED' THEN coalesce(rv.level,d.requested_level) END AS level, d.is_public, f.media_type, f.byte_count, f.page_count, d.created_at,
                   COALESCE(rv.review_state,'NEW') AS review_state
            FROM tb.credential_document d
            JOIN tb.credential_file f ON f.document_id=d.id AND f.version=1
            JOIN tb.member_profile p ON p.member_id=d.owner_id
            JOIN tb.skill s ON s.code=d.skill_code
            LEFT JOIN tb.latest_redaction rv ON rv.document_id=d.id
            """;
    private static final RowMapper<Document> ROW = (r, n) -> new Document(
            r.getObject("id", UUID.class), r.getObject("owner_id", UUID.class), r.getString("display_name"),
            r.getString("title"), r.getString("skill_code"), r.getString("label"), r.getObject("level", Integer.class),
            r.getBoolean("is_public"), r.getString("media_type"), r.getInt("byte_count"), r.getInt("page_count"),
            r.getTimestamp("created_at").toInstant(), r.getString("review_state"));

    @Override public boolean hasSkill(String skill) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT FROM tb.skill WHERE code=?)",
                Boolean.class, skill));
    }

    @Override public int lockAndCountRecentUploads(UUID owner) {
        jdbc.query("SELECT pg_advisory_xact_lock(1111,hashtext(?))", (r, n) -> true, owner.toString());
        return jdbc.queryForObject("""
                SELECT count(*) FROM tb.credential_document
                WHERE owner_id=? AND created_at>statement_timestamp()-interval '24 hours'
                """, Integer.class, owner);
    }

    @Override public void insert(UUID id, UUID owner, String title, String skill, boolean visible, String mediaType,
                                 int bytes, int pages, SealedFile file) {
        jdbc.update("""
                INSERT INTO tb.credential_document(id,owner_id,title,skill_code,is_public)
                VALUES (?,?,?,?,?)
                """, id, owner, title, skill, visible);
        jdbc.update("""
                INSERT INTO tb.credential_file(document_id,version,media_type,byte_count,page_count,sha256,nonce,ciphertext)
                VALUES (?,1,?,?,?,?,?,?)
                """, id, mediaType, bytes, pages, file.digest(), file.nonce(), file.ciphertext());
    }

    @Override public Document find(UUID id) {
        return jdbc.query(SELECT + "WHERE d.id=?", ROW, id).stream().findFirst().orElse(null);
    }

    @Override public List<Document> list(UUID ownerFilter, int offset, int limit) {
        String order = " ORDER BY d.created_at DESC, d.id DESC LIMIT ? OFFSET ?";
        return ownerFilter == null ? jdbc.query(SELECT + order, ROW, limit, offset)
                : jdbc.query(SELECT + "WHERE d.owner_id=?" + order, ROW, ownerFilter, limit, offset);
    }

    @Override public SealedFile file(UUID id) {
        return jdbc.queryForObject("""
                SELECT nonce,ciphertext,sha256 FROM tb.credential_file WHERE document_id=? AND version=1
                """, (r, n) -> new SealedFile(r.getBytes(1), r.getBytes(2), r.getBytes(3)), id);
    }

    @Override public void audit(UUID actor, UUID document, Action action, boolean allowed) {
        jdbc.update("INSERT INTO tb.credential_access_log(actor_id,document_id,action,allowed) VALUES (?,?,?,?)",
                actor, document, action.name(), allowed);
    }
}
