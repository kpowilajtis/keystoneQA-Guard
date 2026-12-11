package eu.keystoneqa.guard.steps;

import io.cucumber.plugin.ConcurrentEventListener;
import io.cucumber.plugin.event.EventPublisher;
import io.cucumber.plugin.event.PickleStepTestStep;
import io.cucumber.plugin.event.Status;
import io.cucumber.plugin.event.TestRunFinished;
import io.cucumber.plugin.event.TestStepFinished;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Cucumber plugin used by {@link StepDefinitionCoverage}: writes one line per undefined or ambiguous step to a file
 * when the run finishes. Public only because Cucumber instantiates plugins by class name.
 */
public final class StepIssueCollector implements ConcurrentEventListener {

    private final Path output;
    private final List<String> issues = Collections.synchronizedList(new ArrayList<>());

    /**
     * Created by Cucumber from {@code --plugin eu.keystoneqa.guard.steps.StepIssueCollector:<file>}.
     *
     * @param output file the issues are written to, one per line
     */
    public StepIssueCollector(String output) {
        this.output = Path.of(output);
    }

    @Override
    public void setEventPublisher(EventPublisher publisher) {
        publisher.registerHandlerFor(TestStepFinished.class, this::onStepFinished);
        publisher.registerHandlerFor(TestRunFinished.class, event -> write());
    }

    private void onStepFinished(TestStepFinished event) {
        Status status = event.getResult().getStatus();
        if ((status == Status.UNDEFINED || status == Status.AMBIGUOUS)
                && event.getTestStep() instanceof PickleStepTestStep step) {
            String location =
                    step.getUri().getSchemeSpecificPart() + ":" + step.getStep().getLine();
            String issue = "%s Scenario '%s': %s step \"%s%s\""
                    .formatted(
                            location,
                            event.getTestCase().getName(),
                            status.name().toLowerCase(Locale.ROOT),
                            step.getStep().getKeyword(),
                            step.getStep().getText());
            if (status == Status.AMBIGUOUS && event.getResult().getError() != null) {
                issue += " - " + event.getResult().getError().getMessage().replaceAll("\\s*\\R\\s*", "; ");
            }
            issues.add(issue);
        }
    }

    private void write() {
        try {
            synchronized (issues) {
                Files.write(output, issues, StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write " + output, e);
        }
    }
}
