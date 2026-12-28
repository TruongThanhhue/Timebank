package vn.edu.timebank.verification.adapter.out.jdbc;

import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.verification.application.port.out.SharingRepository;

@Repository
public class JdbcSharingRepository implements SharingRepository {
    private final JdbcTemplate jdbc;

    public JdbcSharingRepository(@Qualifier("businessJdbc") JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override public void setPublic(UUID document, boolean visible) {
        jdbc.update("UPDATE tb.credential_document SET is_public=? WHERE id=?",visible,document);
    }

    @Override public List<Shared> find(UUID owner, UUID document, int offset, int limit) {
        return jdbc.query("""
                SELECT d.id,d.title,d.skill_code,s.label,f.page_count,
                       CASE WHEN rv.review_state='APPROVED' THEN rv.id END AS version
                FROM tb.credential_document d
                JOIN tb.account a ON a.id=d.owner_id AND a.active
                JOIN tb.credential_file f ON f.document_id=d.id AND f.version=1
                JOIN tb.skill s ON s.code=d.skill_code
                LEFT JOIN tb.latest_redaction rv ON rv.document_id=d.id
                WHERE d.is_public AND d.owner_id=? AND (?::uuid IS NULL OR d.id=?)
                ORDER BY d.created_at DESC,d.id DESC LIMIT ? OFFSET ?
                """,(r,n) -> new Shared(r.getObject("id",UUID.class),r.getString("title"),r.getString("skill_code"),
                r.getString("label"),r.getObject("version",UUID.class),r.getInt("page_count")),
                owner,document,document,limit,offset);
    }
}
