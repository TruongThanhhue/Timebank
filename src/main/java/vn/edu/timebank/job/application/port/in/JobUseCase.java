package vn.edu.timebank.job.application.port.in;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import vn.edu.timebank.shared.domain.WorkMode;

public interface JobUseCase {
    record Post(String title, String description, String skillCode, WorkMode workMode,
                int requiredLevel, long price, int maxApplicants, Instant deadline) {}
    record Filter(boolean mine, String keyword, String skillCode, String mode, String state, String sort) {}
    record JobView(UUID id, UUID ownerId, String ownerName, Post terms, String skillName,
                   String state, int pending, long total, int revision, String myStatus) {}
    record ApplicationView(UUID id, UUID jobId, String jobTitle, UUID workerId, String workerName,
                           String message, String status, Instant submittedAt, boolean undoable) {}
    record Page<T>(List<T> items, int page, boolean hasNext) {}
    record Quota(int used, int dailyLimit, Instant resetsAt) {}
    enum Decision { ACCEPT, REJECT, WITHDRAW }

    JobView post(UUID actor, Post post);
    JobView edit(UUID actor, UUID id, int revision, Post post);
    JobView close(UUID actor, UUID id, int revision);
    JobView find(UUID actor, UUID id);
    Page<JobView> search(UUID actor, Filter filter, int page, int size);
    Quota quota(UUID actor);
    UUID apply(UUID actor, UUID job, int revision, String message);
    Page<ApplicationView> applications(UUID actor, UUID job, int page, int size);
    Page<ApplicationView> mine(UUID actor, int page, int size);
    ApplicationView decide(UUID actor, UUID id, Decision decision);
}
