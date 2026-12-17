package vn.edu.timebank.shared.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class SkillCodeTest {
    @Test
    void normalizesAtTheInputBoundaryAndAcceptsFortyCharacters() {
        assertEquals("java_21-core", SkillCode.fromInput("  JAVA_21-Core ").value());
        assertEquals(40, new SkillCode("a".repeat(40)).value().length());
        assertThrows(IllegalArgumentException.class, () -> new SkillCode("a".repeat(41)));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "-java", "9java", "j ava", "java!"})
    void rejectsMalformedKeys(String code) {
        assertThrows(IllegalArgumentException.class, () -> SkillCode.fromInput(code));
    }
}
