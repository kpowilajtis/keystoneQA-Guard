package eu.keystoneqa.guard.steps;

import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.PackageMatcher;
import eu.keystoneqa.guard.code.JavaSource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Step definition hygiene checks on the compiled test classes: unused, near-duplicate, regex-based or long step
 * definitions and scattered parameter types.
 *
 * <p>Step definitions are found by their Cucumber annotations ({@code io.cucumber.java.en.Given}, ... in any
 * language package), so this class needs no Cucumber on the classpath. Each method returns one violation per problem,
 * starting with the step definition in Cucumber's location format.
 */
public final class StepHygiene {

    private static final Pattern STEP_ANNOTATION_PACKAGE = Pattern.compile("io\\.cucumber\\.java\\.[a-z_]+");
    private static final String PARAMETER_TYPE = "io.cucumber.java.ParameterType";
    private static final Pattern NOT_WORD = Pattern.compile("[^\\p{L}\\p{N}{}\\s]");

    /**
     * One step definition found in the compiled classes.
     *
     * @param location Cucumber's code location, for example {@code com.example.LoginSteps.logIn(java.lang.String)}
     * @param keyword annotation name, for example {@code When}
     * @param expression step expression
     * @param method annotated method
     */
    public record StepDefinition(String location, String keyword, String expression, JavaMethod method) {

        /**
         * Returns the location with the source line, for example {@code com.example.LoginSteps.logIn(...)
         * (LoginSteps.java:23)}.
         *
         * @return location for violation messages
         */
        public String describe() {
            return location + " " + method.getSourceCodeLocation();
        }
    }

    private StepHygiene() {}

    /**
     * Lists the step definitions declared in the given classes, in class and method order.
     *
     * @param classes compiled test classes
     * @return one entry per step annotation (a method with two annotations appears twice)
     */
    public static List<StepDefinition> stepDefinitions(JavaClasses classes) {
        List<StepDefinition> definitions = new ArrayList<>();
        List<JavaClass> sorted = classes.stream()
                .sorted((a, b) -> a.getName().compareTo(b.getName()))
                .toList();
        for (JavaClass javaClass : sorted) {
            List<JavaMethod> methods = javaClass.getMethods().stream()
                    .sorted((a, b) -> a.getFullName().compareTo(b.getFullName()))
                    .toList();
            for (JavaMethod method : methods) {
                for (JavaAnnotation<?> annotation : method.getAnnotations()) {
                    collect(definitions, method, annotation);
                }
            }
        }
        return definitions;
    }

    /**
     * {@code steps.no-unused}: every step definition of the project is used by at least one Gherkin step.
     *
     * @param dryRun result of the Cucumber dry-run over all features
     * @param classes compiled test classes of the project; definitions from libraries are not reported
     * @return one violation per unused step definition
     */
    public static List<String> noUnused(StepDryRun dryRun, JavaClasses classes) {
        List<String> violations = new ArrayList<>();
        for (StepDryRun.Definition definition : dryRun.definitions()) {
            if (!definition.used() && classes.contain(definition.className())) {
                violations.add(definition.location() + " \"" + definition.pattern()
                        + "\" is not used by any feature - delete it or write the scenario that needs it");
            }
        }
        return violations;
    }

    /**
     * {@code steps.no-near-duplicates}: step expressions that differ by a few characters (a word, an article,
     * punctuation) are one step written twice.
     *
     * @param classes compiled test classes
     * @param threshold normalised Levenshtein distance up to which two expressions are near duplicates
     * @return one violation per pair
     */
    public static List<String> noNearDuplicates(JavaClasses classes, double threshold) {
        List<StepDefinition> definitions = stepDefinitions(classes);
        List<String> normalised =
                definitions.stream().map(d -> normalise(d.expression())).toList();
        List<String> violations = new ArrayList<>();
        for (int i = 0; i < definitions.size(); i++) {
            for (int j = i + 1; j < definitions.size(); j++) {
                String a = normalised.get(i);
                String b = normalised.get(j);
                int longest = Math.max(a.length(), b.length());
                if (longest == 0 || Math.abs(a.length() - b.length()) > threshold * longest) {
                    continue;
                }
                if (levenshtein(a, b) <= threshold * longest) {
                    StepDefinition first = definitions.get(i);
                    StepDefinition second = definitions.get(j);
                    violations.add(first.describe() + " \"" + first.expression() + "\" and " + second.describe()
                            + " \"" + second.expression()
                            + "\" are near duplicates - keep one, with a parameter if needed");
                }
            }
        }
        return violations;
    }

    /**
     * {@code steps.cucumber-expressions-only}: step annotations use Cucumber expressions; regular expressions
     * ({@code ^...$}) bypass the shared parameter types.
     *
     * @param classes compiled test classes
     * @return one violation per regular expression
     */
    public static List<String> cucumberExpressionsOnly(JavaClasses classes) {
        List<String> violations = new ArrayList<>();
        for (StepDefinition definition : stepDefinitions(classes)) {
            if (definition.expression().startsWith("^")
                    || definition.expression().endsWith("$")) {
                violations.add(definition.describe() + " @" + definition.keyword() + "(\"" + definition.expression()
                        + "\") is a regular expression - use a Cucumber expression with parameter types");
            }
        }
        return violations;
    }

    /**
     * {@code steps.parameter-types-registered}: each custom parameter type is registered once, in the parameter
     * types package, so every step uses the same conversion.
     *
     * @param classes compiled test classes
     * @param parameterTypesPackage ArchUnit package pattern where {@code @ParameterType} methods live
     * @return one violation per misplaced or repeated registration
     */
    public static List<String> parameterTypesRegistered(JavaClasses classes, String parameterTypesPackage) {
        PackageMatcher allowed = PackageMatcher.of(parameterTypesPackage);
        Map<String, JavaMethod> registered = new LinkedHashMap<>();
        List<String> violations = new ArrayList<>();
        List<JavaClass> sorted = classes.stream()
                .sorted((a, b) -> a.getName().compareTo(b.getName()))
                .toList();
        for (JavaClass javaClass : sorted) {
            for (JavaMethod method : javaClass.getMethods()) {
                if (!method.isAnnotatedWith(PARAMETER_TYPE)) {
                    continue;
                }
                JavaAnnotation<?> annotation = method.getAnnotationOfType(PARAMETER_TYPE);
                String name = annotation
                        .get("name")
                        .map(String::valueOf)
                        .filter(n -> !n.isEmpty())
                        .orElse(method.getName());
                String at = method.getFullName() + " " + method.getSourceCodeLocation();
                if (!allowed.matches(javaClass.getPackageName())) {
                    violations.add(at + " registers {" + name + "} outside the parameter types package '"
                            + parameterTypesPackage + "'");
                }
                JavaMethod first = registered.putIfAbsent(name, method);
                if (first != null) {
                    violations.add(
                            at + " registers {" + name + "} again - already registered by " + first.getFullName());
                }
            }
        }
        return violations;
    }

    /**
     * {@code steps.max-length}: step definitions delegate; logic belongs in the domain layer.
     *
     * @param classes compiled test classes
     * @param sources tokenised test sources, to count statements
     * @param maxStatements maximum number of statements and control structures of a step definition method
     * @return one violation per longer step definition method
     */
    public static List<String> maxLength(JavaClasses classes, List<JavaSource> sources, int maxStatements) {
        Map<String, JavaSource> byClassFile = new LinkedHashMap<>();
        for (JavaSource source : sources) {
            byClassFile.put(source.packageName() + "/" + source.fileName(), source);
        }
        List<String> violations = new ArrayList<>();
        JavaMethod previous = null;
        for (StepDefinition definition : stepDefinitions(classes)) {
            JavaMethod method = definition.method();
            if (method.equals(previous)) {
                continue;
            }
            previous = method;
            JavaClass owner = method.getOwner();
            Optional<String> fileName = owner.getSource().flatMap(s -> s.getFileName());
            JavaSource source = fileName.map(f -> byClassFile.get(owner.getPackageName() + "/" + f))
                    .orElse(null);
            if (source == null) {
                continue;
            }
            source.statementCount(
                            method.getName(), method.getRawParameterTypes().size())
                    .filter(count -> count > maxStatements)
                    .ifPresent(count -> violations.add(definition.describe() + " has more than " + maxStatements
                            + " statements - move the logic to the domain layer and keep the step a one-liner"));
        }
        return violations;
    }

    private static void collect(List<StepDefinition> definitions, JavaMethod method, JavaAnnotation<?> annotation) {
        JavaClass type = annotation.getRawType();
        if (!STEP_ANNOTATION_PACKAGE.matcher(type.getPackageName()).matches()) {
            return;
        }
        Object value = annotation.get("value").orElse(null);
        if (value instanceof String expression) {
            definitions.add(new StepDefinition(method.getFullName(), type.getSimpleName(), expression, method));
        } else if (value instanceof JavaAnnotation<?>[] repeated) {
            for (JavaAnnotation<?> nested : repeated) {
                collect(definitions, method, nested);
            }
        }
    }

    private static String normalise(String expression) {
        String text = NOT_WORD.matcher(expression.toLowerCase(Locale.ROOT)).replaceAll(" ");
        return text.strip().replaceAll("\\s+", " ");
    }

    private static int levenshtein(String a, String b) {
        int[] previous = new int[b.length() + 1];
        int[] current = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            previous[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            current[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int substitution = previous[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
                current[j] = Math.min(substitution, Math.min(previous[j], current[j - 1]) + 1);
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[b.length()];
    }
}
