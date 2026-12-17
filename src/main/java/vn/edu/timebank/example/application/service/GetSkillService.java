package vn.edu.timebank.example.application.service;

import java.util.Optional;
import vn.edu.timebank.example.application.port.in.GetSkillQuery;
import vn.edu.timebank.example.application.port.out.SkillCatalog;
import vn.edu.timebank.shared.domain.SkillCode;

public final class GetSkillService implements GetSkillQuery {
    private final SkillCatalog catalog;

    public GetSkillService(SkillCatalog catalog) {
        this.catalog = catalog;
    }

    @Override
    public Optional<SkillView> find(String rawCode) {
        SkillCode code;
        try {
            code = SkillCode.fromInput(rawCode);
        } catch (IllegalArgumentException invalidInput) {
            throw new InvalidCode();
        }
        return catalog.findByCode(code)
                .map(skill -> new SkillView(skill.code().value(), skill.label()));
    }
}
