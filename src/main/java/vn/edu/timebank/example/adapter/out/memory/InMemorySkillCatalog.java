package vn.edu.timebank.example.adapter.out.memory;

import java.util.Map;
import java.util.Optional;
import vn.edu.timebank.example.application.port.out.SkillCatalog;
import vn.edu.timebank.example.domain.CatalogSkill;
import vn.edu.timebank.shared.domain.SkillCode;

public final class InMemorySkillCatalog implements SkillCatalog {
    private final Map<SkillCode, String> labels = Map.of(
            new SkillCode("java"), "Java",
            new SkillCode("python"), "Python");

    @Override
    public Optional<CatalogSkill> findByCode(SkillCode code) {
        return Optional.ofNullable(labels.get(code)).map(label -> new CatalogSkill(code, label));
    }
}
