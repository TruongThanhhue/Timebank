package vn.edu.timebank.job.adapter.in.web;

import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.edu.timebank.job.application.port.in.JobUseCase;
import vn.edu.timebank.job.application.port.in.JobUseCase.*;

@RestController
@RequestMapping("/api/v1")
public class JobController {
    public record Application(int revision, String message) {}
    public record Receipt(UUID id) {}
    private final JobUseCase jobs;
    public JobController(JobUseCase jobs) { this.jobs=jobs; }
    private static UUID actor(Principal user) { return UUID.fromString(user.getName()); }

    @PostMapping("/jobs") @ResponseStatus(HttpStatus.CREATED)
    public JobView post(Principal user, @RequestBody Draft body) { return jobs.post(actor(user),body.post()); }
    @PatchMapping("/jobs/{id}")
    public JobView edit(Principal user, @PathVariable UUID id, @RequestParam int revision, @RequestBody Draft body) {
        return jobs.edit(actor(user),id,revision,body.post());
    }
    @PostMapping("/jobs/{id}/close")
    public JobView close(Principal user, @PathVariable UUID id, @RequestParam int revision) {
        return jobs.close(actor(user),id,revision);
    }
    @GetMapping("/jobs/{id}")
    public JobView get(Principal user, @PathVariable UUID id) { return jobs.find(actor(user),id); }

    @GetMapping("/jobs")
    public Page<JobView> search(Principal user,@RequestParam(defaultValue="false") boolean mine,
            @RequestParam(defaultValue="") String keyword,@RequestParam(defaultValue="") String skillCode,
            @RequestParam(defaultValue="") String mode,@RequestParam(defaultValue="OPEN") String state,
            @RequestParam(defaultValue="recent") String sort,@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="12") int size) {
        return jobs.search(actor(user),new Filter(mine,keyword,skillCode,mode,state,sort),page,size);
    }
    @GetMapping("/jobs/nearby")
    public List<NearbyJob> nearby(Principal user,@RequestParam double latitude,@RequestParam double longitude,
            @RequestParam(defaultValue="5") int radius) {
        return jobs.nearby(actor(user),latitude,longitude,radius);
    }
    @GetMapping("/me/job-quota")
    public Quota quota(Principal user) { return jobs.quota(actor(user)); }
    @PostMapping("/jobs/{id}/applications") @ResponseStatus(HttpStatus.CREATED)
    public Receipt apply(Principal user, @PathVariable UUID id, @RequestBody Application body) {
        return new Receipt(jobs.apply(actor(user),id,body.revision(),body.message()));
    }
    @GetMapping("/jobs/{id}/applications")
    public Page<ApplicationView> applications(Principal user, @PathVariable UUID id,
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="12") int size) {
        return jobs.applications(actor(user),id,page,size);
    }
    @GetMapping("/me/job-applications")
    public Page<ApplicationView> mine(Principal user,@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="12") int size) {
        return jobs.mine(actor(user),page,size);
    }
    @PostMapping("/job-applications/{id}/accept")
    public ApplicationView accept(Principal user, @PathVariable UUID id) {
        return jobs.decide(actor(user),id,Decision.ACCEPT);
    }
    @PostMapping("/job-applications/{id}/reject")
    public ApplicationView reject(Principal user, @PathVariable UUID id) {
        return jobs.decide(actor(user),id,Decision.REJECT);
    }
    @PostMapping("/job-applications/{id}/withdraw")
    public ApplicationView withdraw(Principal user, @PathVariable UUID id) {
        return jobs.decide(actor(user),id,Decision.WITHDRAW);
    }
}
