package vn.edu.timebank.shared.domain;

import java.util.Locale;
import java.util.regex.Pattern;

/** Canonical key shared by the skills catalog and its consumers (tb.skill.code). */
public record SkillCode(String value) {
    private static final Pattern FORMAT = Pattern.compile("[a-z][a-z0-9_-]{0,39}");

    public SkillCode {
        if (value == null || !FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid skill code");
        }
    }

    public static SkillCode fromInput(String input) {
        return new SkillCode(input == null ? null : input.strip().toLowerCase(Locale.ROOT));
    }
}
