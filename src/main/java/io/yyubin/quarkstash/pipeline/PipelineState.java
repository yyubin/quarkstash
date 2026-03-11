package io.yyubin.quarkstash.pipeline;

public enum PipelineState {
    CREATED,
    STARTING,
    RUNNING,
    STOPPING,
    STOPPED,
    FAILED
}
