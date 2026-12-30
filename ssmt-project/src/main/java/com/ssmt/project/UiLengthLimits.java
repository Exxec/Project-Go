package com.ssmt.project;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** The longest line the game itself ships in each short field ({@code ui-limits.json} says how it was measured). */
final class UiLengthLimits {
    private final Map<String, Integer> longest = new HashMap<>();
    private final double tolerance;

    private UiLengthLimits(JsonNode data) {
        tolerance = data.path("tolerance").asDouble();
        for (JsonNode field : data.path("fields")) {
            longest.put(id(field.path("file").asText(), field.path("column").asText()), field.path("longest").asInt());
        }
        if (tolerance < 1 || longest.isEmpty() || longest.values().stream().anyMatch(value -> value < 1)) {
            throw new IllegalArgumentException("ui-limits.json needs a tolerance of at least 1 and a length per field");
        }
    }

    static UiLengthLimits shipped() {
        try (InputStream input = UiLengthLimits.class.getResourceAsStream("/com/ssmt/project/ui-limits.json")) {
            if (input == null) {
                throw new IllegalStateException("Missing ui-limits.json");
            }
            return new UiLengthLimits(new ObjectMapper().readTree(input));
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read ui-limits.json", exception);
        }
    }

    /** The longest line the game ships in this field, or 0 when none was measured. */
    int longest(String file, String column) {
        String wanted = file.toLowerCase(Locale.ROOT);
        for (int start = 0; start >= 0; start = next(wanted, start)) {
            Integer value = longest.get(id(wanted.substring(start), column));
            if (value != null) {
                return value;
            }
        }
        return 0;
    }

    private static int next(String path, int start) {
        int slash = path.indexOf('/', start);
        return slash < 0 ? -1 : slash + 1;
    }

    int allowed(int measured) {
        return (int) Math.floor(measured * tolerance);
    }

    static int longestLine(String text) {
        return text.lines().mapToInt(line -> line.codePointCount(0, line.length())).max().orElse(0);
    }

    private static String id(String file, String column) {
        return file.toLowerCase(Locale.ROOT) + "\u0000" + column;
    }
}
