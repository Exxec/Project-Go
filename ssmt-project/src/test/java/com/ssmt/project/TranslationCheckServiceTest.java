package com.ssmt.project;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ssmt.core.model.TranslationProvenance;
import com.ssmt.project.TranslationCheckService.Check;
import com.ssmt.project.TranslationCheckService.Finding;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TranslationCheckServiceTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String SHIPS = "data/hulls/ship_data.csv";
    private final TranslationCheckService service = new TranslationCheckService();
    @TempDir Path temporary;

    private static ProjectEntry unit(String key, String source, String translation) {
        return new ProjectEntry(Path.of(SHIPS), "csv:id=" + key + ":name", source, translation,
                TranslationProvenance.HUMAN_EDITED);
    }

    private static LocalizationProject mod(String id, ProjectEntry... entries) {
        return new LocalizationProject(1, id, id + ".tr", id, List.of(entries));
    }

    private static GlossaryDocument glossary(String... pairs) {
        List<GlossaryTerm> terms = new ArrayList<>();
        for (int index = 0; index < pairs.length; index += 2) {
            terms.add(new GlossaryTerm(pairs[index], pairs[index + 1], ""));
        }
        return new GlossaryDocument(1, "zh", "en", terms);
    }

    private List<Finding> found(List<LocalizationProject> now, List<LocalizationProject> before,
            GlossaryDocument shared) throws ProjectException {
        return service.check(now, before, shared, TranslationExceptions.none()).findings();
    }

    @Test void anUpdateNamesStaleLostAndReplacedTranslationsAndLeavesTheRestAlone() throws Exception {
        var before = mod("m", unit("edited", "旧舰", "Old Ship"), unit("lost", "护卫舰", "Frigate"),
                unit("kept", "巡洋舰", "Cruiser"), unit("reworded", "战列舰", "Battleship"),
                unit("redone", "旧炮", "Old Gun"), unit("gone", "删", "Gone"));
        var now = mod("m", unit("edited", "新舰", "Old Ship"), unit("lost", "护卫舰", ""),
                unit("kept", "巡洋舰", "Cruiser"), unit("reworded", "战列舰", "Capital"),
                unit("redone", "新炮", "New Gun"), unit("fresh", "新增", ""));

        assertThat(found(List.of(now), List.of(before), null)).extracting(Finding::check, Finding::key).containsExactly(
                org.assertj.core.groups.Tuple.tuple(Check.STALE, "csv:id=edited:name"),
                org.assertj.core.groups.Tuple.tuple(Check.TRANSLATION_LOST, "csv:id=lost:name"),
                org.assertj.core.groups.Tuple.tuple(Check.APPROVED_TEXT_CHANGED, "csv:id=reworded:name"));
    }

    @Test void lineEndingsAreNoChangeAndARenamedKeyStillFindsItsLostTranslation() throws Exception {
        var before = mod("m", unit("a", "一\r\n二", "One\r\nTwo"), unit("old", "移动", "Moved"));
        var now = mod("m", unit("a", "一\n二", "One\nTwo"), unit("new", "移动", ""));
        assertThat(found(List.of(now), List.of(before), null)).extracting(Finding::check)
                .containsExactly(Check.TRANSLATION_LOST);
    }

    @Test void aDraftMayBeReplacedWithoutAFinding() throws Exception {
        var draft = unit("a", "战列舰", "Battle ship").withTranslation("Battle ship", TranslationProvenance.AI_TRANSLATED);
        assertThat(found(List.of(mod("m", unit("a", "战列舰", "Battleship"))), List.of(mod("m", draft)), null)).isEmpty();
    }

    @Test void aJsonTextIsFollowedByItsPathWhenATextAboveItRenumbersIt() throws Exception {
        var before = jsonMod(List.of(List.of("1", "title", "旧标题", "Old Title")));
        var now = jsonMod(List.of(List.of("1", "intro", "简介", "Intro"), List.of("2", "title", "新标题", "Old Title")));
        assertThat(found(List.of(now), List.of(before), null)).singleElement().satisfies(finding -> {
            assertThat(finding.check()).isEqualTo(Check.STALE);
            assertThat(finding.key()).isEqualTo("bf:json:data/a.json@2");
        });
    }

    private static LocalizationProject jsonMod(List<List<String>> texts) throws Exception {
        ObjectNode document = (ObjectNode) JSON.readTree("{\"schema_version\":1,\"mode\":\"TRANSLATION_EXPORT\","
                + "\"mod_id\":\"j\",\"source_language\":\"zh\",\"target_language\":\"en\",\"instructions\":\"x\","
                + "\"file_hashes\":{\"data/a.json\":\"" + "a".repeat(64) + "\"},\"unreadable\":[],\"glossary\":{},"
                + "\"entries\":[]}");
        List<ProjectEntry> entries = new ArrayList<>();
        for (List<String> text : texts) {
            String id = "json:data/a.json@" + text.get(0);
            ObjectNode node = ((ArrayNode) document.path("entries")).addObject();
            node.put("id", id).put("file", "data/a.json").put("kind", "json").put("source", text.get(2))
                    .put("translation", text.get(3)).put("role", "TEXT");
            node.putObject("context").putArray("path").add(text.get(1));
            entries.add(new ProjectEntry(Path.of("data/a.json"), "bf:" + id, text.get(2), text.get(3),
                    TranslationProvenance.HUMAN_EDITED));
        }
        return new LocalizationProject(1, "j", "j.tr", "J", entries, document);
    }

    @Test void brokenPlaceholdersAreNamed() throws Exception {
        assertThat(found(List.of(mod("m", unit("a", "造成 %s 伤害", "Deals damage"), unit("b", "$name 到了", "$name is here"))),
                List.of(), null)).extracting(Finding::check).containsExactly(Check.BROKEN_PLACEHOLDER);
    }

    @Test void aChangedOptionIdIsBrokenAlsoWhenItIsTheOnlyOption() throws Exception {
        for (String target : List.of("zgr_ask:Ask|na_go:Leave", "na_go:Leave|na_ask:Ask", "na_ask:Ask")) {
            assertThat(options("na_ask:问|na_go:走", target)).as(target).contains(Check.BROKEN_PLACEHOLDER);
        }
        assertThat(options("na_ask:问|na_go:走", "na_ask:Ask: now?|na_go:Leave")).isEmpty();
        assertThat(options("na_ask:问", "ask:Ask")).containsExactly(Check.BROKEN_PLACEHOLDER);
        assertThat(options("0:na_ask:问\r\n1:na_go:走", "0:na_ask:Ask\n1:na_go:Leave")).isEmpty();
    }

    private List<Check> options(String source, String target) throws ProjectException {
        var entry = new ProjectEntry(Path.of("data/campaign/rules.csv"), "csv:id=a:options", source, target);
        return found(List.of(mod("m", entry)), List.of(), null).stream().map(Finding::check).toList();
    }

    @Test void windowsLineEndingsAndCapitalsAreNoFindings() throws Exception {
        assertThat(found(List.of(mod("m", unit("a", "一\r\n二", "One\nTwo"), unit("b", "中", "Medium"),
                unit("c", "中", "MEDIUM"))), List.of(), null)).isEmpty();
        assertThat(found(List.of(mod("m", unit("a", "一\r\n二", "One Two"))), List.of(), null)).hasSize(1);
    }

    @Test void twoModsAreHeldToOneGlossaryAndALongerTermCoversTheShorterOneInsideIt() throws Exception {
        var shared = glossary("星舰", "starship", "星舰坞", "Drydock");
        var findings = found(List.of(mod("a", unit("1", "星舰坞", "drydock")), mod("b", unit("1", "大星舰", "Big Ship"))),
                List.of(), shared);
        assertThat(findings).singleElement().satisfies(finding -> {
            assertThat(finding.check()).isEqualTo(Check.GLOSSARY_TERM);
            assertThat(finding.mod()).isEqualTo("b");
        });
    }

    @Test void aModsOwnWordForASharedTermIsNamedOnceAndThenUsed() throws Exception {
        var project = jsonMod(List.of(List.of("1", "x", "帝国", "Imperium"), List.of("2", "y", "帝国军", "Imperium Army")));
        ObjectNode document = project.methodDocument();
        ((ObjectNode) document.path("glossary")).put("帝国", "Imperium");
        var own = new LocalizationProject(1, "j", "j.tr", "J", project.entries(), document);
        assertThat(found(List.of(own), List.of(), glossary("帝国", "Empire"))).extracting(Finding::check)
                .containsExactly(Check.GLOSSARY_OVERRIDE);
    }

    @Test void theSameTextWordedDifferentlyInTwoModsIsNamedAtTheRarerWording() throws Exception {
        var findings = found(List.of(mod("a", unit("1", "霸主", "Hegemony"), unit("2", "霸主", "Hegemony")),
                mod("b", unit("1", "霸主", "Overlord"))), List.of(), null);
        assertThat(findings).singleElement().satisfies(finding -> {
            assertThat(finding.check()).isEqualTo(Check.TERM_DIFFERS);
            assertThat(finding.mod()).isEqualTo("b");
            assertThat(finding.detail()).contains("'Hegemony' in a");
        });
        // Used equally often: the mod given first keeps its wording.
        assertThat(found(List.of(mod("b", unit("1", "霸主", "Overlord")), mod("a", unit("1", "霸主", "Hegemony"))),
                List.of(), null)).singleElement().extracting(Finding::mod).isEqualTo("a");
    }

    @Test void aShortFieldTakesTheGamesLongestTextAndAQuarterMore() throws Exception {
        String fits = "x".repeat(20);
        var result = service.check(List.of(mod("m", unit("a", "一", fits), unit("b", "二", fits + "x"),
                new ProjectEntry(Path.of("data/strings/descriptions.csv"), "csv:id=a:text1", "三", "x".repeat(500)))),
                List.of(), null, TranslationExceptions.none());
        assertThat(result.findings()).singleElement().satisfies(finding -> {
            assertThat(finding.check()).isEqualTo(Check.TOO_LONG);
            assertThat(finding.key()).isEqualTo("csv:id=b:name");
            assertThat(finding.detail()).contains("21 characters").contains("has 16");
        });
        assertThat(result.lengthJudged()).isEqualTo(2);
    }

    @Test void theLengthOfALineCountsAndAFolderAboveTheModDoesNotHideTheField() {
        UiLengthLimits limits = UiLengthLimits.shipped();
        assertThat(UiLengthLimits.longestLine("Resource\r\nStockpiles")).isEqualTo(10);
        assertThat(limits.longest("My Mod/data/hulls/Ship_Data.csv", "name")).isEqualTo(16);
        assertThat(limits.longest("data/hulls/ship_data.csv", "id")).isZero();
        assertThat(limits.longest("other_ship_data.csv", "name")).isZero();
    }

    private TranslationExceptions exceptions(String translation) throws Exception {
        Path file = Files.createTempFile(temporary, "exceptions", ".json");
        JSON.writeValue(file.toFile(), Map.of("schemaVersion", 1, "exceptions", List.of(Map.of("check", "TERM_DIFFERS",
                "mod", "b", "file", SHIPS, "key", "csv:id=1:name", "translation", translation, "reason",
                "the mod's own name"))));
        return TranslationExceptions.read(file);
    }

    @Test void aDocumentedExceptionHoldsForItsTextOnly() throws Exception {
        List<LocalizationProject> mods = List.of(mod("a", unit("1", "霸主", "Hegemony")),
                mod("b", unit("1", "霸主", "Overlord")));
        var kept = service.check(mods, List.of(), null, exceptions("Overlord"));
        assertThat(kept.findings()).isEmpty();
        assertThat(kept.excepted()).hasSize(1);
        assertThat(service.check(mods, List.of(), null, exceptions("Tyrant")).findings()).extracting(Finding::check)
                .containsExactly(Check.TERM_DIFFERS, Check.UNUSED_EXCEPTION);
    }

    @Test void anExceptionNeedsAReasonAndKnownFields() throws Exception {
        Path file = temporary.resolve("x.json");
        String start = "{\"schemaVersion\":1,\"exceptions\":[{\"check\":\"";
        String rest = "\",\"mod\":\"m\",\"file\":\"f\",\"key\":\"k\",\"translation\":\"t\",\"reason\":\"";
        for (String bad : List.of(start + "STALE" + rest + " \"}]}", start + "NO_SUCH" + rest + "why\"}]}",
                start + "STALE\"}]}", "{\"schemaVersion\":2,\"exceptions\":[]}", "{\"schemaVersion\":1}", "nonsense")) {
            Files.writeString(file, bad);
            assertThatThrownBy(() -> TranslationExceptions.read(file)).as(bad).isInstanceOf(ProjectException.class);
        }
    }

    @Test void whatCannotBeCheckedIsRefused() {
        var done = mod("m", unit("a", "一", "One"));
        assertThatThrownBy(() -> found(List.of(mod("m", unit("a", "一", ""))), List.of(), null))
                .hasMessageContaining("no translation");
        assertThatThrownBy(() -> found(List.of(done, done), List.of(), null)).hasMessageContaining("More than one");
        assertThatThrownBy(() -> found(List.of(done), List.of(mod("other", unit("a", "一", "One"))), null))
                .hasMessageContaining("belongs to none");
    }

    @Test void theSummarySaysWhereStaleTextsWereNotLookedFor() throws Exception {
        var now = mod("m", unit("a", "一", "One"));
        assertThat(TranslationCheckService.summary(service.check(List.of(now), List.of(), null,
                TranslationExceptions.none()))).contains("no previous version given");
        var both = service.check(List.of(now), List.of(now), null, TranslationExceptions.none());
        assertThat(TranslationCheckService.summary(both)).doesNotContain("no previous version given");
        assertThat(TranslationCheckService.toJson(both).path("counts").path("STALE").asInt(-1)).isZero();
    }
}
