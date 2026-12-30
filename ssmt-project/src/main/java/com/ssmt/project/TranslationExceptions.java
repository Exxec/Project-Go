package com.ssmt.project;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Differences a person looked at and wants to keep. Each one names a single unit, the check, the translation it was
 * decided for and a reason: when the translation changes, the exception no longer holds.
 *
 * @param entries the decided exceptions, in file order
 */
public record TranslationExceptions(List<Entry> entries) {
    private static final long MAXIMUM_BYTES = 4L * 1024L * 1024L;
    private static final Set<String> FIELDS = Set.of("check", "mod", "file", "key", "translation", "reason");

    /** One exception; {@code translation} is the text the decision was made for. */
    public record Entry(TranslationCheckService.Check check, String mod, String file, String key, String translation,
            String reason) {
        boolean covers(TranslationCheckService.Finding finding) {
            return check == finding.check() && mod.equals(finding.mod()) && file.equals(finding.file())
                    && key.equals(finding.key()) && translation.equals(finding.translation());
        }
    }

    public TranslationExceptions {
        entries = List.copyOf(entries);
    }

    /** No exceptions. */
    public static TranslationExceptions none() {
        return new TranslationExceptions(List.of());
    }

    /**
     * Reads {@code {"schemaVersion": 1, "exceptions": [{check, mod, file, key, translation, reason}]}}.
     *
     * @param source exceptions file
     * @return the exceptions
     * @throws ProjectException when the file cannot be read, names an unknown check or field, or leaves out a reason
     */
    public static TranslationExceptions read(Path source) throws ProjectException {
        try {
            if (Files.size(source) > MAXIMUM_BYTES) {
                throw new ProjectException("Exceptions file exceeds the 4 MiB safety limit");
            }
            JsonNode root = new ObjectMapper().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .readTree(Files.readAllBytes(source));
            if (root.path("schemaVersion").asInt() != 1 || !root.path("exceptions").isArray()) {
                throw new ProjectException("Not a version 1 exceptions file: " + source);
            }
            List<Entry> entries = new ArrayList<>();
            for (JsonNode node : root.path("exceptions")) {
                entries.add(entry(node));
            }
            return new TranslationExceptions(entries);
        } catch (IOException | IllegalArgumentException exception) {
            throw new ProjectException("Could not read exceptions " + source + ": " + exception.getMessage(), exception);
        }
    }

    private static Entry entry(JsonNode node) {
        Set<String> names = new HashSet<>();
        node.fieldNames().forEachRemaining(names::add);
        if (!names.equals(FIELDS)) {
            throw new IllegalArgumentException("an exception needs exactly the fields " + FIELDS.stream().sorted().toList()
                    + ", found " + names.stream().sorted().toList());
        }
        for (String name : FIELDS) {
            if (!node.path(name).isTextual()) {
                throw new IllegalArgumentException("exception field '" + name + "' must be text");
            }
        }
        if (node.path("reason").asText().isBlank()) {
            throw new IllegalArgumentException("the exception for " + node.path("key").asText() + " gives no reason");
        }
        return new Entry(TranslationCheckService.Check.valueOf(node.path("check").asText()), node.path("mod").asText(),
                node.path("file").asText().replace('\\', '/'), node.path("key").asText(),
                node.path("translation").asText(), node.path("reason").asText());
    }
}
