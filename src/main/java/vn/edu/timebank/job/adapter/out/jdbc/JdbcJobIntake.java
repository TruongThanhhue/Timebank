package vn.edu.timebank.job.adapter.out.jdbc;

import java.sql.SQLException;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.timebank.job.application.port.out.JobIntake;
import vn.edu.timebank.job.domain.Job;
import vn.edu.timebank.verification.application.port.in.VerifiedJobs;
import static vn.edu.timebank.shared.domain.DomainException.*;

@Component
public class JdbcJobIntake implements JobIntake {
    private final JdbcTemplate business, proof;
    private final TransactionTemplate regularTx, specialistTx;
    private final VerifiedJobs verified;

    public JdbcJobIntake(@Qualifier("businessJdbc") JdbcTemplate business, @Qualifier("proofJdbc") JdbcTemplate proof,
                         @Qualifier("businessTx") PlatformTransactionManager regular,
                         @Qualifier("proofTx") PlatformTransactionManager specialist, VerifiedJobs verified) {
        this.business=business;
        this.proof=proof;
        this.regularTx=transaction(regular);
        this.specialistTx=transaction(specialist);
        this.verified=verified;
    }

    private static TransactionTemplate transaction(PlatformTransactionManager manager) {
        var tx=new TransactionTemplate(manager);
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        return tx;
    }

    @Override public UUID submit(UUID worker, UUID job, int revision, String message, boolean specialist) {
        // F11 applies via the signer connection. Reserve on that very connection so failure
        // rolls back both writes and cannot leave a slot taken or wait on our own lock.
        var tx=specialist ? specialistTx : regularTx;
        var jdbc=specialist ? proof : business;
        try {
            return tx.execute(status -> {
                var id=jdbc.queryForObject("SELECT tb.reserve_job_application(?,?,?,?)",UUID.class,
                        worker,job,revision,message);
                if (specialist) verified.apply(worker,job);
                else jdbc.query("SELECT tb.apply_for_job(?,?)",(r,n)->true,worker,job);
                return id;
            });
        } catch (DataAccessException failure) {
            if (!(failure.getMostSpecificCause() instanceof SQLException sql) || sql.getSQLState()==null) throw failure;
            throw switch (sql.getSQLState()) {
                case "P1201" -> notFound("JOB_NOT_FOUND","Không tìm thấy tin.");
                case "P1202" -> invalid("OWN_JOB","Không thể ứng tuyển tin của bạn.");
                case "P1203" -> Job.changed();
                case "P1204", "23505" -> Job.duplicate();
                case "P1205" -> Job.full();
                case "P1206" -> tooManyAttempts("DAILY_LIMIT","Đã hết lượt hôm nay. Hạn mức làm mới lúc 0 giờ Việt Nam.");
                case "P0001" -> sql.getMessage().contains("SKILL_NOT_VERIFIED")
                        ? forbidden("SKILL_NOT_VERIFIED","Cần chứng thực còn hạn đúng kỹ năng và đủ cấp.")
                        : failure;
                default -> failure;
            };
        }
    }
}
