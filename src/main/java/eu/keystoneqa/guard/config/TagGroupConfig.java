package eu.keystoneqa.guard.config;

import java.util.List;

/**
 * One group of the tag taxonomy as written in {@code keystoneqa-guards.yml}; validated by
 * {@link eu.keystoneqa.guard.tags.TagTaxonomy}.
 *
 * @param description human-readable purpose, shown in violation messages; defaults to the group name
 * @param tags allowed literal tags, each starting with {@code @}
 * @param pattern Java regex for parameterised tags such as {@code @endpoint_<name>}; at least one of tags and pattern
 * @param appliesTo {@code feature}, {@code scenario} or {@code any} (default): where the tags may be placed and counted
 * @param min minimum number of tags of the group (default 0)
 * @param max maximum number of tags of the group (default unbounded)
 * @param requiredIf when set, {@code min} applies only to features or scenarios carrying one of these tags
 * @param allowedIf when set, tags of the group are allowed only on features or scenarios carrying one of these tags,
 *     for example endpoint tags only with {@code @api}
 */
public record TagGroupConfig(
        String description,
        List<String> tags,
        String pattern,
        String appliesTo,
        Integer min,
        Integer max,
        List<String> requiredIf,
        List<String> allowedIf) {}
