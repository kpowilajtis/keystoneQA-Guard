/**
 * Guards that every project with {@code keystoneqa-guard} on its test classpath runs automatically.
 *
 * <p>{@link eu.keystoneqa.guard.engine.KeystoneGuardEngine} is a JUnit Platform engine (id
 * {@code keystoneqa-guards}) registered through {@link java.util.ServiceLoader}: adding the dependency is enough for
 * Maven, Gradle and IDEs to run the guards next to the project's own tests, without any test class or build plugin
 * configuration:
 *
 * <ul>
 *   <li>feature guard: tag taxonomy, kebab-case feature paths, step definition coverage and hygiene;
 *   <li>Gherkin guard: declarative, well-formed feature files;
 *   <li>reference guard: features, folders, environment files, resources and simulations that fit together;
 *   <li>architecture guard: keystoneQA design rules on the project's compiled test code;
 *   <li>code guard: code conventions on the compiled test classes and the test sources.
 * </ul>
 *
 * <p>What they check is configured in {@code src/test/resources/keystoneqa-guards.yml}
 * ({@link eu.keystoneqa.guard.config.GuardConfig}). Where they look is configured with JUnit configuration
 * parameters ({@code junit-platform.properties} or {@code -D}), all optional:
 *
 * <ul>
 *   <li>{@code keystoneqa.guard.enabled} ({@code true}): {@code false} switches the guards off;
 *   <li>{@code keystoneqa.guard.config} ({@code keystoneqa-guards.yml}): classpath resource with the rules;
 *   <li>{@code keystoneqa.guard.project-dir} (Maven {@code basedir}, else the working directory): base of relative
 *       paths;
 *   <li>{@code keystoneqa.guard.features-dir} ({@code src/test/resources/features}): feature sources;
 *   <li>{@code keystoneqa.guard.features} ({@code classpath:features}): Cucumber location of the step dry-run;
 *   <li>{@code cucumber.glue}: glue packages, shared with the Cucumber engine;
 *   <li>{@code keystoneqa.guard.test-classes} ({@code target/test-classes}, in Gradle projects
 *       {@code build/classes/java/test}): classes checked by the architecture and code guards and the step checks;
 *   <li>{@code keystoneqa.guard.test-sources} ({@code src/test/java}): sources read by the source checks;
 *   <li>{@code keystoneqa.guard.test-resources} ({@code src/test/resources}): resources of the reference checks;
 *   <li>{@code keystoneqa.guard.environments-dir} ({@code src/test/resources/environments}): environment
 *       properties files;
 *   <li>{@code keystoneqa.guard.baseline} ({@code src/test/resources/keystoneqa-guards-baseline.yml}) and
 *       {@code keystoneqa.guard.baseline.update} ({@code false}): ratchet baseline;
 *   <li>{@code keystoneqa.guard.continue-on-failure} ({@code false}): {@code true} reports failing checks as skipped,
 *       so the build continues with the project's tests;
 *   <li>{@code keystoneqa.guard.report-dir} ({@code target/keystoneqa-guards}, in Gradle projects
 *       {@code build/keystoneqa-guards}): report directory.
 * </ul>
 *
 * <p>Every check has an id ({@code features.tag-taxonomy}, {@code architecture.no-thread-sleep}, ...) and goes through
 * {@link eu.keystoneqa.guard.enforcement}: severity {@code fail | warn | off}, expiring suppressions, the ratchet
 * baseline and the reports ({@code report.html}, {@code report.md}, {@code report.sarif}). A guard group is only
 * contributed when the project has something it checks: a project without feature files (API or performance only)
 * gets no feature or Gherkin checks, and needs no Cucumber; it gets the architecture and code guards, and the
 * reference guard when it has an environments directory.
 */
package eu.keystoneqa.guard.engine;
