package eu.keystoneqa.guard.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Keeps {@code keystoneqa-guards.schema.json} (editor autocomplete and validation) in sync with the configuration
 * records: every record component must be described in the schema and the schema must not offer keys keystoneqa-guard
 * rejects. Fix by editing the schema when a guard or setting is added.
 */
class GuardConfigSchemaTest {

    private static final PropertyNamingStrategies.KebabCaseStrategy KEBAB =
            new PropertyNamingStrategies.KebabCaseStrategy();

    /** Walks the schema and the records side by side, starting at the root. */
    @Test
    void schemaDescribesExactlyTheConfigurationModel() throws IOException {
        JsonNode schema;
        try (InputStream in =
                getClass().getClassLoader().getResourceAsStream("META-INF/keystoneqa/keystoneqa-guards.schema.json")) {
            assertThat(in).as("schema shipped in keystoneqa-guard").isNotNull();
            schema = new ObjectMapper().readTree(in);
        }

        assertMatches(schema, schema, GuardConfig.class, "<root>");
    }

    private static void assertMatches(JsonNode root, JsonNode node, Class<?> type, String path) {
        JsonNode object = resolve(root, node);
        assertThat(object.path("additionalProperties").isBoolean()
                        && !object.path("additionalProperties").asBoolean())
                .as("%s must forbid unknown keys (additionalProperties: false)", path)
                .isTrue();
        Map<String, RecordComponent> components = Arrays.stream(type.getRecordComponents())
                .collect(Collectors.toMap(c -> KEBAB.translate(c.getName()), c -> c));
        Set<String> schemaKeys = object.path("properties").properties().stream()
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
        assertThat(schemaKeys).as("schema keys at %s", path).isEqualTo(components.keySet());

        components.forEach((key, component) -> {
            JsonNode property = object.path("properties").path(key);
            assertThat(property.path("description").isTextual()
                            || resolve(root, property).has("description"))
                    .as("%s.%s needs a description (shown by the editor)", path, key)
                    .isTrue();
            Class<?> componentType = component.getType();
            if (componentType.isRecord()) {
                assertMatches(root, property, componentType, path + "." + key);
            } else if (Map.class.isAssignableFrom(componentType)) {
                Type valueType = ((ParameterizedType) component.getGenericType()).getActualTypeArguments()[1];
                if (valueType instanceof Class<?> valueClass && valueClass.isRecord()) {
                    assertMatches(root, property.path("additionalProperties"), valueClass, path + "." + key + ".*");
                }
            } else if (List.class.isAssignableFrom(componentType)) {
                Type elementType = ((ParameterizedType) component.getGenericType()).getActualTypeArguments()[0];
                if (elementType instanceof Class<?> elementClass && elementClass.isRecord()) {
                    assertMatches(root, property.path("items"), elementClass, path + "." + key + "[]");
                }
            } else if (componentType == Severity.class) {
                assertThat(resolve(root, property).path("enum").toString())
                        .as("%s.%s must offer the severities", path, key)
                        .isEqualTo("[\"fail\",\"warn\",\"off\"]");
            }
        });
    }

    private static JsonNode resolve(JsonNode root, JsonNode node) {
        if (node.has("$ref")) {
            return root.at(node.get("$ref").asText().substring(1));
        }
        return node;
    }
}
