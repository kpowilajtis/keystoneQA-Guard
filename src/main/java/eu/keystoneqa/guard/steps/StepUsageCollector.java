package eu.keystoneqa.guard.steps;

import io.cucumber.plugin.ConcurrentEventListener;
import io.cucumber.plugin.event.EventPublisher;
import io.cucumber.plugin.event.PickleStepTestStep;
import io.cucumber.plugin.event.StepDefinedEvent;
import io.cucumber.plugin.event.TestRunFinished;
import io.cucumber.plugin.event.TestStepFinished;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cucumber plugin used by {@link StepDefinitionCoverage#analyse}: writes every step definition with its usage to a
 * file when the run finishes, one {@code used|unused <tab> location <tab> pattern} line each. Public only because
 * Cucumber instantiates plugins by class name.
 */
public final class StepUsageCollector implements ConcurrentEventListener {

    private final Path output;
    private final Map<String, String> definitions = new ConcurrentHashMap<>();
    private final Set<String> used = ConcurrentHashMap.newKeySet();

    /**
     * Created by Cucumber from {@code --plugin eu.keystoneqa.guard.steps.StepUsageCollector:<file>}.
     *
     * @param output file the definitions are written to
     */
    public StepUsageCollector(String output) {
        this.output = Path.of(output);
    }

    @Override
    public void setEventPublisher(EventPublisher publisher) {
        publisher.registerHandlerFor(
                StepDefinedEvent.class,
                event -> definitions.putIfAbsent(
                        event.getStepDefinition().getLocation(),
                        event.getStepDefinition().getPattern()));
        publisher.registerHandlerFor(TestStepFinished.class, event -> {
            if (event.getTestStep() instanceof PickleStepTestStep step && step.getCodeLocation() != null) {
                used.add(step.getCodeLocation());
            }
        });
        publisher.registerHandlerFor(TestRunFinished.class, event -> write());
    }

    private void write() {
        List<String> lines = new ArrayList<>();
        new TreeMap<>(definitions)
                .forEach((location, pattern) -> lines.add((used.contains(location) ? "used" : "unused") + "\t"
                        + location + "\t" + pattern.replaceAll("\\R", " ")));
        try {
            Files.write(output, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write " + output, e);
        }
    }
}
