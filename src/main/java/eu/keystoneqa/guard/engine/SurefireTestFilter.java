package eu.keystoneqa.guard.engine;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The class part of Surefire's {@code -Dtest} filter, applied to the guard groups.
 *
 * <p>Surefire narrows a {@code -Dtest=SomeTest} run by scanning fewer classes, which a test engine that does not live
 * in the project's classes never sees. The pattern reaches the forked JVM as system property {@code test}, so the
 * engine applies it itself: {@code -Dtest=OrderTest} leaves the guards out, {@code -Dtest=KeystoneFeatureGuard} or
 * {@code -Dtest='*Guard'} keeps them. Supports comma-separated globs ({@code *}, {@code **}, {@code ?}), fully
 * qualified names, {@code %regex[...]}, {@code !} exclusions and {@code #method} suffixes (method filtering itself is
 * left to Surefire).
 */
final class SurefireTestFilter {

    /** System property (and configuration parameter) holding Surefire's {@code -Dtest} value. */
    static final String PROPERTY = "test";

    private final List<String> includes;
    private final List<String> excludes;

    private SurefireTestFilter(String value) {
        List<String> patterns = Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(p -> !p.isEmpty())
                .map(p -> p.contains("#") && !p.startsWith("%regex[") ? p.substring(0, p.indexOf('#')) : p)
                .toList();
        this.includes = patterns.stream()
                .filter(p -> !p.startsWith("!") && !p.isEmpty())
                .toList();
        this.excludes = patterns.stream()
                .filter(p -> p.startsWith("!"))
                .map(p -> p.substring(1).trim())
                .toList();
    }

    static Optional<SurefireTestFilter> from(Optional<String> value) {
        return value.map(String::trim).filter(v -> !v.isEmpty()).map(SurefireTestFilter::new);
    }

    /**
     * Tells whether Surefire would run a test class of this name.
     *
     * @param className fully qualified class name
     * @return {@code true} when an include pattern matches it and no exclusion does
     */
    boolean includes(String className) {
        String path = className.replace('.', '/');
        boolean included = includes.isEmpty() || includes.stream().anyMatch(p -> matches(p, path));
        return included && excludes.stream().noneMatch(p -> matches(p, path));
    }

    private static boolean matches(String pattern, String classPath) {
        if (pattern.startsWith("%regex[") && pattern.endsWith("]")) {
            String regex = pattern.substring("%regex[".length(), pattern.length() - 1);
            return Pattern.compile(regex).matcher(classPath + ".class").matches()
                    || Pattern.compile(regex)
                            .matcher(classPath.replace('/', '.'))
                            .matches();
        }
        String glob = pattern.replace('\\', '/');
        for (String extension : List.of(".java", ".class")) {
            if (glob.endsWith(extension)) {
                glob = glob.substring(0, glob.length() - extension.length());
            }
        }
        glob = glob.replace('.', '/');
        return Pattern.compile("(?:.*/)?" + toRegex(glob)).matcher(classPath).matches();
    }

    private static String toRegex(String glob) {
        StringBuilder regex = new StringBuilder();
        for (int i = 0; i < glob.length(); i++) {
            char c = glob.charAt(i);
            if (c == '*' && i + 1 < glob.length() && glob.charAt(i + 1) == '*') {
                regex.append(".*");
                i++;
                if (i + 1 < glob.length() && glob.charAt(i + 1) == '/') {
                    regex.append("/?");
                    i++;
                }
            } else if (c == '*') {
                regex.append("[^/]*");
            } else if (c == '?') {
                regex.append("[^/]");
            } else {
                regex.append(Pattern.quote(String.valueOf(c)));
            }
        }
        return regex.toString();
    }
}
