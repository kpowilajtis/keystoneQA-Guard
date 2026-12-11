package eu.keystoneqa.guard.enforcement;

import eu.keystoneqa.guard.enforcement.CheckResult.Status;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Renders guard results as a self-contained HTML page: no external fonts, scripts or styles, so it opens offline and
 * as a CI artifact.
 *
 * <p>The page opens with a summary (verdict, status ring, one stacked bar per guard), followed by one section per
 * guard listing its checks with their violations and links to the files they are about.
 */
public final class HtmlReport {

    /** File name of the HTML report in the report directory. */
    public static final String FILE = "report.html";

    private static final String CSS = resource("report.css");
    private static final String JS = resource("report.js");

    /** keystoneQA Guard lockup from the brand release 1.0 overview; report.css colours it for the theme. */
    private static final String LOGO = resource("logo.svg")
            .strip()
            .replaceFirst("<!--.*?-->", "")
            .replaceFirst("<svg ", "<svg class=\"logo\" aria-label=\"keystoneQA Guard\" focusable=\"false\" ");

    /** Applies the saved theme before the first paint, so a light choice does not flash dark. */
    private static final String THEME_BOOT = "try{var t=localStorage.getItem(\"keystoneqa-guard-theme\");"
            + "if(t===\"light\"||t===\"dark\")document.documentElement.setAttribute(\"data-theme\",t)}catch(e){}";

    private static final String THEME_TOGGLE = "<button type=\"button\" class=\"theme-toggle\" id=\"theme-toggle\""
            + " aria-label=\"Switch to light theme\"><svg class=\"icon\" viewBox=\"0 0 16 16\" aria-hidden=\"true\""
            + " focusable=\"false\"><circle cx=\"8\" cy=\"8\" r=\"6\"/><path d=\"M8 2a6 6 0 0 1 0 12z\""
            + " fill=\"currentColor\"/></svg><span class=\"label\">Light theme</span></button>";

    private static final String FAVICON = "data:image/svg+xml;base64,"
            + Base64.getEncoder().encodeToString(resource("favicon.svg").strip().getBytes(StandardCharsets.UTF_8));

    private static final List<Status> ORDER = List.of(Status.FAIL, Status.WARN, Status.PASS, Status.OFF);

    /** A guard and the check id prefixes it owns. */
    private record Kind(String key, String name, String description) {}

    private static final Map<String, Kind> KINDS = new LinkedHashMap<>();

    static {
        Kind feature = new Kind("feature", "Feature guard", "Tags, feature file paths and step definitions.");
        KINDS.put("features", feature);
        KINDS.put("steps", feature);
        KINDS.put("gherkin", new Kind("gherkin", "Gherkin guard", "Style of the scenarios in the feature files."));
        KINDS.put(
                "references",
                new Kind(
                        "references",
                        "Reference guard",
                        "Services, personas, resources and environment keys that features and code refer to."));
        KINDS.put(
                "architecture",
                new Kind("architecture", "Architecture guard", "Dependencies and forbidden calls in the test code."));
        KINDS.put(
                "code",
                new Kind("code", "Code guard", "Naming, hard-coded values and assertions in the test sources."));
    }

    private static final List<String> KIND_ORDER =
            KINDS.values().stream().map(Kind::key).distinct().toList();

    /** The checks of one guard, in report order. */
    private record Guard(Kind kind, List<CheckResult> checks) {

        int count(Status status) {
            return (int) checks.stream().filter(r -> r.status() == status).count();
        }

        int newViolations() {
            return checks.stream().mapToInt(r -> r.violations().size()).sum();
        }

        Status status() {
            for (Status status : ORDER) {
                if (status != Status.PASS && count(status) > 0) {
                    return status == Status.OFF && count(Status.PASS) > 0 ? Status.PASS : status;
                }
            }
            return Status.PASS;
        }
    }

    private HtmlReport() {}

    /**
     * Renders results as an HTML page.
     *
     * @param results results in any order
     * @param locator finds the file (and line) a violation is about, if any
     * @param links turns a location into a link relative to the report, if it can be linked
     * @return HTML document
     */
    public static String render(
            List<CheckResult> results,
            Function<String, Optional<SarifReport.Location>> locator,
            Function<SarifReport.Location, Optional<String>> links) {
        List<Guard> guards = guards(results);
        Map<Status, Integer> counts = new EnumMap<>(Status.class);
        ORDER.forEach(status -> counts.put(
                status, (int) results.stream().filter(r -> r.status() == status).count()));
        Status verdict = verdict(counts);
        String headline = headline(counts, results.size());

        StringBuilder html = new StringBuilder(65_536);
        html.append("<!doctype html>\n<html lang=\"en\" data-theme=\"dark\">\n<head>\n<meta charset=\"utf-8\">\n")
                .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n")
                .append("<meta name=\"generator\" content=\"keystoneQA Guard\">\n")
                .append("<link rel=\"icon\" type=\"image/svg+xml\" href=\"")
                .append(FAVICON)
                .append("\">\n<script>")
                .append(THEME_BOOT)
                .append("</script>\n<title>")
                .append(esc(headline))
                .append(" - keystoneQA Guard report</title>\n<style>\n")
                .append(CSS)
                .append("</style>\n</head>\n<body>\n");

        html.append("<header class=\"band\"><div class=\"wrap band-row\"><p class=\"product\">")
                .append(LOGO)
                .append("<span>Check report</span></p><div class=\"meta-bar\"><p class=\"stamp\">");
        latest(results).ifPresent(at -> html.append("Last evaluated <time datetime=\"")
                .append(esc(at))
                .append("\">")
                .append(esc(when(at)))
                .append("</time>"));
        Optional.ofNullable(HtmlReport.class.getPackage().getImplementationVersion())
                .ifPresent(v ->
                        html.append("<span class=\"version\">v").append(esc(v)).append("</span>"));
        html.append("</p>").append(THEME_TOGGLE).append("</div></div></header>\n<main class=\"wrap\">\n");

        summary(html, guards, counts, verdict, headline, results);

        html.append("<div class=\"layout\">\n<nav class=\"toc\" aria-label=\"Guards\"><p class=\"toc-title\">Guards</p>"
                + "<ul>\n");
        for (Guard guard : guards) {
            Status status = guard.status();
            html.append("<li><a href=\"#guard-")
                    .append(esc(guard.kind().key()))
                    .append("\"><span class=\"toc-name\">")
                    .append(esc(guard.kind().name()))
                    .append("</span>");
            badge(html, status, tally(guard, status), true);
            html.append("</a></li>\n");
        }
        html.append("</ul></nav>\n<div class=\"content\">\n");

        toolbar(html, counts, results.size());
        for (Guard guard : guards) {
            section(html, guard, locator, links);
        }
        if (guards.isEmpty()) {
            html.append("<p class=\"empty\">No check has run yet. Run the tests to evaluate the guards.</p>\n");
        }
        html.append("<p class=\"empty\" id=\"empty\" hidden>No check matches the filter.</p>\n</div>\n</div>\n");

        html.append("<footer>Generated by keystoneQA Guard from ")
                .append(plural(results.size(), "check result", "check results"))
                .append(" in <code>checks/</code>. A check that did not run in this build keeps its last result until"
                        + " the next clean build. <a href=\"")
                .append(esc(SarifReport.CHECKS_DOC))
                .append("\">Checks reference</a></footer>\n</main>\n<script>\n")
                .append(JS)
                .append("</script>\n</body>\n</html>\n");
        return html.toString();
    }

    private static void summary(
            StringBuilder html,
            List<Guard> guards,
            Map<Status, Integer> counts,
            Status verdict,
            String headline,
            List<CheckResult> results) {
        int ran = results.size() - counts.get(Status.OFF);
        html.append("<section class=\"panel summary v-")
                .append(cls(verdict))
                .append("\" aria-labelledby=\"verdict\">\n<div class=\"overall\">\n");
        ring(html, counts, ran);
        html.append("<div class=\"verdict\"><p class=\"result\">");
        badge(html, verdict, resultWord(verdict, results.isEmpty()), false);
        html.append("</p><h1 id=\"verdict\">")
                .append(esc(headline))
                .append("</h1>\n<p class=\"lead\">")
                .append(esc(lead(counts)))
                .append("</p>\n<dl class=\"figures\">");
        figure(
                html,
                "New violations",
                results.stream().mapToInt(r -> r.violations().size()).sum());
        figure(
                html,
                "Baselined",
                results.stream().mapToInt(r -> r.baselined().size()).sum());
        figure(
                html,
                "Suppressed",
                results.stream().mapToInt(r -> r.suppressed().size()).sum());
        figure(
                html,
                "Housekeeping",
                results.stream()
                        .mapToInt(r -> r.staleBaseline().size()
                                + r.expiredSuppressions().size()
                                + r.unusedSuppressions().size())
                        .sum());
        html.append("</dl>\n</div>\n</div>\n");

        if (!guards.isEmpty()) {
            html.append("<table class=\"overview\">\n<caption>Checks per guard</caption>\n<thead><tr>"
                    + "<th scope=\"col\">Guard</th><th scope=\"col\" class=\"bar-col\">Result</th>"
                    + "<th scope=\"col\" class=\"num\">Fail</th><th scope=\"col\" class=\"num\">Warn</th>"
                    + "<th scope=\"col\" class=\"num\">Pass</th><th scope=\"col\" class=\"num\">Off</th>"
                    + "<th scope=\"col\" class=\"num\">New violations</th></tr></thead>\n<tbody>\n");
            for (Guard guard : guards) {
                html.append("<tr><th scope=\"row\"><a href=\"#guard-")
                        .append(esc(guard.kind().key()))
                        .append("\">")
                        .append(esc(guard.kind().name()))
                        .append("</a></th><td class=\"bar-col\"><span class=\"bar\" role=\"img\" aria-label=\"")
                        .append(esc(ORDER.stream()
                                .map(s -> guard.count(s) + " " + word(s).toLowerCase(Locale.ROOT))
                                .reduce((a, b) -> a + ", " + b)
                                .orElse("")))
                        .append("\">");
                for (Status status : ORDER) {
                    int count = guard.count(status);
                    if (count > 0) {
                        html.append("<span class=\"seg c-")
                                .append(cls(status))
                                .append("\" style=\"flex-grow:")
                                .append(count)
                                .append("\"></span>");
                    }
                }
                html.append("</span></td>");
                for (Status status : ORDER) {
                    int count = guard.count(status);
                    html.append("<td class=\"num")
                            .append(count == 0 ? " zero" : " t-" + cls(status))
                            .append("\">")
                            .append(count)
                            .append("</td>");
                }
                int fresh = guard.newViolations();
                html.append("<td class=\"num")
                        .append(fresh == 0 ? " zero" : " strong")
                        .append("\">")
                        .append(fresh)
                        .append("</td></tr>\n");
            }
            html.append("</tbody>\n</table>\n");
        }
        html.append("</section>\n");
    }

    private static void ring(StringBuilder html, Map<Status, Integer> counts, int ran) {
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        double radius = 52;
        double circumference = 2 * Math.PI * radius;
        html.append("<figure class=\"ring\"><svg viewBox=\"0 0 128 128\" aria-hidden=\"true\" focusable=\"false\">")
                .append("<circle class=\"track\" cx=\"64\" cy=\"64\" r=\"52\"/>");
        long segments = counts.values().stream().filter(c -> c > 0).count();
        double gap = segments > 1 ? 2 : 0;
        double offset = 0;
        for (Status status : ORDER) {
            int count = counts.get(status);
            if (count == 0 || total == 0) {
                continue;
            }
            double length = circumference * count / total;
            double visible = Math.max(length - gap, 0.5);
            html.append("<circle class=\"seg c-")
                    .append(cls(status))
                    .append("\" cx=\"64\" cy=\"64\" r=\"52\" stroke-dasharray=\"")
                    .append(num(visible))
                    .append(' ')
                    .append(num(circumference - visible))
                    .append("\" stroke-dashoffset=\"")
                    .append(num(-offset))
                    .append("\" style=\"--len:")
                    .append(num(visible))
                    .append(";--c:")
                    .append(num(circumference))
                    .append("\"/>");
            offset += length;
        }
        html.append("</svg><figcaption>");
        if (ran > 0) {
            html.append("<strong>")
                    .append(Math.round(100.0 * counts.get(Status.PASS) / ran))
                    .append("%</strong><span>of ")
                    .append(plural(ran, "check", "checks"))
                    .append(" pass</span>");
        } else {
            html.append("<strong>&#8211;</strong><span>no check ran</span>");
        }
        html.append("</figcaption></figure>\n<ul class=\"legend\">");
        for (Status status : ORDER) {
            html.append("<li><span class=\"swatch c-")
                    .append(cls(status))
                    .append("\"></span>")
                    .append(word(status))
                    .append(" <strong>")
                    .append(counts.get(status))
                    .append("</strong></li>");
        }
        html.append("</ul>\n");
    }

    private static void figure(StringBuilder html, String label, int value) {
        html.append("<div><dt>")
                .append(esc(label))
                .append("</dt><dd")
                .append(value == 0 ? " class=\"zero\"" : "")
                .append(">")
                .append(value)
                .append("</dd></div>");
    }

    private static void toolbar(StringBuilder html, Map<Status, Integer> counts, int total) {
        html.append(
                        "<div class=\"toolbar\" role=\"search\">\n<div class=\"statuses\" role=\"group\" aria-label=\"Show\">")
                .append("<button type=\"button\" data-filter=\"all\" aria-pressed=\"true\">All <span>")
                .append(total)
                .append("</span></button>");
        for (Status status : ORDER) {
            int count = counts.get(status);
            html.append("<button type=\"button\" data-filter=\"")
                    .append(cls(status))
                    .append("\" aria-pressed=\"false\"")
                    .append(count == 0 ? " disabled" : "")
                    .append("><span class=\"dot c-")
                    .append(cls(status))
                    .append("\"></span>")
                    .append(word(status))
                    .append(" <span>")
                    .append(count)
                    .append("</span></button>");
        }
        html.append("</div>\n<input type=\"search\" id=\"search\" placeholder=\"Find a check or violation\""
                + " aria-label=\"Find a check or violation\" autocomplete=\"off\" spellcheck=\"false\">\n</div>\n");
    }

    private static void section(
            StringBuilder html,
            Guard guard,
            Function<String, Optional<SarifReport.Location>> locator,
            Function<SarifReport.Location, Optional<String>> links) {
        String key = guard.kind().key();
        html.append("<section class=\"panel guard\" id=\"guard-")
                .append(esc(key))
                .append("\" aria-labelledby=\"guard-")
                .append(esc(key))
                .append("-title\">\n<header class=\"guard-head\"><div><h2 id=\"guard-")
                .append(esc(key))
                .append("-title\">")
                .append(esc(guard.kind().name()))
                .append("</h2><p>")
                .append(esc(guard.kind().description()))
                .append("</p></div><p class=\"tally\">");
        for (Status status : ORDER) {
            int count = guard.count(status);
            if (count > 0) {
                badge(html, status, count + " " + word(status).toLowerCase(Locale.ROOT), true);
            }
        }
        html.append("</p></header>\n<div class=\"columns\" aria-hidden=\"true\"><span>Status</span><span>Check</span>")
                .append("<span>New</span><span>Baselined</span><span>Suppressed</span><span></span></div>\n");
        for (CheckResult result : guard.checks()) {
            check(html, result, locator, links);
        }
        html.append("</section>\n");
    }

    private static void check(
            StringBuilder html,
            CheckResult result,
            Function<String, Optional<SarifReport.Location>> locator,
            Function<SarifReport.Location, Optional<String>> links) {
        boolean open = result.status() == Status.FAIL || result.status() == Status.WARN;
        html.append("<details class=\"check s-")
                .append(cls(result.status()))
                .append("\" id=\"check-")
                .append(esc(result.check()))
                .append("\" data-status=\"")
                .append(cls(result.status()))
                .append('"')
                .append(open ? " open" : "")
                .append(">\n<summary><span class=\"cell\">");
        badge(html, result.status(), word(result.status()), true);
        html.append("</span><span class=\"id\"><code>")
                .append(esc(result.check()))
                .append("</code>");
        int other = result.staleBaseline().size()
                + result.expiredSuppressions().size()
                + result.unusedSuppressions().size();
        if (other > 0) {
            html.append("<span class=\"other\">")
                    .append(plural(other, "housekeeping problem", "housekeeping problems"))
                    .append("</span>");
        }
        html.append("</span>");
        count(html, result.violations().size(), "new", true);
        count(html, result.baselined().size(), "baselined", false);
        count(html, result.suppressed().size(), "suppressed", false);
        html.append("<span class=\"chevron\" aria-hidden=\"true\"></span></summary>\n<div class=\"body\">\n")
                .append("<p class=\"meta\">Severity <strong>")
                .append(esc(result.severity().yamlValue()))
                .append("</strong>, evaluated <time datetime=\"")
                .append(esc(result.evaluatedAt()))
                .append("\">")
                .append(esc(when(result.evaluatedAt())))
                .append("</time>");
        if (result.baselineUpdated()) {
            html.append(", baseline regenerated in this run");
        }
        html.append(". <a href=\"")
                .append(esc(SarifReport.CHECKS_DOC + "#" + result.check().replace(".", "")))
                .append("\">How this check works</a></p>\n");
        if (result.status() == Status.OFF) {
            html.append("<p class=\"note\">Switched off with severity <code>off</code>.</p>\n");
        } else if (result.found() + result.problems() == 0) {
            html.append("<p class=\"note\">Nothing found.</p>\n");
        }
        list(
                html,
                "New violations",
                "Fix them, or accept them with a suppression in keystoneqa-guards.yml.",
                result.violations(),
                true,
                locator,
                links);
        list(
                html,
                "Stale baseline entries",
                "They no longer occur. Remove them from " + Baseline.FILE_NAME
                        + ", or rerun with -Dkeystoneqa.guard.baseline.update=true.",
                result.staleBaseline(),
                true,
                locator,
                links);
        list(
                html,
                "Expired suppressions",
                "Fix the violation, or renew the suppression with a new until date.",
                result.expiredSuppressions(),
                true,
                locator,
                links);
        list(
                html,
                "Unused suppressions",
                "They match nothing. Remove them from keystoneqa-guards.yml.",
                result.unusedSuppressions(),
                true,
                locator,
                links);
        list(
                html,
                "Suppressed",
                "Accepted by a suppression in keystoneqa-guards.yml.",
                result.suppressed(),
                false,
                locator,
                links);
        list(
                html,
                "Baselined",
                "Existing debt recorded in " + Baseline.FILE_NAME + ". Fixing them shrinks the baseline.",
                result.baselined(),
                false,
                locator,
                links);
        html.append("</div>\n</details>\n");
    }

    private static void badge(StringBuilder html, Status status, String text, boolean small) {
        html.append("<span class=\"badge b-")
                .append(cls(status))
                .append(small ? "" : " large")
                .append("\"><span class=\"glyph\" aria-hidden=\"true\">")
                .append(glyph(status))
                .append("</span>")
                .append(esc(text))
                .append("</span>");
    }

    private static void count(StringBuilder html, int count, String label, boolean problem) {
        html.append("<span class=\"n")
                .append(count == 0 ? " zero" : problem ? " hot" : "")
                .append("\" data-label=\"")
                .append(label)
                .append("\">")
                .append(count)
                .append("</span>");
    }

    private static void list(
            StringBuilder html,
            String title,
            String hint,
            List<String> items,
            boolean problem,
            Function<String, Optional<SarifReport.Location>> locator,
            Function<SarifReport.Location, Optional<String>> links) {
        if (items.isEmpty()) {
            return;
        }
        html.append("<section class=\"items")
                .append(problem ? " problem" : " accepted")
                .append("\"><h3>")
                .append(esc(title))
                .append(" <span class=\"count\">")
                .append(items.size())
                .append("</span></h3><p class=\"hint\">")
                .append(esc(hint))
                .append("</p>\n<ol>\n");
        for (String item : items) {
            html.append("<li><code>").append(esc(item)).append("</code>");
            locator.apply(item).ifPresent(location -> {
                String text = location.uri() + (location.line() > 0 ? ":" + location.line() : "");
                Optional<String> href = links.apply(location);
                html.append(
                                href.isPresent()
                                        ? "<a class=\"loc\" href=\"" + esc(href.get()) + "\">"
                                        : "<span class=\"loc\">")
                        .append(esc(text))
                        .append(href.isPresent() ? "</a>" : "</span>");
            });
            html.append("</li>\n");
        }
        html.append("</ol></section>\n");
    }

    private static List<Guard> guards(List<CheckResult> results) {
        Map<String, List<CheckResult>> byKind = new LinkedHashMap<>();
        Map<String, Kind> kinds = new LinkedHashMap<>();
        for (CheckResult result : results) {
            Kind kind = kind(result.check());
            kinds.putIfAbsent(kind.key(), kind);
            byKind.computeIfAbsent(kind.key(), k -> new ArrayList<>()).add(result);
        }
        return kinds.values().stream()
                .sorted(Comparator.comparingInt((Kind k) -> rank(k.key())).thenComparing(Kind::key))
                .map(kind -> new Guard(
                        kind,
                        byKind.get(kind.key()).stream()
                                .sorted(Comparator.comparingInt((CheckResult r) -> ORDER.indexOf(r.status()))
                                        .thenComparing(CheckResult::check))
                                .toList()))
                .toList();
    }

    private static Kind kind(String check) {
        int dot = check.indexOf('.');
        String prefix = dot < 0 ? check : check.substring(0, dot);
        Kind kind = KINDS.get(prefix);
        if (kind != null) {
            return kind;
        }
        String name = prefix.isEmpty() ? "Other" : Character.toUpperCase(prefix.charAt(0)) + prefix.substring(1);
        return new Kind("custom-" + prefix, name + " checks", "Checks added by the project.");
    }

    private static int rank(String key) {
        int rank = KIND_ORDER.indexOf(key);
        return rank < 0 ? KIND_ORDER.size() : rank;
    }

    private static String tally(Guard guard, Status status) {
        return switch (status) {
            case FAIL -> guard.count(Status.FAIL) + " failing";
            case WARN -> plural(guard.count(Status.WARN), "warning", "warnings");
            case PASS -> "pass";
            case OFF -> "off";
        };
    }

    private static Status verdict(Map<Status, Integer> counts) {
        if (counts.get(Status.FAIL) > 0) {
            return Status.FAIL;
        }
        if (counts.get(Status.WARN) > 0) {
            return Status.WARN;
        }
        return counts.get(Status.PASS) > 0 ? Status.PASS : Status.OFF;
    }

    private static String resultWord(Status verdict, boolean empty) {
        if (empty) {
            return "Not run";
        }
        return switch (verdict) {
            case FAIL -> "Build fails";
            case WARN -> "Passes with warnings";
            case PASS -> "Passes";
            case OFF -> "Switched off";
        };
    }

    private static String headline(Map<Status, Integer> counts, int total) {
        int ran = total - counts.get(Status.OFF);
        int fail = counts.get(Status.FAIL);
        int warn = counts.get(Status.WARN);
        if (total == 0) {
            return "No check has run yet";
        }
        if (ran == 0) {
            return "Every check is switched off";
        }
        if (fail > 0) {
            return fail + " of " + plural(ran, "check", "checks") + (fail == 1 ? " fails" : " fail");
        }
        String all = ran == 1 ? "The only check passes" : "All " + ran + " checks pass";
        return warn == 0 ? all : all + ", " + warn + " with " + (warn == 1 ? "a warning" : "warnings");
    }

    private static String lead(Map<Status, Integer> counts) {
        if (counts.get(Status.FAIL) > 0) {
            return "The build fails until the problems below are resolved. Each check says what to do.";
        }
        if (counts.get(Status.WARN) > 0) {
            return "Warnings do not fail the build. Resolve them before the checks are set to fail.";
        }
        if (counts.get(Status.PASS) > 0) {
            return "No new violations.";
        }
        return "Run the tests to evaluate the checks.";
    }

    private static Optional<String> latest(List<CheckResult> results) {
        return results.stream().map(CheckResult::evaluatedAt).max(Comparator.naturalOrder());
    }

    private static String word(Status status) {
        return switch (status) {
            case PASS -> "Pass";
            case WARN -> "Warn";
            case FAIL -> "Fail";
            case OFF -> "Off";
        };
    }

    private static String glyph(Status status) {
        return switch (status) {
            case PASS -> "&#10003;";
            case WARN -> "!";
            case FAIL -> "&#10005;";
            case OFF -> "&#8211;";
        };
    }

    private static String cls(Status status) {
        return status.name().toLowerCase(Locale.ROOT);
    }

    private static String when(String iso) {
        String text = iso.replace('T', ' ');
        int zone = Math.max(text.indexOf('+', 10), Math.max(text.indexOf('Z', 10), text.lastIndexOf('-')));
        return zone >= 16 ? text.substring(0, zone) : text;
    }

    private static String plural(int count, String one, String many) {
        return count + " " + (count == 1 ? one : many);
    }

    private static String num(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    static String esc(String text) {
        StringBuilder out = new StringBuilder(text.length() + 16);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&#39;");
                default -> out.append(c);
            }
        }
        return out.toString();
    }

    private static String resource(String name) {
        try (InputStream in = HtmlReport.class.getResourceAsStream("/META-INF/keystoneqa/report/" + name)) {
            if (in == null) {
                throw new IllegalStateException("Missing report resource " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
