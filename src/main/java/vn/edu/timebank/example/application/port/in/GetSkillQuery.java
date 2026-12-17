package vn.edu.timebank.example.application.port.in;

import java.util.Optional;

public interface GetSkillQuery {
    Optional<SkillView> find(String rawCode);

    record SkillView(String code, String label) {}

    final class InvalidCode extends IllegalArgumentException {
        public InvalidCode() {
            super("Invalid skill code");
        }
    }
}
