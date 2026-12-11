package eu.keystoneqa.guard.steps;

import java.util.List;

/**
 * Result of one Cucumber dry-run: the coverage problems and the usage of every step definition. Free of Cucumber
 * types, so callers do not need Cucumber on their classpath to read it.
 *
 * @param issues undefined and ambiguous steps, one entry per offending Gherkin step
 * @param definitions every step definition Cucumber loaded from the glue, with its usage
 */
public record StepDryRun(List<String> issues, List<Definition> definitions) {

    /**
     * One step definition.
     *
     * @param location Cucumber's code location, for example
     *     {@code com.example.steps.LoginSteps.userLogsIn(java.lang.String)}
     * @param pattern step expression
     * @param used {@code true} when at least one Gherkin step matched it
     */
    public record Definition(String location, String pattern, boolean used) {

        /**
         * Returns the class that declares the step definition.
         *
         * @return fully qualified class name, from the location without the method
         */
        public String className() {
            int parameters = location.indexOf('(');
            String method = parameters < 0 ? location : location.substring(0, parameters);
            int dot = method.lastIndexOf('.');
            return dot < 0 ? method : method.substring(0, dot);
        }
    }
}
