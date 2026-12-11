/**
 * Configuration of the KeystoneQA guards: {@code keystoneqa-guards.yml} of a project, layered over the defaults shipped
 * in {@code META-INF/keystoneqa/guards-defaults.yml}.
 *
 * <p>Each guard owns one top-level section ({@code tags}, {@code features}, {@code steps}, {@code architecture}). A new
 * guard adds a section, a record in this package, its defaults and its part of
 * {@code META-INF/keystoneqa/keystoneqa-guards.schema.json}; {@code GuardConfigSchemaTest} keeps schema and records in
 * sync.
 */
package eu.keystoneqa.guard.config;
