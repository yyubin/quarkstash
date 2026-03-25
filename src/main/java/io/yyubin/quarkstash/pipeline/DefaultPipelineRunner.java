package io.yyubin.quarkstash.pipeline;

import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.subscription.Cancellable;
import io.yyubin.quarkstash.event.Event;
import io.yyubin.quarkstash.plugin.filter.FilterPlugin;
import io.yyubin.quarkstash.plugin.input.InputPlugin;
import io.yyubin.quarkstash.plugin.output.OutputPlugin;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;

public class DefaultPipelineRunner implements PipelineRunner {

    private final PipelineDefinition definition;
    private final AtomicReference<PipelineStatus> status;
    private final List<Cancellable> subscriptions;

    public DefaultPipelineRunner(PipelineDefinition definition) {
        this.definition = Objects.requireNonNull(definition, "definition must not be null");
        this.status = new AtomicReference<>(PipelineStatus.created(definition.id()));
        this.subscriptions = new CopyOnWriteArrayList<>();
    }

    @Override
    public PipelineDefinition definition() {
        return definition;
    }

    @Override
    public PipelineStatus status() {
        return status.get();
    }

    @Override
    public Uni<Void> start() {
        PipelineStatus current = status.get();
        if (current.state() == PipelineState.RUNNING || current.state() == PipelineState.STARTING) {
            return Uni.createFrom().voidItem();
        }

        transition(PipelineState.STARTING, null);

        List<Uni<Void>> executions = new ArrayList<>();
        for (InputPlugin input : definition.inputs()) {
            executions.add(subscribeInput(input));
        }

        transition(PipelineState.RUNNING, null);

        return Uni.join().all(executions).andFailFast()
                .replaceWithVoid()
                .invoke(() -> transition(PipelineState.STOPPED, null))
                .onFailure().invoke(failure -> transition(PipelineState.FAILED, failure.getMessage()));
    }

    @Override
    public Uni<Void> stop() {
        PipelineState currentState = status.get().state();
        if (currentState == PipelineState.STOPPED || currentState == PipelineState.FAILED) {
            return Uni.createFrom().voidItem();
        }

        transition(PipelineState.STOPPING, null);
        for (Cancellable subscription : subscriptions) {
            subscription.cancel();
        }
        subscriptions.clear();
        transition(PipelineState.STOPPED, "stopped manually");
        return Uni.createFrom().voidItem();
    }

    private Uni<Void> subscribeInput(InputPlugin input) {
        return Uni.createFrom().emitter(emitter -> {
            Cancellable subscription = input.stream()
                    .onItem().transformToUniAndConcatenate(this::processEvent)
                    .subscribe().with(
                            ignored -> {
                            },
                            failure -> emitter.fail(failure),
                            () -> emitter.complete(null)
                    );
            subscriptions.add(subscription);
        });
    }

    private Uni<Void> processEvent(Event event) {
        return Uni.createFrom().item(() -> applyFilters(event))
                .onFailure().transform(failure -> new PipelineProcessingException(
                        "Pipeline '%s' failed to process an event".formatted(definition.id()),
                        failure
                ))
                .onItem().transformToUni(filteredEvents -> Multi.createFrom().iterable(filteredEvents)
                        .onItem().transformToUniAndConcatenate(this::writeToOutputs)
                        .collect().asList()
                        .replaceWithVoid()
                );
    }

    private List<Event> applyFilters(Event event) {
        List<Event> currentEvents = List.of(event);
        for (FilterPlugin filter : definition.filters()) {
            List<Event> nextEvents = new ArrayList<>();
            for (Event currentEvent : currentEvents) {
                nextEvents.addAll(filter.apply(currentEvent));
            }
            currentEvents = List.copyOf(nextEvents);
            if (currentEvents.isEmpty()) {
                return currentEvents;
            }
        }
        return currentEvents;
    }

    private Uni<Void> writeToOutputs(Event event) {
        return Multi.createFrom().iterable(definition.outputs())
                .onItem().transformToUniAndConcatenate(output -> invokeOutput(output, event))
                .collect().asList()
                .replaceWithVoid();
    }

    private Uni<Void> invokeOutput(OutputPlugin output, Event event) {
        try {
            return output.write(event);
        } catch (RuntimeException e) {
            return Uni.createFrom().failure(new PipelineProcessingException(
                    "Pipeline '%s' failed in output '%s'".formatted(definition.id(), output.type()),
                    e
            ));
        }
    }

    private void transition(PipelineState nextState, String reason) {
        status.updateAndGet(current -> new PipelineStatus(
                current.pipelineId(),
                nextState,
                Instant.now(),
                reason
        ));
    }
}
