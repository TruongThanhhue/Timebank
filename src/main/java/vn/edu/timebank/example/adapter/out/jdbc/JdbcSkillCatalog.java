package vn.edu.timebank.example.adapter.out.jdbc;

import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.edu.timebank.example.application.port.out.SkillCatalog;
import vn.edu.timebank.example.domain.CatalogSkill;
import vn.edu.timebank.shared.domain.SkillCode;

public final class JdbcSkillCatalog implements SkillCatalog {
    private final JdbcTemplate jdbc;

    public JdbcSkillCatalog(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<CatalogSkill> findByCode(SkillCode code) {
        return jdbc.query("SELECT label FROM tb.skill WHERE code = ?",
                (row, index) -> new CatalogSkill(code, row.getString("label")),
                code.value()).stream().findFirst();
    }
}
