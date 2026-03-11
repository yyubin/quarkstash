package io.yyubin.quarkstash.event;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record Event(
        String id,
        Instant timestamp,
        Map<String, Object> fields,
        Map<String, Object> metadata,
        List<String> tags
) {

    public Event {
        id = requireText(id, "id");
        timestamp = Objects.requireNonNull(timestamp, "timestamp must not be null");
        fields = Map.copyOf(new LinkedHashMap<>(Objects.requireNonNull(fields, "fields must not be null")));
        metadata = Map.copyOf(new LinkedHashMap<>(Objects.requireNonNull(metadata, "metadata must not be null")));
        tags = List.copyOf(new ArrayList<>(Objects.requireNonNull(tags, "tags must not be null")));
    }

    public static Event create(Map<String, Object> fields) {
        return new Event(UUID.randomUUID().toString(), Instant.now(), fields, Map.of(), List.of());
    }

    public Event withField(String key, Object value) {
        LinkedHashMap<String, Object> updatedFields = new LinkedHashMap<>(fields);
        updatedFields.put(requireText(key, "key"), value);
        return new Event(id, timestamp, updatedFields, metadata, tags);
    }

    public Event withMetadata(String key, Object value) {
        LinkedHashMap<String, Object> updatedMetadata = new LinkedHashMap<>(metadata);
        updatedMetadata.put(requireText(key, "key"), value);
        return new Event(id, timestamp, fields, updatedMetadata, tags);
    }

    public Event withTag(String tag) {
        ArrayList<String> updatedTags = new ArrayList<>(tags);
        updatedTags.add(requireText(tag, "tag"));
        return new Event(id, timestamp, fields, metadata, updatedTags);
    }

    private static String requireText(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value;
    }
}
