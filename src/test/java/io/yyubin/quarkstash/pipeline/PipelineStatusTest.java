package io.yyubin.quarkstash.pipeline;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PipelineStatusTest {

    @Test
    void createsInitialCreatedState() {
        PipelineStatus status = PipelineStatus.created("access-log");

        assertEquals("access-log", status.pipelineId());
        assertEquals(PipelineState.CREATED, status.state());
        assertEquals(null, status.reason());
    }

    @Test
    void transitionsToNewStateWithFreshTimestamp() {
        PipelineStatus status = PipelineStatus.created("access-log");

        PipelineStatus running = status.transitionTo(PipelineState.RUNNING, null);

        assertEquals(PipelineState.RUNNING, running.state());
        assertTrue(!running.updatedAt().isBefore(status.updatedAt()));
    }
}
