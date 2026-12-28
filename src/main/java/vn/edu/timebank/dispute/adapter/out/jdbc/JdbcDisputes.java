package vn.edu.timebank.dispute.adapter.out.jdbc;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Cipher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.dispute.application.port.out.ReportStore;
import vn.edu.timebank.shared.domain.DomainException;
import static vn.edu.timebank.shared.domain.DomainException.*;

@Repository
@Transactional("businessTx")
public class JdbcDisputes implements ReportStore {
    private final JdbcTemplate db;
    private final ReportFiles files;
    public JdbcDisputes(@Qualifier("businessJdbc") JdbcTemplate db,ReportFiles files) {
        this.db=db;
        this.files=files;
    }
    @Override public List<Map<String,Object>> subjects(UUID actor,String type,String query,int offset) {
        String sql=switch(type) {
            case "jobId" -> """
                SELECT id,title,owner_name AS name,posted_at AS stamp FROM tb.job_board WHERE employer_id<>?
                """;
            case "bookingId" -> """
                SELECT b.id,b.title,p.display_name AS name,b.starts_at AS stamp
                FROM tb.booking b JOIN tb.member_profile p
                  ON p.member_id=CASE WHEN b.requester_id=? THEN b.recipient_id ELSE b.requester_id END
                WHERE ? IN (b.requester_id,b.recipient_id)
                """;
            case "contractId" -> """
                SELECT c.id,j.title,p.display_name AS name,c.signed_at AS stamp
                FROM tb.contract c JOIN tb.job j ON c.job_id=j.id JOIN tb.member_profile p
                  ON p.member_id=CASE WHEN c.employer_id=? THEN c.worker_id ELSE c.employer_id END
                WHERE ? IN (c.employer_id,c.worker_id)
                """;
            default -> throw invalid("SUBJECT_TYPE","Đối tượng không hợp lệ.");
        };
        // Cùng cách tìm với trang Việc làm: không phân biệt hoa thường và dấu tiếng Việt.
        String search="SELECT * FROM ("+sql+") t WHERE strpos(tb.job_search_key(title||' '||name||' '||id),"
                +"tb.job_search_key(?))>0 ORDER BY stamp DESC,id LIMIT 21 OFFSET ?";
        return type.equals("jobId") ? db.queryForList(search,actor,query,offset)
                : db.queryForList(search,actor,actor,query,offset);
    }
    @Override public UUID insert(UUID actor,Entry entry,byte[] image) {
        try {
            UUID id=db.queryForObject("""
                INSERT INTO tb.report(reporter_id,target_id,booking_id,contract_id,job_id,category,reason)
                VALUES(?,?,?,?,?,?,?) RETURNING id
                """,UUID.class,actor,entry.targetId(),entry.bookingId(),entry.contractId(),entry.jobId(),
                    entry.category(),entry.reason());
            store(id,0,image);
            return id;
        } catch(DataAccessException ex) { throw translate(ex); }
    }
    static final String ADMIN="""
        ? NOT IN (r.reporter_id,r.target_id) AND EXISTS
          (SELECT FROM tb.account WHERE id=? AND active AND role='ADMIN')
        """;
    // Bên bị tranh chấp đọc được lý do. Người bị tố cáo (REPORT) thì không, để người gửi khỏi bị trả đũa.
    private static final String PARTY="(r.reporter_id=? OR r.kind='DISPUTE' AND r.target_id=?)";
    /** Tham số đầu là người đang xem. mine và claimable cho giao diện biết hiện nút nào mà không lộ mã người xử lý. */
    private static final String VIEW="""
        SELECT r.id,r.kind,r.status,r.category,r.revision,r.created_at,r.updated_at,
          r.target_id,r.job_id,r.booking_id,r.contract_id,c.employer_id=r.reporter_id AS by_employer,
          r.reviewer_id=? AS mine,tb.can_claim(r) AS claimable,
          coalesce(b.title,j.title,t.display_name,'Thành viên') AS title,t.display_name AS target_name,
          c.amount,x.award
        FROM tb.report r LEFT JOIN tb.member_profile t ON t.member_id=r.target_id
          LEFT JOIN tb.booking b ON b.id=r.booking_id LEFT JOIN tb.contract c ON c.id=r.contract_id
          LEFT JOIN tb.job j ON j.id=coalesce(r.job_id,c.job_id)
          LEFT JOIN tb.ruling x ON x.contract_id=c.id AND r.kind='DISPUTE'
        """;
    @Override public List<Map<String,Object>> list(UUID actor,boolean admin,String status,String kind,int offset) {
        String sql=VIEW+" WHERE "+(admin?ADMIN:PARTY)+"""
                 AND (?='' OR r.status=?) AND (?='' OR r.kind=?)
                 ORDER BY r.updated_at DESC,r.id LIMIT 21 OFFSET ?
                """;
        return db.queryForList(sql,actor,actor,actor,status,status,kind,kind,offset);
    }
    static DomainException missing() { return notFound("REPORT_NOT_FOUND","Không tìm thấy hồ sơ này."); }

    @Transactional(transactionManager="businessTx",isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    @Override public History detail(UUID actor,UUID id) {
        var rows=db.queryForList(VIEW+" WHERE r.id=? AND ("+PARTY+" OR "+ADMIN+")",actor,id,actor,actor,actor,actor);
        if(rows.isEmpty()) throw missing();
        var events=db.queryForList("""
            SELECT e.revision,e.previous,e.status,e.note,e.created_at,p.member_id AS actor_id,
                e.actor_id=r.reporter_id AS by_owner,i.report_id IS NOT NULL AS image,
                p.display_name AS actor_name
            FROM tb.report_event e JOIN tb.report r ON r.id=e.report_id
            LEFT JOIN tb.report_image i ON i.report_id=e.report_id AND i.revision=e.revision
            LEFT JOIN tb.member_profile p ON p.member_id=e.actor_id
                AND (e.actor_id=r.reporter_id OR ? NOT IN (r.reporter_id,r.target_id)) -- hai bên không thấy ai xử lý đơn
            WHERE e.report_id=? ORDER BY e.revision
            """,actor,id);
        return new History(rows.getFirst(),events);
    }
    @Override public void change(UUID actor,UUID id,String action,int revision,String text,Long award,Fine fine,byte[] image) {
        try {
            db.queryForList("SELECT tb.change_report(?,?,?,?,?,?,?,?,?)",id,actor,revision,action,text,award,
                    fine.coins(),fine.stars(),fine.lock());
            store(id,revision+1,image);
        } catch(DataAccessException ex) { throw translate(ex); }
    }
    private void store(UUID id,int revision,byte[] image) {
        if(image==null) return;
        if(db.queryForObject("SELECT count(*) FROM tb.report_image WHERE report_id=?",Integer.class,id)>=3)
            throw conflict("IMAGE_LIMIT","Mỗi hồ sơ được đính kèm tối đa 3 ảnh.");
        byte[] nonce=files.nonce();
        db.update("INSERT INTO tb.report_image(report_id,revision,nonce,content) VALUES(?,?,?,?)",
                id,revision,nonce,files.process(Cipher.ENCRYPT_MODE,id,revision,nonce,image));
    }
    @Override public byte[] image(UUID actor,UUID id,int revision) {
        var rows=db.query("SELECT i.nonce,i.content FROM tb.report_image i JOIN tb.report r ON r.id=i.report_id "
            +"WHERE r.id=? AND i.revision=? AND (r.reporter_id=? OR ("+ADMIN+"))",
            (rs,n)->files.process(Cipher.DECRYPT_MODE,id,revision,rs.getBytes(1),rs.getBytes(2)),
            id,revision,actor,actor,actor);
        if(rows.isEmpty()) throw missing();
        return rows.getFirst();
    }
    private DomainException translate(DataAccessException ex) {
        if(!(ex.getMostSpecificCause() instanceof SQLException sql)) throw ex;
        return switch(String.valueOf(sql.getSQLState())) {
            case "F0801","23503" -> missing();
            case "F0802" -> invalid("SELF_REPORT","Bạn không thể tự tố cáo.");
            case "F0803" -> tooManyAttempts("REPORT_LIMIT","Bạn đã gửi 5 đơn trong 24 giờ qua.");
            case "F0804" -> forbidden("REPORT_DENIED","Bạn không được xử lý đơn này.");
            case "F0805","P0001","40P01" -> conflict("CASE_CHANGED","Thao tác không còn phù hợp. Hãy tải lại hồ sơ.");
            case "F0806","23514" -> invalid("NOTE","Kiểm tra lại nội dung đơn.");
            case "F4901" -> conflict("FINE_OVER_BALANCE","Người bị tố cáo không đủ TimeCoin để phạt mức này. Hãy giảm số TimeCoin phạt.");
            case "F4902" -> conflict("ADMIN_ACCOUNT","Không khóa được tài khoản quản trị viên.");
            case "F0807" -> invalid("AWARD","Số tiền phân xử hoặc mức phạt không hợp lệ.");
            case "23505" -> conflict("DUPLICATE","Đã có đơn cho đối tượng này. Hãy kiểm tra Đơn của tôi.");
            default -> throw ex;
        };
    }
}
