package vn.edu.timebank.example.adapter.in.web;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.timebank.example.application.port.in.GetSkillQuery;

@RestController
@Profile({"example", "example-postgres"})
@RequestMapping("/api/v1/examples/skills")
public class SkillController {
    private final GetSkillQuery query;

    public SkillController(GetSkillQuery query) {
        this.query = query;
    }

    @GetMapping("/{code}")
    public ResponseEntity<GetSkillQuery.SkillView> get(@PathVariable String code) {
        return ResponseEntity.of(query.find(code));
    }

    @ExceptionHandler(GetSkillQuery.InvalidCode.class)
    ProblemDetail invalidCode() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Mã kỹ năng phải bắt đầu bằng chữ cái và có tối đa 40 ký tự (a-z, 0-9, _ hoặc -).");
    }
}
