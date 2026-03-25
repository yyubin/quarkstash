package io.yyubin.quarkstash.pipeline;

import io.smallrye.mutiny.Uni;

public interface PipelineRunner {

    PipelineDefinition definition();

    PipelineStatus status();

    Uni<Void> start();

    Uni<Void> stop();
}
