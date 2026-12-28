package vn.edu.timebank.job.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import vn.edu.timebank.job.domain.Job;
import vn.edu.timebank.job.domain.Submission;

public interface JobStore {
    record Search(boolean mine, String keyword, String skill, String mode, String state, boolean endingSoon) {}
    record Usage(int used, int limit, Instant reset) {}
    int lockAndCountRecentPosts(UUID owner);
    void create(UUID id, UUID owner, Job.Terms terms);
    void edit(UUID id, Job.Terms terms);
    void close(UUID id);
    void lock(UUID job);
    Optional<Job> find(UUID id, UUID viewer);
    List<Job> search(UUID viewer, Search search, int offset, int limit);
    record Near(Job job, double km) {}
    List<Near> nearby(UUID viewer, Job.Place from, int radiusKm, int limit);
    Usage usage(UUID actor);
    Optional<Submission> submission(UUID id);
    List<Submission> submissions(UUID job, UUID worker, int offset, int limit);
    void updateStatus(UUID id, Submission.Status from, Submission.Status target);
    void rejectPending(UUID job);
}
