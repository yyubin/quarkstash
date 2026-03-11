package io.yyubin.quarkstash.pipeline;

import java.time.Instant;
import java.util.Objects;

public record PipelineStatus(
        String pipelineId,
        PipelineState state,
        Instant updatedAt,
        String reason
) {

    public PipelineStatus {
        pipelineId = requireText(pipelineId, "pipelineId");
        state = Objects.requireNonNull(state, "state must not be null");
        updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
    }

    public static PipelineStatus created(String pipelineId) {
        return new PipelineStatus(pipelineId, PipelineState.CREATED, Instant.now(), null);
    }

    public PipelineStatus transitionTo(PipelineState nextState, String nextReason) {
        return new PipelineStatus(pipelineId, nextState, Instant.now(), nextReason);
    }

    private static String requireText(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value;
    }
}
