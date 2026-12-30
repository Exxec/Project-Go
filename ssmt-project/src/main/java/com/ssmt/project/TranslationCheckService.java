package com.ssmt.project;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ssmt.core.model.TranslationProvenance;
import com.ssmt.validation.TranslationValidator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * Checks the translations of one or more mods at once: against the previous version of each mod, against a shared
 * glossary and against each other. Read-only: it changes no project and approves nothing.
 *
 * <p>A stale translation is one that was kept word for word although its source text changed. A translation that differs
 * from the approved one, or is gone, although its source did not change is reported too, so an update loses no work.
 */
public final class TranslationCheckService {
    /** What was found about one unit. */
    public enum Check {
        /** The source text changed since the previous version and the translation did not. */
        STALE,
        /** The source text is unchanged and was translated before; now the translation is missing. */
        TRANSLATION_LOST,
        /** The source text is unchanged, its translation was approved before, and it is another text now. */
        APPROVED_TEXT_CHANGED,
        /** Placeholders, tokens, markers, line breaks or dialogue option ids differ from the source. */
        BROKEN_PLACEHOLDER,
        /** An approved glossary term is in the source and its translation is not in the text. */
        GLOSSARY_TERM,
        /** The mod's own glossary translates a shared term differently. */
        GLOSSARY_OVERRIDE,
        /** The same source text is translated in more than one way, in one mod or across them. */
        TERM_DIFFERS,
        /** A short field holds a longer line than the game is known to show there. */
        TOO_LONG,
        /** A documented exception that no longer matches anything found. */
        UNUSED_EXCEPTION
    }

    /**
     * One finding.
     *
     * @param check what was found
     * @param mod source mod id
     * @param file source file, empty for a glossary finding
     * @param key stable key, or the glossary term
     * @param source source text
     * @param translation the translation it is about
     * @param detail explanation in plain words
     */
    public record Finding(Check check, String mod, String file, String key, String source, String translation,
            String detail) { }

    /**
     * Everything one run looked at.
     *
     * @param findings findings no exception covers
     * @param excepted findings a documented exception covers
     * @param translated translated units per mod
     * @param withoutPrevious mods that were given no previous version: nothing is known about stale translations there
     * @param lengthJudged translated units in a short field with a known longest text
     */
    public record Result(List<Finding> findings, List<Finding> excepted, Map<String, Integer> translated,
            List<String> withoutPrevious, int lengthJudged) {
        public Result {
            findings = List.copyOf(findings);
            excepted = List.copyOf(excepted);
            translated = java.util.Collections.unmodifiableMap(new TreeMap<>(translated));
            withoutPrevious = List.copyOf(withoutPrevious);
        }

        /** Findings of one kind that no exception covers. */
        public long count(Check check) {
            return findings.stream().filter(finding -> finding.check() == check).count();
        }
    }

    private record Unit(String mod, String file, String key, String column, String identity, String source,
            String translation, TranslationProvenance provenance) {
        boolean translated() {
            return !translation.isBlank();
        }

        boolean approved() {
            return translated() && (provenance == TranslationProvenance.HUMAN_EDITED
                    || provenance == TranslationProvenance.POLICY_APPROVED);
        }

        Finding finding(Check check, String detail) {
            return new Finding(check, mod, file, key, source, translation, detail);
        }
    }

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final int SHORTEST_TERM = 2;
    private static final Pattern OPTION = Pattern.compile("(?:^|[\\n|])\\s*((?:\\d+:)?\\$?[A-Za-z_][A-Za-z0-9_.]*)\\s*:");
    private final UiLengthLimits limits;

    /** Uses the measured limits shipped with the program. */
    public TranslationCheckService() {
        this(UiLengthLimits.shipped());
    }

    TranslationCheckService(UiLengthLimits limits) {
        this.limits = limits;
    }

    /**
     * Runs every check.
     *
     * @param projects one project per mod, in the order their wording is preferred in when they disagree
     * @param previous projects of earlier versions of the same mods, at most one per mod
     * @param shared glossary for all of them, or null
     * @param exceptions documented exceptions
     * @return findings in deterministic order
     * @throws ProjectException when a mod is given twice, a previous version belongs to none of the projects, or a
     *     project holds no translation at all, because nothing would have been checked
     */
    public Result check(List<LocalizationProject> projects, List<LocalizationProject> previous,
            GlossaryDocument shared, TranslationExceptions exceptions) throws ProjectException {
        Map<String, LocalizationProject> current = byMod(projects, "project");
        Map<String, LocalizationProject> before = byMod(previous, "previous project");
        for (String mod : before.keySet()) {
            if (!current.containsKey(mod)) {
                throw new ProjectException("The previous project of '" + mod + "' belongs to none of the given projects");
            }
        }
        List<Finding> all = new ArrayList<>();
        List<Unit> everything = new ArrayList<>();
        Map<String, Integer> translated = new TreeMap<>();
        Set<String> decidedTerms = new HashSet<>();
        if (shared != null) {
            shared.terms().forEach(term -> decidedTerms.add(term.source()));
        }
        int lengthJudged = 0;
        for (LocalizationProject project : current.values()) {
            List<Unit> units = units(project);
            List<Unit> done = units.stream().filter(Unit::translated).toList();
            if (done.isEmpty()) {
                throw new ProjectException("The project of '" + project.sourceModId() + "' holds no translation to check");
            }
            translated.put(project.sourceModId(), done.size());
            everything.addAll(done);
            if (before.containsKey(project.sourceModId())) {
                all.addAll(againstPrevious(units, units(before.get(project.sourceModId()))));
            }
            Map<String, String> glossary = glossary(project, shared, all);
            for (Unit unit : done) {
                protectedSyntax(unit, all);
                glossaryProblems(unit, glossary, all);
                int longest = limits.longest(unit.file(), unit.column());
                if (longest > 0) {
                    lengthJudged++;
                    tooLong(unit, longest, all);
                }
            }
        }
        all.addAll(differentWording(everything, decidedTerms));
        return sorted(all, exceptions, translated,
                current.keySet().stream().filter(mod -> !before.containsKey(mod)).toList(), lengthJudged);
    }

    private static Map<String, LocalizationProject> byMod(List<LocalizationProject> projects, String what)
            throws ProjectException {
        Map<String, LocalizationProject> result = new LinkedHashMap<>();
        for (LocalizationProject project : projects) {
            if (result.put(project.sourceModId(), project) != null) {
                throw new ProjectException("More than one " + what + " for mod '" + project.sourceModId() + "'");
            }
        }
        return result;
    }

    private static List<Finding> againstPrevious(List<Unit> units, List<Unit> previous) {
        Map<String, Unit> byIdentity = new HashMap<>();
        Map<String, String> translationOf = new HashMap<>();
        for (Unit unit : previous) {
            byIdentity.put(unit.identity(), unit);
            if (unit.translated()) {
                translationOf.putIfAbsent(comparable(unit.source()), unit.translation());
            }
        }
        List<Finding> findings = new ArrayList<>();
        for (Unit unit : units) {
            Unit old = byIdentity.get(unit.identity());
            boolean sameSource = old != null && comparable(old.source()).equals(comparable(unit.source()));
            if (!unit.translated()) {
                String known = sameSource && old.translated() ? old.translation()
                        : translationOf.get(comparable(unit.source()));
                if (known != null) {
                    findings.add(unit.finding(Check.TRANSLATION_LOST, "the previous version had: " + known));
                }
            } else if (old != null && !sameSource && old.translation().equals(unit.translation())) {
                findings.add(unit.finding(Check.STALE, "written for: " + old.source()));
            } else if (sameSource && old.approved()
                    && !comparable(old.translation()).equals(comparable(unit.translation()))) {
                findings.add(unit.finding(Check.APPROVED_TEXT_CHANGED, "approved before: " + old.translation()));
            }
        }
        return findings;
    }

    /** Line endings and outer blanks are no change of the text. */
    private static String comparable(String text) {
        return text.replace("\r\n", "\n").replace('\r', '\n').strip();
    }

    /** The shared terms, with the mod's own on top; where the two differ is a finding. */
    private static Map<String, String> glossary(LocalizationProject project, GlossaryDocument shared,
            List<Finding> findings) {
        Map<String, String> terms = new TreeMap<>(Comparator.comparingInt(String::length).reversed()
                .thenComparing(Comparator.naturalOrder()));
        if (shared != null) {
            shared.terms().forEach(term -> terms.put(term.source(), term.target()));
        }
        ObjectNode document = project.methodDocument();
        if (document != null) {
            document.path("glossary").fields().forEachRemaining(field -> {
                String own = field.getValue().asText();
                String common = terms.get(field.getKey());
                if (own.isBlank()) {
                    return;
                }
                if (common != null && !common.equalsIgnoreCase(own)) {
                    findings.add(new Finding(Check.GLOSSARY_OVERRIDE, project.sourceModId(), "", field.getKey(),
                            field.getKey(), own, "the shared glossary says: " + common));
                }
                terms.put(field.getKey(), own);
            });
        }
        terms.keySet().removeIf(term -> term.codePointCount(0, term.length()) < SHORTEST_TERM);
        return terms;
    }

    private static void protectedSyntax(Unit unit, List<Finding> findings) {
        String source = comparable(unit.source());
        String translation = comparable(unit.translation());
        new TranslationValidator().validate(source, translation).forEach(issue ->
                findings.add(unit.finding(Check.BROKEN_PLACEHOLDER, issue.message())));
        boolean options = unit.column().equals("options")
                ? optionIds(source).equals(optionIds(translation))
                : BridgeForgePlaceholders.optionsPreserved(source, translation);
        if (!options) {
            findings.add(unit.finding(Check.BROKEN_PLACEHOLDER, "dialogue option ids differ: source="
                    + optionIds(source) + ", target=" + optionIds(translation)));
        }
    }

    /** The ids of a dialogue's options, one per line or per {@code |}; one option alone counts too. */
    private static List<String> optionIds(String text) {
        return OPTION.matcher(text).results().map(match -> match.group(1)).toList();
    }

    /** Longest terms first: a term inside a longer one that is there is not asked for on its own. */
    private static void glossaryProblems(Unit unit, Map<String, String> glossary, List<Finding> findings) {
        String left = unit.source();
        String translation = unit.translation().toLowerCase(Locale.ROOT);
        for (var term : glossary.entrySet()) {
            if (!left.contains(term.getKey())) {
                continue;
            }
            left = left.replace(term.getKey(), "\u0000");
            if (!translation.contains(term.getValue().toLowerCase(Locale.ROOT))) {
                findings.add(unit.finding(Check.GLOSSARY_TERM,
                        "'" + term.getKey() + "' should read '" + term.getValue() + "'"));
            }
        }
    }

    private void tooLong(Unit unit, int longest, List<Finding> findings) {
        int length = UiLengthLimits.longestLine(unit.translation());
        int allowed = limits.allowed(longest);
        if (length > allowed) {
            findings.add(unit.finding(Check.TOO_LONG, "a line of " + length + " characters in '" + unit.column()
                    + "'; the longest the game ships there has " + longest + ", up to " + allowed + " is let through"));
        }
    }

    /**
     * Terms of the shared glossary are left out, the glossary check judges them. The wording used most often stands; when two are used equally often, the one that comes first.
     */
    private static List<Finding> differentWording(List<Unit> units, Set<String> decidedTerms) {
        Map<String, List<Unit>> bySource = new TreeMap<>();
        for (Unit unit : units) {
            if (!decidedTerms.contains(unit.source().strip())) {
                bySource.computeIfAbsent(comparable(unit.source()), ignored -> new ArrayList<>()).add(unit);
            }
        }
        List<Finding> findings = new ArrayList<>();
        for (List<Unit> same : bySource.values()) {
            Map<String, Integer> uses = new LinkedHashMap<>();
            same.forEach(unit -> uses.merge(wording(unit), 1, Integer::sum));
            if (uses.size() < 2) {
                continue;
            }
            int most = uses.values().stream().mapToInt(Integer::intValue).max().orElseThrow();
            String usual = uses.entrySet().stream().filter(use -> use.getValue() == most).findFirst().orElseThrow()
                    .getKey();
            Unit example = same.stream().filter(unit -> wording(unit).equals(usual)).findFirst()
                    .orElseThrow();
            for (Unit unit : same) {
                if (!wording(unit).equals(usual)) {
                    findings.add(unit.finding(Check.TERM_DIFFERS, "the same text reads '" + comparable(example.translation())
                            + "' in " + example.mod()
                            + " (" + example.file() + ", " + example.key() + ")"));
                }
            }
        }
        return findings;
    }

    /** Capital letters alone are no other wording. */
    private static String wording(Unit unit) {
        return comparable(unit.translation()).toLowerCase(Locale.ROOT);
    }

    private static Result sorted(List<Finding> all, TranslationExceptions exceptions, Map<String, Integer> translated,
            List<String> withoutPrevious, int lengthJudged) {
        List<Finding> open = new ArrayList<>();
        List<Finding> excepted = new ArrayList<>();
        Set<TranslationExceptions.Entry> used = new HashSet<>();
        for (Finding finding : all) {
            var matching = exceptions.entries().stream().filter(entry -> entry.covers(finding)).toList();
            used.addAll(matching);
            (matching.isEmpty() ? open : excepted).add(finding);
        }
        for (var entry : exceptions.entries()) {
            if (!used.contains(entry)) {
                open.add(new Finding(Check.UNUSED_EXCEPTION, entry.mod(), entry.file(), entry.key(), "",
                        entry.translation(), "nothing found matches the exception for " + entry.check() + ": "
                                + entry.reason()));
            }
        }
        Comparator<Finding> order = Comparator.comparing(Finding::check).thenComparing(Finding::mod)
                .thenComparing(Finding::file).thenComparing(Finding::key).thenComparing(Finding::detail);
        open.sort(order);
        excepted.sort(order);
        return new Result(open, excepted, translated, withoutPrevious, lengthJudged);
    }

    /** The units a player can see: identifiers are left out, they are not translated. */
    private static List<Unit> units(LocalizationProject project) {
        Map<String, JsonNode> facts = new HashMap<>();
        Map<String, Integer> paths = new HashMap<>();
        ObjectNode document = project.methodDocument();
        if (document != null) {
            for (JsonNode node : document.path("entries")) {
                facts.put("bf:" + node.path("id").asText(), node);
                paths.merge(jsonPath(node), 1, Integer::sum);
            }
        }
        List<Unit> units = new ArrayList<>();
        for (ProjectEntry entry : project.entries()) {
            JsonNode node = facts.get(entry.key());
            if (node != null && node.path("role").asText("TEXT").equals("IDENTIFIER")) {
                continue;
            }
            String file = entry.sourceFile().toString().replace('\\', '/');
            String path = node == null ? "" : jsonPath(node);
            // A JSON unit's id counts the file's texts, so one text added above renumbers the rest; its path does not move.
            String identity = path.isEmpty() || paths.get(path) > 1 ? file + "\u0000" + entry.key() : path;
            String column = node != null ? node.path("context").path("column").asText("")
                    : entry.key().substring(entry.key().lastIndexOf(':') + 1);
            units.add(new Unit(project.sourceModId(), file, entry.key(), column, identity, entry.originalText(),
                    entry.translatedText(), entry.provenance()));
        }
        return units;
    }

    private static String jsonPath(JsonNode node) {
        JsonNode path = node.path("context").path("path");
        return path.isArray() && !path.isEmpty()
                ? node.path("file").asText() + "\u0000" + node.path("kind").asText() + "\u0000" + path : "";
    }

    /**
     * Machine-readable report. It holds source and translated text: keep it with the project, not in a repository.
     *
     * @param result what the check found
     * @return report document
     */
    public static ObjectNode toJson(Result result) {
        ObjectNode root = JSON.createObjectNode();
        root.put("schema", "project-go-translation-check-1");
        root.set("translatedUnits", JSON.valueToTree(result.translated()));
        root.set("modsWithoutPreviousVersion", JSON.valueToTree(result.withoutPrevious()));
        root.put("lengthJudgedUnits", result.lengthJudged());
        ObjectNode counts = root.putObject("counts");
        for (Check check : Check.values()) {
            counts.put(check.name(), result.count(check));
        }
        root.set("findings", JSON.valueToTree(result.findings()));
        root.set("excepted", JSON.valueToTree(result.excepted()));
        return root;
    }

    /**
     * Short summary, counts only.
     *
     * @param result what the check found
     * @return plain text
     */
    public static String summary(Result result) {
        StringBuilder text = new StringBuilder("Translation check\n");
        result.translated().forEach((mod, count) -> text.append(String.format(Locale.ROOT,
                "  %s: %d translated text(s)%s%n", mod, count,
                result.withoutPrevious().contains(mod) ? "; no previous version given, stale ones not looked for" : "")));
        for (Check check : Check.values()) {
            text.append(String.format(Locale.ROOT, "  %-22s %d%n", check, result.count(check)));
        }
        text.append(String.format(Locale.ROOT, "  covered by an exception: %d; lengths judged: %d%n",
                result.excepted().size(), result.lengthJudged()));
        return text.toString();
    }
}
