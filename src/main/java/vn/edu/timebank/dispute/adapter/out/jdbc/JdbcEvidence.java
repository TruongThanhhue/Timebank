package vn.edu.timebank.dispute.adapter.out.jdbc;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.dispute.application.port.out.EvidencePort;

/** Đọc thẳng chat (F03) và tệp kết quả (F14). ops/grants.sql không cho ứng dụng sửa nội dung hay xóa, nên không cần chép bản sao. */
@Repository
@Transactional(transactionManager="businessTx",readOnly=true)
public class JdbcEvidence implements EvidencePort {
    // Chỉ DISPUTE. Tố cáo thường không phải là lý do để mở chat riêng của hai người.
    private static final String CASE=" WHERE r.id=? AND r.kind='DISPUTE' AND "+JdbcDisputes.ADMIN;
    private final JdbcTemplate db;
    public JdbcEvidence(@Qualifier("businessJdbc") JdbcTemplate db) { this.db=db; }

    @Override public Map<String,Object> contract(UUID admin,UUID report) {
        var rows=db.queryForList("""
            SELECT a.terms::text AS terms,c.signed_at,s.submitted_at,
              octet_length(f.data) AS file_size,encode(f.sha256,'hex') AS file_sha256
            FROM tb.report r JOIN tb.contract c ON c.id=r.contract_id
              LEFT JOIN tb.agreement a ON a.hash=c.terms_hash
              LEFT JOIN tb.contract_submission_time s ON s.contract_id=c.id
              LEFT JOIN tb.evidence_file f ON f.contract_id=c.id
            """+CASE,report,admin,admin);
        if(rows.isEmpty()) throw JdbcDisputes.missing();
        return rows.getFirst();
    }
    @Override public List<Map<String,Object>> messages(UUID admin,UUID report,int offset) {
        return db.queryForList("""
            SELECT m.sender_id=c.employer_id AS by_employer,m.body,m.status,m.sent_at
            FROM tb.report r JOIN tb.contract c ON c.id=r.contract_id
              JOIN tb.job_submission s ON s.job_id=c.job_id AND s.worker_id=c.worker_id
              JOIN tb.negotiation_message m ON m.room_id=s.id
            """+CASE+" ORDER BY m.id LIMIT 101 OFFSET ?",report,admin,admin,offset);
    }
    @Override public byte[] file(UUID admin,UUID report) {
        var rows=db.query("SELECT f.data FROM tb.report r JOIN tb.evidence_file f USING(contract_id)"+CASE,
                (rs,n)->rs.getBytes(1),report,admin,admin);
        if(rows.isEmpty()) throw JdbcDisputes.missing();
        return rows.getFirst();
    }
}
