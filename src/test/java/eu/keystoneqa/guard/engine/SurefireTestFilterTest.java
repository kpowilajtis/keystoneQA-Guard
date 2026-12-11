package eu.keystoneqa.guard.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SurefireTestFilterTest {

    private static final String GUARD = "eu.keystoneqa.guard.engine.KeystoneFeatureGuard";

    @ParameterizedTest
    @ValueSource(
            strings = {
                "KeystoneFeatureGuard",
                "*Guard",
                "Keystone*",
                "KeystoneFeatureGuard#steps.coverage",
                "KeystoneFeatureGuard.java",
                "**/engine/Keystone??atureGuard",
                "eu.keystoneqa.guard.engine.KeystoneFeatureGuard",
                "eu/keystoneqa/**/KeystoneFeatureGuard",
                "OrderTest, KeystoneFeatureGuard",
                "%regex[.*Feature.*]",
                "!OrderTest"
            })
    void includes_the_guard(String pattern) {
        assertThat(filter(pattern).includes(GUARD)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"OrderTest", "*Test", "Order*#placesOrder", "KeystoneFeatureGuard*,!*Guard", "%regex[.*IT]"})
    void excludes_the_guard(String pattern) {
        assertThat(filter(pattern).includes(GUARD)).isFalse();
    }

    @Test
    void blank_is_no_filter() {
        assertThat(SurefireTestFilter.from(Optional.of(" "))).isEmpty();
        assertThat(SurefireTestFilter.from(Optional.empty())).isEmpty();
    }

    private static SurefireTestFilter filter(String pattern) {
        return SurefireTestFilter.from(Optional.of(pattern)).orElseThrow();
    }
}
