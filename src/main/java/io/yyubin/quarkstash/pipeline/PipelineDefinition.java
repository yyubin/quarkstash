package io.yyubin.quarkstash.pipeline;

import io.yyubin.quarkstash.plugin.filter.FilterPlugin;
import io.yyubin.quarkstash.plugin.input.InputPlugin;
import io.yyubin.quarkstash.plugin.output.OutputPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record PipelineDefinition(
        String id,
        List<InputPlugin> inputs,
        List<FilterPlugin> filters,
        List<OutputPlugin> outputs
) {

    public PipelineDefinition {
        id = requireText(id, "id");
        inputs = List.copyOf(new ArrayList<>(Objects.requireNonNull(inputs, "inputs must not be null")));
        filters = List.copyOf(new ArrayList<>(Objects.requireNonNull(filters, "filters must not be null")));
        outputs = List.copyOf(new ArrayList<>(Objects.requireNonNull(outputs, "outputs must not be null")));

        if (inputs.isEmpty()) {
            throw new IllegalArgumentException("inputs must not be empty");
        }
        if (outputs.isEmpty()) {
            throw new IllegalArgumentException("outputs must not be empty");
        }
    }

    private static String requireText(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value;
    }
}
