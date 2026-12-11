package eu.keystoneqa.guard.engine;

import eu.keystoneqa.guard.enforcement.SarifReport.Location;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds the file a violation is about, for the SARIF report. Violations start with a path relative to one of the
 * scanned directories ({@code features/pay.feature:12 ...}, {@code environments/qa.yml: ...}, {@code
 * eu/example/PaySteps.java:3 ...}) or are ArchUnit messages naming a class and its source file ({@code <eu.example.
 * PaySteps.pay()> ... (PaySteps.java:42)}). Violations about no file fall back to the guard configuration file.
 */
final class ViolationLocator implements Function<String, Optional<Location>> {

    private static final Pattern PATH = Pattern.compile("^([\\w./-]+\\.\\w+)(?::(\\d+))?");
    private static final Pattern ARCH_CLASS = Pattern.compile("<([\\w$.]+)");
    private static final Pattern ARCH_SOURCE = Pattern.compile("\\((\\w+)\\.(java|kt):(\\d+)\\)");

    private final Path projectDir;
    private final List<Path> roots;
    private final Path testSources;
    private final Optional<Location> fallback;

    ViolationLocator(GuardSettings settings) {
        this.projectDir = settings.projectDir().toAbsolutePath().normalize();
        this.testSources = settings.testSources().toAbsolutePath().normalize();
        List<Path> dirs = new ArrayList<>();
        Path features = settings.featuresDir().toAbsolutePath().normalize();
        Path environments =
                settings.environmentsDir().toAbsolutePath().normalize().getParent();
        Path[] candidates = {
            features.getParent(), features, environments, testSources, settings.testResources(), projectDir
        };
        for (Path dir : candidates) {
            if (dir != null && !dirs.contains(dir.toAbsolutePath().normalize())) {
                dirs.add(dir.toAbsolutePath().normalize());
            }
        }
        this.roots = List.copyOf(dirs);
        Path config = settings.testResources().resolve(settings.configResource());
        this.fallback = Files.isRegularFile(config) ? Optional.of(new Location(uri(config), 0)) : Optional.empty();
    }

    @Override
    public Optional<Location> apply(String violation) {
        Matcher path = PATH.matcher(violation);
        if (path.find()) {
            int line = path.group(2) == null ? 0 : Integer.parseInt(path.group(2));
            for (Path root : roots) {
                Optional<Path> file = existing(root, path.group(1));
                if (file.isPresent()) {
                    return Optional.of(new Location(uri(file.get()), line));
                }
            }
        }
        Matcher type = ARCH_CLASS.matcher(violation);
        Matcher source = ARCH_SOURCE.matcher(violation);
        if (type.find() && source.find()) {
            String simpleName = source.group(1);
            String[] segments = type.group(1).split("\\.");
            for (int i = 0; i < segments.length; i++) {
                if (segments[i].equals(simpleName) || segments[i].startsWith(simpleName + "$")) {
                    String dir = String.join("/", Arrays.copyOfRange(segments, 0, i));
                    String file = (dir.isEmpty() ? "" : dir + "/") + simpleName + "." + source.group(2);
                    Optional<Path> found = existing(testSources, file);
                    if (found.isPresent()) {
                        return Optional.of(new Location(uri(found.get()), Integer.parseInt(source.group(3))));
                    }
                }
            }
        }
        return fallback;
    }

    private static Optional<Path> existing(Path root, String relative) {
        try {
            Path file = root.resolve(relative).normalize();
            return file.startsWith(root) && Files.isRegularFile(file) ? Optional.of(file) : Optional.empty();
        } catch (InvalidPathException e) {
            return Optional.empty();
        }
    }

    private String uri(Path file) {
        Path absolute = file.toAbsolutePath().normalize();
        Path relative = absolute.startsWith(projectDir) ? projectDir.relativize(absolute) : absolute;
        return relative.toString().replace('\\', '/');
    }
}
