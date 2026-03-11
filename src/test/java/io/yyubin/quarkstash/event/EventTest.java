package io.yyubin.quarkstash.event;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EventTest {

    @Test
    void createsDefensiveCopiesForCollections() {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("message", "hello");
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("source", "http");
        List<String> tags = new ArrayList<>();
        tags.add("raw");

        Event event = new Event("evt-1", Instant.parse("2026-03-11T00:00:00Z"), fields, metadata, tags);

        fields.put("level", "info");
        metadata.put("pipelineId", "access-log");
        tags.add("parsed");

        assertEquals(Map.of("message", "hello"), event.fields());
        assertEquals(Map.of("source", "http"), event.metadata());
        assertEquals(List.of("raw"), event.tags());
        assertThrows(UnsupportedOperationException.class, () -> event.fields().put("x", "y"));
    }

    @Test
    void returnsUpdatedCopiesForConvenienceMethods() {
        Event event = new Event("evt-1", Instant.parse("2026-03-11T00:00:00Z"), Map.of("message", "hello"), Map.of(), List.of());

        Event withField = event.withField("level", "info");
        Event withMetadata = withField.withMetadata("source", "http");
        Event withTag = withMetadata.withTag("parsed");

        assertEquals(Map.of("message", "hello"), event.fields());
        assertEquals(Map.of("message", "hello", "level", "info"), withField.fields());
        assertEquals(Map.of("source", "http"), withMetadata.metadata());
        assertEquals(List.of("parsed"), withTag.tags());
        assertNotEquals(event, withTag);
    }

    @Test
    void rejectsBlankIdentifiers() {
        assertThrows(IllegalArgumentException.class, () -> new Event(" ", Instant.now(), Map.of(), Map.of(), List.of()));
    }
}
