package vn.edu.timebank.example.domain;

import java.util.Objects;
import vn.edu.timebank.shared.domain.SkillCode;

public record CatalogSkill(SkillCode code, String label) {
    public CatalogSkill {
        Objects.requireNonNull(code);
        if (label == null || label.isBlank()) {
            throw new IllegalArgumentException("Missing skill label");
        }
        label = label.strip();
    }
}
