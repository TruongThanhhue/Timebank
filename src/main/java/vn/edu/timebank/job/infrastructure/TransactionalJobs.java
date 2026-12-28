package vn.edu.timebank.job.infrastructure;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.job.application.port.in.JobUseCase;
import vn.edu.timebank.job.application.port.out.*;
import vn.edu.timebank.job.application.service.JobService;

@Service
public class TransactionalJobs implements JobUseCase {
    private final JobService core;
    public TransactionalJobs(JobStore store, JobMembers members, JobIntake intake, JobBudget budget, Clock clock) {
        core=new JobService(store,members,intake,budget,clock);
    }
    @Override @Transactional(transactionManager="businessTx",isolation=Isolation.READ_COMMITTED)
    public JobView post(UUID actor, Post post) { return core.post(actor,post); }
    @Override @Transactional(transactionManager="businessTx",isolation=Isolation.READ_COMMITTED)
    public JobView edit(UUID actor, UUID id, int revision, Post post) { return core.edit(actor,id,revision,post); }
    @Override @Transactional(transactionManager="businessTx",isolation=Isolation.READ_COMMITTED)
    public JobView close(UUID actor, UUID id, int revision) { return core.close(actor,id,revision); }
    @Override @Transactional(transactionManager="businessTx",isolation=Isolation.READ_COMMITTED)
    public ApplicationView decide(UUID actor, UUID id, Decision decision) { return core.decide(actor,id,decision); }

    // The intake port chooses exactly one transaction manager according to the job revision.
    @Override public UUID apply(UUID actor, UUID id, int revision, String message) {
        return core.apply(actor,id,revision,message);
    }
    @Override public JobView find(UUID actor, UUID id) { return core.find(actor,id); }
    @Override public Page<JobView> search(UUID actor, Filter filter, int page, int size) {
        return core.search(actor,filter,page,size);
    }
    @Override public List<NearbyJob> nearby(UUID actor, double latitude, double longitude, int radiusKm) {
        return core.nearby(actor,latitude,longitude,radiusKm);
    }
    @Override public Quota quota(UUID actor) { return core.quota(actor); }
    @Override public Page<ApplicationView> applications(UUID actor, UUID job, int page, int size) {
        return core.applications(actor,job,page,size);
    }
    @Override public Page<ApplicationView> mine(UUID actor, int page, int size) {
        return core.mine(actor,page,size);
    }
}
