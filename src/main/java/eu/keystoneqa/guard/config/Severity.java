package eu.keystoneqa.guard.config;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Arrays;
import java.util.Locale;

/**
 * What a guard check does with the violations it finds; written in lower case in {@code keystoneqa-guards.yml}.
 *
 * <p>Typical adoption path of a new check on an existing suite: {@code warn} (see the size of the problem in the guard
 * report), then {@code fail} with a baseline of the existing violations, then fix the baseline down to zero.
 */
public enum Severity {

    /** New violations, stale baseline entries and expired or unused suppressions fail the build. */
    FAIL,

    /** Everything is evaluated and reported, nothing fails the build. */
    WARN,

    /** The check does not run; it is reported as skipped. */
    OFF;

    /**
     * Reads a severity from YAML.
     *
     * <p>YAML 1.1 reads an unquoted {@code off} as boolean {@code false}, so {@code false} is accepted as {@code off};
     * {@code true} is rejected because it does not say whether to fail or warn.
     *
     * @param value scalar from the YAML file
     * @return matching severity
     * @throws IllegalArgumentException for any other value
     */
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static Severity fromYaml(Object value) {
        if (Boolean.FALSE.equals(value)) {
            return OFF;
        }
        return Arrays.stream(values())
                .filter(severity -> severity.yamlValue().equals(String.valueOf(value)))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException("'" + value + "' is not a severity, use one of fail, warn, off"));
    }

    /**
     * Returns the value as written in {@code keystoneqa-guards.yml}.
     *
     * @return {@code fail}, {@code warn} or {@code off}
     */
    @JsonValue
    public String yamlValue() {
        return name().toLowerCase(Locale.ROOT);
    }
}
