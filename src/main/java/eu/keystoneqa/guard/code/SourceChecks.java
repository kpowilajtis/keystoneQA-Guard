package eu.keystoneqa.guard.code;

import com.tngtech.archunit.core.domain.PackageMatcher;
import eu.keystoneqa.guard.code.JavaSource.Kind;
import eu.keystoneqa.guard.code.JavaSource.Token;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The code conventions checked on the Java test sources rather than on the compiled classes: comments and literals do
 * not survive compilation.
 *
 * <p>Each method returns one violation per problem, prefixed with its location ({@code com/example/Foo.java:12}).
 */
public final class SourceChecks {

    private static final Pattern TODO = Pattern.compile("\\b(TODO|FIXME)\\b");
    private static final Pattern URL = Pattern.compile("https?://[^\\s\"'<>]*");
    private static final int MAX_QUOTE = 80;

    private SourceChecks() {}

    /**
     * {@code code.todo-has-issue}: every {@code TODO} and {@code FIXME} comment names the ticket that removes it.
     *
     * @param sources tokenised sources
     * @param issuePattern regex of an issue key, searched on the comment line
     * @return one violation per comment line without an issue key
     */
    public static List<String> todoHasIssue(List<JavaSource> sources, String issuePattern) {
        Pattern issue = Pattern.compile(issuePattern);
        List<String> violations = new ArrayList<>();
        for (JavaSource source : sources) {
            for (Token token : source.tokens()) {
                if (token.kind() != Kind.COMMENT) {
                    continue;
                }
                Matcher todo = TODO.matcher(token.text());
                if (todo.find() && !issue.matcher(token.text()).find()) {
                    violations.add(source.at(token.line()) + " " + todo.group(1) + " without an issue key: \""
                            + abbreviate(token.text()) + "\"");
                }
            }
        }
        return violations;
    }

    /**
     * {@code code.no-hardcoded-urls}: URLs come from the environment configuration, so one test runs everywhere.
     *
     * @param sources tokenised sources
     * @param allowedUrls regexes of URLs that are not environment specific (full match)
     * @param allowedIn ArchUnit package patterns where URL literals are allowed
     * @return one violation per string literal with a URL that is not allowed
     */
    public static List<String> noHardcodedUrls(
            List<JavaSource> sources, List<String> allowedUrls, List<String> allowedIn) {
        List<Pattern> allowed = allowedUrls.stream().map(Pattern::compile).toList();
        List<String> violations = new ArrayList<>();
        for (JavaSource source : sources) {
            if (inAny(source.packageName(), allowedIn)) {
                continue;
            }
            for (Token token : source.tokens()) {
                if (token.kind() != Kind.STRING) {
                    continue;
                }
                Matcher url = URL.matcher(token.text());
                while (url.find()) {
                    String found = url.group();
                    if (allowed.stream().noneMatch(p -> p.matcher(found).matches())) {
                        violations.add(source.at(token.line()) + " URL literal \"" + abbreviate(found)
                                + "\" - read it from the environment configuration");
                    }
                }
            }
        }
        return violations;
    }

    /**
     * {@code code.no-hardcoded-credentials}: no string literal assigned to a credential-like field, variable or
     * annotation attribute. The value is never reported.
     *
     * @param sources tokenised sources
     * @param namePattern regex of names that hold credentials (full match)
     * @return one violation per assignment
     */
    public static List<String> noHardcodedCredentials(List<JavaSource> sources, String namePattern) {
        Pattern names = Pattern.compile(namePattern);
        List<String> violations = new ArrayList<>();
        for (JavaSource source : sources) {
            List<Token> code = source.tokens().stream()
                    .filter(t -> t.kind() != Kind.COMMENT)
                    .toList();
            for (int i = 0; i + 2 < code.size(); i++) {
                Token name = code.get(i);
                Token value = code.get(i + 2);
                if (name.kind() == Kind.IDENTIFIER
                        && code.get(i + 1).is("=")
                        && value.kind() == Kind.STRING
                        && !value.text().isBlank()
                        && names.matcher(name.text()).matches()) {
                    violations.add(source.at(name.line()) + " '" + name.text()
                            + "' is assigned a string literal - read credentials from the environment or a"
                            + " secret store");
                }
            }
        }
        return violations;
    }

    /**
     * Tells whether a package matches one of several ArchUnit package patterns.
     *
     * @param packageName package to test
     * @param patterns ArchUnit package patterns, for example {@code ..config..}
     * @return {@code true} when one pattern matches
     */
    public static boolean inAny(String packageName, List<String> patterns) {
        return patterns.stream().anyMatch(p -> PackageMatcher.of(p).matches(packageName));
    }

    private static String abbreviate(String text) {
        String oneLine = text.replaceAll("\\s+", " ").strip();
        return oneLine.length() <= MAX_QUOTE ? oneLine : oneLine.substring(0, MAX_QUOTE - 3) + "...";
    }
}
