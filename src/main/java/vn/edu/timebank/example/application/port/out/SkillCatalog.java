package vn.edu.timebank.example.application.port.out;

import java.util.Optional;
import vn.edu.timebank.example.domain.CatalogSkill;
import vn.edu.timebank.shared.domain.SkillCode;

public interface SkillCatalog {
    Optional<CatalogSkill> findByCode(SkillCode code);
}
