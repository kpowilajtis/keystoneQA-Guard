/**
 * Adoption mechanics shared by all keystoneQA guards: what happens with the violations a check finds.
 *
 * <ul>
 *   <li>{@link eu.keystoneqa.guard.config.Severity Severity} per check ({@code fail | warn | off}) in
 *       {@code keystoneqa-guards.yml};
 *   <li>{@link eu.keystoneqa.guard.enforcement.Baseline Baseline}: generated list of existing violations that may
 *       only shrink (ratchet);
 *   <li>suppressions: reviewed exceptions with reason, ticket and expiry date, see
 *       {@link eu.keystoneqa.guard.config.SuppressionConfig SuppressionConfig};
 *   <li>{@link eu.keystoneqa.guard.enforcement.GuardReport GuardReport}: {@code target/keystoneqa-guards/report.html}, {@code report.md}
 *       and {@code report.sarif}, written by {@link eu.keystoneqa.guard.enforcement.HtmlReport HtmlReport} and
 *       {@link eu.keystoneqa.guard.enforcement.SarifReport SarifReport}.
 * </ul>
 *
 * <p>{@link eu.keystoneqa.guard.enforcement.GuardEnforcer GuardEnforcer} combines them as plain logic without I/O;
 * {@code eu.keystoneqa.guard.engine} wires it to the configuration, the baseline file and the report directory.
 */
package eu.keystoneqa.guard.enforcement;
