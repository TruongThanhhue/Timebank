package vn.edu.timebank.job.application.service;

import java.time.Clock;
import java.util.*;
import vn.edu.timebank.job.application.port.in.JobUseCase;
import vn.edu.timebank.job.application.port.out.*;
import vn.edu.timebank.job.domain.Job;
import vn.edu.timebank.job.domain.Submission;
import vn.edu.timebank.shared.domain.VisibleText;
import vn.edu.timebank.shared.domain.WorkMode;
import static vn.edu.timebank.shared.domain.DomainException.*;

public final class JobService implements JobUseCase {
    private static final int POSTS_PER_HOUR=10;
    private final JobStore store;
    private final JobMembers members;
    private final JobIntake intake;
    private final JobBudget budget;
    private final Clock clock;

    public JobService(JobStore store, JobMembers members, JobIntake intake, JobBudget budget, Clock clock) {
        this.store=store;
        this.members=members;
        this.intake=intake;
        this.budget=budget;
        this.clock=clock;
    }

    private void active(UUID actor) {
        if (!members.active(actor)) throw forbidden("INACTIVE_MEMBER","Tài khoản không hoạt động.");
    }
    private Job.Terms terms(Post p) {
        var terms = new Job.Terms(p.title(),p.description(),p.skillCode(),p.workMode(),p.requiredLevel(),
                p.price(),p.maxApplicants(),p.deadline(),place(p));
        terms.requireFuture(clock.instant());
        if (!VisibleText.ok(terms.title()) || !VisibleText.ok(terms.description()))
            throw invalid("INVALID_TEXT","Tiêu đề và mô tả phải có chữ nhìn thấy được, không dùng ký tự đảo chiều.");
        if (!members.knownSkill(terms.skillCode())) throw invalid("UNKNOWN_SKILL","Kỹ năng không có trong danh mục.");
        return terms;
    }
    private static Job.Place place(Post p) {
        if ((p.latitude()==null) != (p.longitude()==null)) throw invalid("INVALID_PLACE","Vị trí cần đủ vĩ độ và kinh độ.");
        return p.latitude()==null || p.workMode()!=WorkMode.OFFLINE ? null : new Job.Place(p.latitude(),p.longitude());
    }
    /** Đăng tin chưa trừ tiền, tiền chỉ bị giữ lúc ký quỹ. Chặn sớm để không ai chốt việc rồi mới biết người thuê không đủ tiền. */
    private void affordable(UUID employer, long price) {
        long max=budget.canPay(employer);
        if (price>max) throw conflict("NOT_ENOUGH_COINS","Bạn chỉ trả được tối đa "+max+" TimeCoin, ít hơn thù lao "+price+" TimeCoin.");
    }
    private Job job(UUID id, UUID viewer) {
        return store.find(id,viewer).orElseThrow(() -> notFound("JOB_NOT_FOUND","Không tìm thấy tin."));
    }
    private Submission submission(UUID id) {
        return store.submission(id).orElseThrow(() -> notFound("UNKNOWN_APPLICATION","Không tìm thấy đơn."));
    }
    private static JobView view(Job j) {
        var t = j.terms();
        var data = new Post(t.title(),t.description(),t.skillCode(),t.workMode(),t.requiredLevel(),
                t.price(),t.maxApplicants(),t.deadline(),
                t.place()==null ? null : t.place().latitude(),t.place()==null ? null : t.place().longitude());
        return new JobView(j.id(),j.ownerId(),j.ownerName(),data,j.skillName(),j.state().name(),
                j.pending(),j.total(),j.revision(),j.myStatus(),j.myRoom());
    }
    private static ApplicationView view(Submission s) {
        return new ApplicationView(s.id(),s.jobId(),s.jobTitle(),s.workerId(),s.workerName(),
                s.message(),s.status().name(),s.submittedAt(),s.undoable());
    }
    private static int offset(int page, int size) {
        if (page < 0 || page > 100000 || size < 1 || size > 50)
            throw invalid("INVALID_PAGE","Trang hoặc kích thước trang không hợp lệ.");
        return page*size;
    }

    @Override public JobView post(UUID actor, Post post) {
        active(actor);
        var data=terms(post);
        affordable(actor,data.price());
        if (store.lockAndCountRecentPosts(actor)>=POSTS_PER_HOUR)
            throw tooManyAttempts("POST_LIMIT","Bạn đã đăng 10 tin trong 60 phút qua. Hãy thử lại sau.");
        var id=UUID.randomUUID();
        store.create(id,actor,data);
        return view(job(id,actor));
    }
    @Override public JobView edit(UUID actor, UUID id, int revision, Post post) {
        active(actor);
        store.lock(id);
        var old=job(id,actor);
        old.requireEditable(actor,revision);
        var changed=terms(post);
        if (changed.price()>old.terms().price()) affordable(actor,changed.price()); // sửa chữ hoặc giảm giá thì luôn được
        store.edit(id,changed);
        return view(job(id,actor));
    }
    @Override public JobView close(UUID actor, UUID id, int revision) {
        active(actor);
        store.lock(id);
        var j=job(id,actor);
        j.requireOwner(actor);
        j.requireRevision(revision);
        j.requireReviewable();
        store.close(id);
        store.rejectPending(id);
        return view(job(id,actor));
    }
    @Override public JobView find(UUID actor, UUID id) {
        active(actor);
        return view(job(id,actor));
    }
    @Override public Page<JobView> search(UUID actor, Filter f, int page, int size) {
        active(actor);
        int start=offset(page,size);
        if (!Set.of("","ONLINE","OFFLINE").contains(f.mode()) ||
            !Set.of("ALL","OPEN","FULL","EXPIRED","CLOSED","FILLED").contains(f.state()) ||
            !Set.of("recent","deadline").contains(f.sort()))
            throw invalid("INVALID_FILTER","Bộ lọc không hợp lệ.");
        var q=new JobStore.Search(f.mine(),f.keyword().isBlank() ? "" : Job.text(f.keyword(),100,"Từ khóa"),
                f.skillCode().isBlank() ? "" : Job.skill(f.skillCode()),f.mode(),f.state(),f.sort().equals("deadline"));
        var rows=store.search(actor,q,start,size+1);
        return new Page<>(rows.stream().limit(size).map(JobService::view).toList(),page,rows.size()>size);
    }
    @Override public List<NearbyJob> nearby(UUID actor, double latitude, double longitude, int radiusKm) {
        active(actor);
        if (radiusKm<1 || radiusKm>50) throw invalid("INVALID_RADIUS","Bán kính từ 1 đến 50 km.");
        return store.nearby(actor,new Job.Place(latitude,longitude),radiusKm,50).stream()
                .map(n -> new NearbyJob(view(n.job()),n.km())).toList();
    }
    @Override public Quota quota(UUID actor) {
        active(actor);
        var usage=store.usage(actor);
        return new Quota(usage.used(),usage.limit(),usage.reset());
    }
    @Override public UUID apply(UUID actor, UUID id, int revision, String message) {
        active(actor);
        var j=job(id,actor);
        j.requireApplicant(actor,revision);
        return intake.submit(actor,id,revision,Job.text(message,1000,"Lời ứng tuyển"),j.terms().requiredLevel()>0);
    }
    private Page<ApplicationView> list(UUID job, UUID worker, int page, int size) {
        var rows=store.submissions(job,worker,offset(page,size),size+1);
        return new Page<>(rows.stream().limit(size).map(JobService::view).toList(),page,rows.size()>size);
    }
    @Override public Page<ApplicationView> applications(UUID actor, UUID job, int page, int size) {
        active(actor);
        job(job,actor).requireOwner(actor);
        return list(job,null,page,size);
    }
    @Override public Page<ApplicationView> mine(UUID actor, int page, int size) {
        active(actor);
        return list(null,actor,page,size);
    }
    @Override public ApplicationView decide(UUID actor, UUID id, Decision decision) {
        active(actor);
        var jobId=submission(id).jobId();
        store.lock(jobId);
        var current=submission(id); // refresh after acquiring the shared job lock
        var target=switch (decision) {
            case ACCEPT -> Submission.Status.ACCEPTED;
            case REJECT -> Submission.Status.REJECTED;
            case WITHDRAW -> Submission.Status.WITHDRAWN;
        };
        current.authorize(job(jobId,actor),actor,target);
        if (target == Submission.Status.ACCEPTED && !members.active(current.workerId()))
            throw conflict("WORKER_INACTIVE","Người này đã ngừng dùng tài khoản. Hãy chọn người khác.");
        store.updateStatus(id,current.status(),target);
        if (target == Submission.Status.ACCEPTED) store.rejectPending(jobId);
        return view(submission(id));
    }
}
