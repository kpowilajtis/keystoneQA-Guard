package eu.keystoneqa.guard.config;

import java.util.Map;

/**
 * The {@code tags} section: the tag taxonomy every feature file must follow.
 *
 * @param unknownTags {@code fail} (default) or {@code ignore}: what to do with tags that belong to no group
 * @param groups tag groups in declaration order, keyed by group name
 */
public record TagsConfig(String unknownTags, Map<String, TagGroupConfig> groups) {}
