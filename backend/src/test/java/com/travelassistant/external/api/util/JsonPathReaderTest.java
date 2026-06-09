package com.travelassistant.external.api.util;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonPathReaderTest {
    @Test
    void readsNestedMapAndListPaths() {
        JsonPathReader reader = new JsonPathReader();
        Map<String, Object> response = Map.of(
                "geocodes", List.of(Map.of("location", "104.060000,30.670000")),
                "route", Map.of("paths", List.of(Map.of("distance", "2600", "duration", "2100")))
        );

        assertEquals("104.060000,30.670000", reader.readString(response, "geocodes[0].location").orElse(""));
        assertEquals("2600", reader.readString(response, "route.paths[0].distance").orElse(""));
        assertEquals("2100", reader.readString(response, "route.paths[0].duration").orElse(""));
    }

    @Test
    void returnsEmptyOptionalWhenPathCannotBeRead() {
        JsonPathReader reader = new JsonPathReader();

        assertTrue(reader.read(Map.of("route", Map.of("paths", List.of())), "route.paths[0].distance").isEmpty());
        assertTrue(reader.read(Map.of(), "missing.value").isEmpty());
        assertTrue(reader.read(Map.of("items", List.of("first")), "items[2]").isEmpty());
    }
}
