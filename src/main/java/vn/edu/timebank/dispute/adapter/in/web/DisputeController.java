package vn.edu.timebank.dispute.adapter.in.web;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.timebank.dispute.application.port.in.Disputes;
import vn.edu.timebank.dispute.application.port.in.Disputes.*;

@RestController
@RequestMapping("/api/v1")
public class DisputeController {
    // Dùng DTO cho trường tùy chọn, giữ cấu hình Jackson nghiêm ngặt của cả ứng dụng.
    public static final class Form {
        public UUID targetId, bookingId, contractId, jobId;
        public Category category;
        public String reason;
        Submission value() { return new Submission(targetId,bookingId,contractId,jobId,category,reason); }
    }
    public static final class Action {
        public Integer revision;
        public String note;
        public Long award;
        public Fine fine;
        Step value() { return new Step(revision,note,award,fine); }
    }
    private final Disputes cases;
    public DisputeController(Disputes cases) { this.cases=cases; }
    private UUID actor(Principal user) { return UUID.fromString(user.getName()); }

    @GetMapping("/disputes/subjects")
    public List<Map<String,Object>> subjects(Principal user,@RequestParam String type,
            @RequestParam(defaultValue="") String q,@RequestParam(defaultValue="0") int page) {
        return cases.subjects(actor(user),type,q,page);
    }
    @PostMapping(value="/disputes",consumes=MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Receipt create(Principal user,@RequestBody Form entry) {
        return cases.submit(actor(user),entry.value(),null);
    }
    @PostMapping(value="/disputes",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Receipt upload(Principal user,@RequestPart Form entry,@RequestPart MultipartFile image) {
        return cases.submit(actor(user),entry.value(),ReportImage.read(image));
    }
    @GetMapping("/me/disputes")
    public List<Map<String,Object>> mine(Principal user,@RequestParam(defaultValue="") String status,
            @RequestParam(defaultValue="0") int page) {
        return cases.list(actor(user),false,status,"",page);
    }
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/disputes")
    public List<Map<String,Object>> queue(Principal user,@RequestParam(defaultValue="") String status,
            @RequestParam(defaultValue="") String kind,@RequestParam(defaultValue="0") int page) {
        return cases.list(actor(user),true,status,kind,page);
    }
    @GetMapping("/disputes/{id}")
    public Detail detail(Principal user,@PathVariable UUID id) { return cases.detail(actor(user),id); }

    @GetMapping(value="/disputes/{id}/images/{revision}",produces=MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> image(Principal user,@PathVariable UUID id,@PathVariable int revision) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(cases.image(actor(user),id,revision));
    }
    @PostMapping("/disputes/{id}/withdraw") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdraw(Principal user,@PathVariable UUID id,@RequestBody Action step) {
        cases.change(actor(user),id,"WITHDRAW",step.value(),null);
    }
    @PostMapping(value="/disputes/{id}/supplement",consumes=MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supplement(Principal user,@PathVariable UUID id,@RequestBody Action step) {
        cases.change(actor(user),id,"SUPPLEMENT",step.value(),null);
    }
    @PostMapping(value="/disputes/{id}/supplement",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void attach(Principal user,@PathVariable UUID id,@RequestPart Action entry,@RequestPart MultipartFile image) {
        cases.change(actor(user),id,"SUPPLEMENT",entry.value(),ReportImage.read(image));
    }
    // Bằng chứng để phân xử: điều khoản, chat và tệp kết quả của hợp đồng đang tranh chấp.
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/disputes/{id}/evidence")
    public Evidence evidence(Principal user,@PathVariable UUID id,@RequestParam(defaultValue="0") int page) {
        return cases.evidence(actor(user),id,page);
    }
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping(value="/admin/disputes/{id}/file",produces=MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ResponseEntity<byte[]> file(Principal user,@PathVariable UUID id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header("Content-Disposition","attachment; filename=\"ket-qua\"").body(cases.file(actor(user),id));
    }
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/admin/disputes/{id}/{action}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decide(Principal user,@PathVariable UUID id,@PathVariable Decision action,@RequestBody Action step) {
        cases.change(actor(user),id,action.name(),step.value(),null);
    }
}
