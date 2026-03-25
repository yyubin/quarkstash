package io.yyubin.quarkstash.pipeline;

import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import io.yyubin.quarkstash.event.Event;
import io.yyubin.quarkstash.plugin.filter.FilterPlugin;
import io.yyubin.quarkstash.plugin.input.InputPlugin;
import io.yyubin.quarkstash.plugin.output.OutputPlugin;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DefaultPipelineRunnerTest {

    @Test
    void processesEventsThroughFiltersAndOutputs() {
        CollectingOutputPlugin output = new CollectingOutputPlugin("collector");
        PipelineDefinition definition = new PipelineDefinition(
                "access-log",
                List.of(new FixedInputPlugin("input", List.of(
                        event("evt-1", "hello"),
                        event("evt-2", "world")
                ))),
                List.of(
                        new AddFieldFilterPlugin("enrich", "source", "http"),
                        new DuplicateFilterPlugin("duplicate")
                ),
                List.of(output)
        );

        DefaultPipelineRunner runner = new DefaultPipelineRunner(definition);

        runner.start().await().indefinitely();

        assertEquals(PipelineState.STOPPED, runner.status().state());
        assertEquals(4, output.events().size());
        assertEquals("http", output.events().getFirst().fields().get("source"));
        assertEquals("hello-copy", output.events().get(1).fields().get("message"));
    }

    @Test
    void marksPipelineAsFailedWhenFilterThrows() {
        PipelineDefinition definition = new PipelineDefinition(
                "broken-pipeline",
                List.of(new FixedInputPlugin("input", List.of(event("evt-1", "hello")))),
                List.of(new FailingFilterPlugin("explode")),
                List.of(new CollectingOutputPlugin("collector"))
        );

        DefaultPipelineRunner runner = new DefaultPipelineRunner(definition);

        RuntimeException thrown = assertThrows(RuntimeException.class, () -> runner.start().await().indefinitely());

        assertInstanceOf(PipelineProcessingException.class, thrown);
        assertEquals(PipelineState.FAILED, runner.status().state());
    }

    @Test
    void validatesDefinitionRequiresInputAndOutput() {
        assertThrows(IllegalArgumentException.class, () -> new PipelineDefinition("x", List.of(), List.of(), List.of(new CollectingOutputPlugin("o"))));
        assertThrows(IllegalArgumentException.class, () -> new PipelineDefinition("x", List.of(new FixedInputPlugin("i", List.of())), List.of(), List.of()));
    }

    private static Event event(String id, String message) {
        return new Event(id, Instant.parse("2026-03-11T00:00:00Z"), Map.of("message", message), Map.of(), List.of());
    }

    private record FixedInputPlugin(String type, List<Event> events) implements InputPlugin {
        @Override
        public Multi<Event> stream() {
            return Multi.createFrom().iterable(events);
        }
    }

    private record AddFieldFilterPlugin(String type, String key, Object value) implements FilterPlugin {
        @Override
        public List<Event> apply(Event event) {
            return List.of(event.withField(key, value));
        }
    }

    private record DuplicateFilterPlugin(String type) implements FilterPlugin {
        @Override
        public List<Event> apply(Event event) {
            return List.of(
                    event,
                    event.withField("message", event.fields().get("message") + "-copy")
            );
        }
    }

    private record FailingFilterPlugin(String type) implements FilterPlugin {
        @Override
        public List<Event> apply(Event event) {
            throw new IllegalStateException("boom");
        }
    }

    private static final class CollectingOutputPlugin implements OutputPlugin {
        private final String type;
        private final List<Event> events = new CopyOnWriteArrayList<>();

        private CollectingOutputPlugin(String type) {
            this.type = type;
        }

        @Override
        public String type() {
            return type;
        }

        @Override
        public Uni<Void> write(Event event) {
            events.add(event);
            return Uni.createFrom().voidItem();
        }

        List<Event> events() {
            return events;
        }
    }
}
