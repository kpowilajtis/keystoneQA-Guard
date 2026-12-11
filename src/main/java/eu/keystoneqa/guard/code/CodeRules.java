package eu.keystoneqa.guard.code;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaCodeUnitAccess;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaFieldAccess;
import com.tngtech.archunit.core.domain.JavaMember;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.domain.PackageMatcher;
import eu.keystoneqa.guard.config.ArchitectureConfig.Packages;
import eu.keystoneqa.guard.config.CodeConfig.ForbiddenApi;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * The code conventions checked on the compiled test classes with ArchUnit.
 *
 * <p>Each method returns one violation per problem in ArchUnit's wording ({@code Method <a.B.c()> calls method
 * <...> in (B.java:12)}), followed by what to do instead.
 */
public final class CodeRules {

    private static final Set<String> ORDER_ANNOTATIONS =
            Set.of("org.junit.jupiter.api.TestMethodOrder", "org.junit.jupiter.api.Order", "org.junit.FixMethodOrder");

    private static final Set<String> MUTABLE_TYPES = Set.of(
            "java.util.ArrayList",
            "java.util.LinkedList",
            "java.util.Vector",
            "java.util.Stack",
            "java.util.HashMap",
            "java.util.LinkedHashMap",
            "java.util.TreeMap",
            "java.util.Hashtable",
            "java.util.IdentityHashMap",
            "java.util.WeakHashMap",
            "java.util.EnumMap",
            "java.util.HashSet",
            "java.util.LinkedHashSet",
            "java.util.TreeSet",
            "java.util.EnumSet",
            "java.util.ArrayDeque",
            "java.util.PriorityQueue",
            "java.util.concurrent.ConcurrentHashMap",
            "java.util.concurrent.ConcurrentSkipListMap",
            "java.util.concurrent.ConcurrentSkipListSet",
            "java.util.concurrent.ConcurrentLinkedQueue",
            "java.util.concurrent.ConcurrentLinkedDeque",
            "java.util.concurrent.CopyOnWriteArrayList",
            "java.util.concurrent.CopyOnWriteArraySet",
            "java.util.concurrent.atomic.AtomicBoolean",
            "java.util.concurrent.atomic.AtomicInteger",
            "java.util.concurrent.atomic.AtomicLong",
            "java.util.concurrent.atomic.AtomicReference",
            "java.lang.StringBuilder",
            "java.lang.StringBuffer");

    private static final Set<String> COLLECTION_INTERFACES = Set.of(
            "java.util.Collection",
            "java.util.List",
            "java.util.Set",
            "java.util.SortedSet",
            "java.util.NavigableSet",
            "java.util.Queue",
            "java.util.Deque",
            "java.util.Map",
            "java.util.SortedMap",
            "java.util.NavigableMap",
            "java.util.concurrent.ConcurrentMap");

    private static final String ASSERTIONS_DISABLED = "$assertionsDisabled";

    private CodeRules() {}

    /**
     * {@code code.forbidden-apis}: no use of a banned class, method, constructor or package.
     *
     * @param classes compiled test classes
     * @param apis banned APIs with their replacements
     * @return one violation per use
     */
    public static List<String> forbiddenApis(JavaClasses classes, List<ForbiddenApi> apis) {
        Set<String> violations = new LinkedHashSet<>();
        for (ForbiddenApi api : apis) {
            Target target = Target.of(api.api().strip());
            String advice = " - use " + api.use() + (blank(api.reason()) ? "" : " (" + api.reason() + ")");
            List<String> allowedIn = api.allowedIn() == null ? List.of() : api.allowedIn();
            for (JavaClass javaClass : classes) {
                if (SourceChecks.inAny(javaClass.getPackageName(), allowedIn) || target.owns(javaClass)) {
                    continue;
                }
                if (target.member() == null) {
                    for (Dependency dependency : javaClass.getDirectDependenciesFromSelf()) {
                        if (target.owns(dependency.getTargetClass())) {
                            violations.add(dependency.getDescription() + advice);
                        }
                    }
                } else {
                    for (JavaAccess<?> access : javaClass.getAccessesFromSelf()) {
                        if (access instanceof JavaCodeUnitAccess<?>
                                && access.getTarget().getName().equals(target.member())
                                && target.owns(access.getTargetOwner())) {
                            violations.add(access.getDescription() + advice);
                        }
                    }
                }
            }
        }
        return List.copyOf(violations);
    }

    /**
     * {@code code.naming}: a class whose name ends with a configured suffix lives in the configured package.
     *
     * @param classes compiled test classes
     * @param rules suffix to ArchUnit package pattern or layer name ({@code steps}, {@code domain}, {@code perf});
     *     {@code null} values are ignored
     * @param packages layer packages of the architecture section
     * @return one violation per misplaced class
     */
    public static List<String> naming(JavaClasses classes, Map<String, String> rules, Packages packages) {
        Set<String> violations = new TreeSet<>();
        for (Map.Entry<String, String> rule : rules.entrySet()) {
            if (rule.getValue() == null || rule.getValue().isBlank()) {
                continue;
            }
            String suffix = rule.getKey();
            String pattern = layer(rule.getValue().strip(), packages);
            PackageMatcher matcher = PackageMatcher.of(pattern);
            for (JavaClass javaClass : classes) {
                String name = javaClass.getSimpleName();
                if (javaClass.isAnonymousClass()
                        || name.length() <= suffix.length()
                        || !name.endsWith(suffix)
                        || matcher.matches(javaClass.getPackageName())) {
                    continue;
                }
                violations.add("Class <" + javaClass.getName() + "> is named *" + suffix
                        + " but does not reside in a package matching '" + pattern + "' in "
                        + javaClass.getSourceCodeLocation() + " - move or rename it (code.naming-rules)");
            }
        }
        return List.copyOf(violations);
    }

    /**
     * {@code code.no-test-order-dependency}: tests and scenarios run in any order and in parallel, so no ordered
     * tests and no static mutable state.
     *
     * @param classes compiled test classes
     * @return one violation per ordering annotation and per static mutable field
     */
    public static List<String> noTestOrderDependency(JavaClasses classes) {
        Set<String> violations = new TreeSet<>();
        for (JavaClass javaClass : classes) {
            for (String annotation : ORDER_ANNOTATIONS) {
                if (javaClass.isAnnotatedWith(annotation)) {
                    violations.add("Class <" + javaClass.getName() + "> is annotated with @"
                            + simpleName(annotation) + " in " + javaClass.getSourceCodeLocation()
                            + " - tests must not depend on their order");
                }
                for (JavaMember member : javaClass.getMembers()) {
                    if (member.isAnnotatedWith(annotation)) {
                        violations.add(member.getDescription() + " is annotated with @" + simpleName(annotation)
                                + " in " + javaClass.getSourceCodeLocation()
                                + " - tests must not depend on their order");
                    }
                }
            }
            Set<JavaClass> constructedStatically = javaClass
                    .getStaticInitializer()
                    .map(init -> init.getConstructorCallsFromSelf().stream()
                            .map(call -> call.getTargetOwner())
                            .collect(Collectors.toSet()))
                    .orElse(Set.of());
            for (JavaField field : javaClass.getFields()) {
                if (field.getModifiers().contains(JavaModifier.STATIC)
                        && field.getModifiers().contains(JavaModifier.FINAL)
                        && !field.getModifiers().contains(JavaModifier.SYNTHETIC)
                        && !field.getName().startsWith("$")
                        && mutable(field, constructedStatically)) {
                    violations.add(field.getDescription() + " is static mutable state in "
                            + javaClass.getSourceCodeLocation()
                            + " - it leaks between tests; use scenario-scoped or immutable values");
                }
            }
        }
        return List.copyOf(violations);
    }

    /**
     * {@code code.assertions-library}: one assertion library: no {@code assert} keyword, no call to a banned
     * assertion class, and no call to an assertion class banned in step definitions from a step definition. By
     * default the library is AssertJ, and JUnit 4, TestNG and Hamcrest {@code assertThat} are banned; Hamcrest
     * matchers inside RestAssured stay allowed.
     *
     * @param classes compiled test classes
     * @param stepsPackage ArchUnit package pattern of the step definitions
     * @param library the project's assertion library, shown in violations
     * @param banned assertion classes ({@code pkg.Class}) or packages ({@code pkg..}) banned everywhere
     * @param bannedInSteps assertion classes or packages banned in step definitions
     * @return one violation per use
     */
    public static List<String> assertionsLibrary(
            JavaClasses classes, String stepsPackage, String library, List<String> banned, List<String> bannedInSteps) {
        List<Target> everywhere =
                banned.stream().map(String::strip).map(Target::of).toList();
        List<Target> inStepDefinitions =
                bannedInSteps.stream().map(String::strip).map(Target::of).toList();
        PackageMatcher steps = PackageMatcher.of(stepsPackage);
        Set<String> violations = new LinkedHashSet<>();
        for (JavaClass javaClass : classes) {
            boolean inSteps = steps.matches(javaClass.getPackageName());
            for (JavaFieldAccess access : javaClass.getFieldAccessesFromSelf()) {
                if (access.getTarget().getName().equals(ASSERTIONS_DISABLED)) {
                    violations.add(access.getOrigin().getDescription() + " uses the assert keyword in "
                            + access.getSourceCodeLocation()
                            + " - use " + library + " (assert statements are skipped without -ea)");
                }
            }
            for (JavaMethodCall call : javaClass.getMethodCallsFromSelf()) {
                JavaClass owner = call.getTargetOwner();
                if (everywhere.stream().anyMatch(t -> t.owns(owner))
                        || (inSteps && inStepDefinitions.stream().anyMatch(t -> t.owns(owner)))) {
                    violations.add(call.getDescription() + " - use " + library);
                }
            }
        }
        return List.copyOf(violations);
    }

    private static boolean mutable(JavaField field, Set<JavaClass> constructedStatically) {
        JavaClass type = field.getRawType();
        if (type.isArray() || MUTABLE_TYPES.contains(type.getName())) {
            return true;
        }
        return COLLECTION_INTERFACES.contains(type.getName())
                && constructedStatically.stream()
                        .anyMatch(c -> MUTABLE_TYPES.contains(c.getName()) && c.isAssignableTo(type.getName()));
    }

    private static String layer(String value, Packages packages) {
        return switch (value) {
            case "steps" -> packages.steps();
            case "domain" -> packages.domain();
            case "perf" -> packages.perf();
            default -> value;
        };
    }

    private static String simpleName(String className) {
        return className.substring(className.lastIndexOf('.') + 1);
    }

    private static boolean blank(String text) {
        return text == null || text.isBlank();
    }

    /** A parsed {@code api} entry: owner class or package, and optionally a member name. */
    private record Target(String owner, boolean isPackage, String member) {

        static Target of(String api) {
            if (api.endsWith("..")) {
                return new Target(api, true, null);
            }
            int hash = api.indexOf('#');
            if (hash < 0) {
                return new Target(api, false, null);
            }
            String member = api.substring(hash + 1);
            return new Target(api.substring(0, hash), false, member.equals("new") ? "<init>" : member);
        }

        boolean owns(JavaClass javaClass) {
            if (isPackage) {
                return PackageMatcher.of(owner).matches(javaClass.getPackageName());
            }
            JavaClass base = javaClass.isArray() ? javaClass.getBaseComponentType() : javaClass;
            return base.getName().equals(owner);
        }
    }
}
