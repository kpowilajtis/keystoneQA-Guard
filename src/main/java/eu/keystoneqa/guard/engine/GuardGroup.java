package eu.keystoneqa.guard.engine;

import java.util.List;

/**
 * Checks that share their preparation (feature files, imported classes), reported together like the tests of one
 * class.
 */
interface GuardGroup {

    /** One check of a group: the check id used in {@code keystoneqa-guards.yml}, and what it proves. */
    record Check(String id, String description) {}

    /**
     * Returns the unique id segment of the group.
     *
     * @return for example {@code features}
     */
    String id();

    /**
     * Returns the name shown in IDEs and reports.
     *
     * @return display name
     */
    String displayName();

    /**
     * Returns the checks of the group in execution order; fixed, so discovery does not read the project.
     *
     * @return checks
     */
    List<Check> checks();

    /**
     * Tells whether the project has anything this group checks, for example feature files. Called during discovery: a
     * group that does not apply contributes no tests, so an API-only project shows no feature checks at all. A
     * location the project configured explicitly always applies, so a wrong path fails instead of hiding the group.
     *
     * @return {@code true} to contribute the checks of the group
     */
    boolean applies();

    /**
     * Runs one check through {@link Enforcement}.
     *
     * @param checkId id of one of {@link #checks()}
     */
    void run(String checkId);
}
