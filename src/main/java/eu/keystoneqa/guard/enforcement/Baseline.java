package eu.keystoneqa.guard.enforcement;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLGenerator;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Known violations that do not fail the build: the ratchet that lets a check be set to {@code fail} on a suite that
 * does not comply yet.
 *
 * <p>Stored in {@code src/test/resources/keystoneqa-guards-baseline.yml}, one list of violation keys per check id. Keys
 * are violation texts without line numbers (see {@link GuardEnforcer#key(String)}), so editing a file does not
 * invalidate its entries. Entries that no longer occur fail their check until removed: the baseline only shrinks.
 *
 * <p>Generated, never hand-written: run the guards with {@code -Dkeystoneqa.guard.baseline.update=true} and review the
 * diff. The file is deleted when the last entry is gone. Instances are immutable.
 */
public final class Baseline {

    /** Conventional file name, next to {@code keystoneqa-guards.yml}. */
    public static final String FILE_NAME = "keystoneqa-guards-baseline.yml";

    private static final String HEADER =
            """
            # keystoneQA Guard baseline: known violations that do not fail the build (existing debt).
            # GENERATED - do not edit by hand. Regenerate with: mvn test -Dkeystoneqa.guard.baseline.update=true
            # Entries that no longer occur fail the build until removed, so this file only shrinks.
            """;

    private static final ObjectMapper YAML = YAMLMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .disable(YAMLGenerator.Feature.WRITE_DOC_START_MARKER)
            .disable(YAMLGenerator.Feature.SPLIT_LINES)
            .enable(YAMLGenerator.Feature.INDENT_ARRAYS_WITH_INDICATOR)
            .build();

    private final Map<String, Set<String>> entries;

    private Baseline(Map<String, Set<String>> entries) {
        this.entries = entries;
    }

    /**
     * Returns a baseline without entries.
     *
     * @return empty baseline
     */
    public static Baseline empty() {
        return new Baseline(Collections.emptyMap());
    }

    /**
     * Reads a baseline file.
     *
     * @param file baseline file; a missing file means no baseline
     * @return baseline with the file's entries
     * @throws IllegalStateException when the file is not a mapping of check ids to lists of strings
     */
    public static Baseline load(Path file) {
        if (!Files.isRegularFile(file)) {
            return empty();
        }
        try {
            String yaml = Files.readString(file, StandardCharsets.UTF_8);
            Map<String, List<String>> read = yaml.isBlank() ? null : YAML.readValue(yaml, new TypeReference<>() {});
            Map<String, Set<String>> entries = new TreeMap<>();
            if (read != null) {
                read.forEach((check, keys) -> {
                    if (keys != null && !keys.isEmpty()) {
                        entries.put(check, Collections.unmodifiableSet(new TreeSet<>(keys)));
                    }
                });
            }
            return new Baseline(Collections.unmodifiableMap(entries));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "Invalid " + file + ": " + e.getOriginalMessage()
                            + " - regenerate it with -Dkeystoneqa.guard.baseline.update=true",
                    e);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + file, e);
        }
    }

    /**
     * Returns the accepted violation keys of one check.
     *
     * @param check check id
     * @return keys, empty when the check has no baseline
     */
    public Set<String> entries(String check) {
        return entries.getOrDefault(check, Set.of());
    }

    /**
     * Returns the check ids that have entries.
     *
     * @return sorted check ids
     */
    public Set<String> checks() {
        return entries.keySet();
    }

    /**
     * Counts all entries.
     *
     * @return number of accepted violations over all checks
     */
    public int size() {
        return entries.values().stream().mapToInt(Set::size).sum();
    }

    /**
     * Returns a copy with the entries of one check replaced.
     *
     * @param check check id
     * @param keys new violation keys of the check; empty removes the check
     * @return updated baseline
     */
    public Baseline with(String check, Collection<String> keys) {
        Map<String, Set<String>> updated = new TreeMap<>(entries);
        if (keys.isEmpty()) {
            updated.remove(check);
        } else {
            updated.put(check, Collections.unmodifiableSet(new TreeSet<>(keys)));
        }
        return new Baseline(Collections.unmodifiableMap(updated));
    }

    /**
     * Writes the baseline sorted, so regenerating it gives minimal diffs; deletes the file when the baseline is empty.
     *
     * @param file target file
     * @throws UncheckedIOException when the file cannot be written
     */
    public void save(Path file) {
        try {
            if (entries.isEmpty()) {
                Files.deleteIfExists(file);
                return;
            }
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            Files.writeString(file, HEADER + YAML.writeValueAsString(entries), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write " + file, e);
        }
    }
}
