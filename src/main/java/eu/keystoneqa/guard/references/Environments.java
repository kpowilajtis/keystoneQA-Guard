package eu.keystoneqa.guard.references;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * The committed environment files of a project: one file per environment in the environments directory, either
 * {@code <environment>.properties} or {@code <environment>.yml} / {@code .yaml}. YAML files are flattened to
 * dot-separated keys ({@code service: {checkout: {base-url: x}}} becomes {@code service.checkout.base-url=x}, list
 * items become {@code key[0]}), so both formats are compared the same way.
 */
public final class Environments {

    private static final List<String> SUFFIXES = List.of(".properties", ".yml", ".yaml");
    private static final ObjectMapper YAML = new YAMLMapper();

    private Environments() {}

    /**
     * Reads every environment file of a directory (not recursive).
     *
     * @param dir environments directory
     * @return file name (for example {@code qa.properties}) to its flattened keys and values, both sorted; empty when
     *     the directory does not exist
     * @throws UncheckedIOException when a file cannot be read or is not valid YAML
     */
    public static Map<String, Map<String, String>> read(Path dir) {
        if (!Files.isDirectory(dir)) {
            return Map.of();
        }
        Map<String, Map<String, String>> environments = new TreeMap<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.filter(p -> suffix(p.getFileName().toString()) != null)
                    .filter(Files::isRegularFile)
                    .toList()) {
                String name = file.getFileName().toString();
                Map<String, String> values = name.endsWith(".properties") ? properties(file) : yaml(file);
                environments.put(name, Collections.unmodifiableMap(values));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the environment files in " + dir.toAbsolutePath(), e);
        }
        return Collections.unmodifiableMap(environments);
    }

    /**
     * Returns the environment of a file: its name without the extension.
     *
     * @param file environment file name, for example {@code qa.yml}
     * @return environment name, for example {@code qa}
     */
    public static String name(String file) {
        String suffix = suffix(file);
        return suffix == null ? file : file.substring(0, file.length() - suffix.length());
    }

    private static String suffix(String file) {
        String lower = file.toLowerCase(Locale.ROOT);
        return SUFFIXES.stream().filter(lower::endsWith).findFirst().orElse(null);
    }

    private static Map<String, String> properties(Path file) throws IOException {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        Map<String, String> values = new TreeMap<>();
        properties.stringPropertyNames().forEach(k -> values.put(k, properties.getProperty(k)));
        return values;
    }

    private static Map<String, String> yaml(Path file) throws IOException {
        Map<String, String> values = new TreeMap<>();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            flatten("", YAML.readTree(reader), values);
        } catch (IOException e) {
            throw new UncheckedIOException(
                    "Invalid environment file " + file.toAbsolutePath() + ": " + e.getMessage(), e);
        }
        return values;
    }

    private static void flatten(String key, JsonNode node, Map<String, String> values) {
        if (node == null || node.isMissingNode()) {
            return;
        }
        if (node.isObject()) {
            for (Map.Entry<String, JsonNode> e : node.properties()) {
                flatten(key.isEmpty() ? e.getKey() : key + "." + e.getKey(), e.getValue(), values);
            }
        } else if (node.isArray()) {
            for (int i = 0; i < node.size(); i++) {
                flatten(key + "[" + i + "]", node.get(i), values);
            }
        } else if (!key.isEmpty()) {
            values.put(key, node.isNull() ? "" : node.asText());
        }
    }
}
