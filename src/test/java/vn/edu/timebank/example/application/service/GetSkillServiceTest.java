package vn.edu.timebank.example.application.service;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import vn.edu.timebank.example.application.port.in.GetSkillQuery;
import vn.edu.timebank.example.domain.CatalogSkill;
import vn.edu.timebank.shared.domain.SkillCode;

import static org.junit.jupiter.api.Assertions.*;

class GetSkillServiceTest {
    @Test
    void queriesThePortByCanonicalKeyAndReturnsOnlyPublicData() {
        var query = new GetSkillService(code -> {
            assertEquals(new SkillCode("java"), code);
            return Optional.of(new CatalogSkill(code, " Java "));
        });
        assertEquals(new GetSkillQuery.SkillView("java", "Java"), query.find("JAVA").orElseThrow());
    }

    @Test
    void unknownCodeIsDifferentFromInvalidInput() {
        var query = new GetSkillService(code -> Optional.empty());
        assertTrue(query.find("unknown").isEmpty());
        var neverRead = new GetSkillService(code -> fail("Invalid input reached the catalog"));
        assertThrows(GetSkillQuery.InvalidCode.class, () -> neverRead.find("123"));
    }

    @Test
    void corruptStoredLabelsAreNotClassifiedAsUserInputErrors() {
        var query = new GetSkillService(code -> Optional.of(new CatalogSkill(code, " ")));
        var error = assertThrows(IllegalArgumentException.class, () -> query.find("java"));
        assertFalse(error instanceof GetSkillQuery.InvalidCode);
    }
}
