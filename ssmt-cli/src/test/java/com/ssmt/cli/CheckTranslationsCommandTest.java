package com.ssmt.cli;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ssmt.core.model.TranslationProvenance;
import com.ssmt.project.LocalizationProject;
import com.ssmt.project.LocalizationProjectService;
import com.ssmt.project.ProjectEntry;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

class CheckTranslationsCommandTest {
    @TempDir Path temporary;

    private Path project(String name, String mod, String source, String translation) throws Exception {
        Path file = temporary.resolve(name);
        new LocalizationProjectService().write(file, new LocalizationProject(1, mod, mod + ".tr", mod, List.of(
                new ProjectEntry(Path.of("data/strings/strings.json"), "/a", source, translation,
                        TranslationProvenance.HUMAN_EDITED))));
        return file;
    }

    private int run(Object... arguments) {
        String[] words = new String[arguments.length + 1];
        words[0] = "check-translations";
        for (int index = 0; index < arguments.length; index++) {
            words[index + 1] = arguments[index].toString();
        }
        return new CommandLine(new Main()).execute(words);
    }

    @Test void theExitCodeTellsCleanFromFoundFromNotChecked() throws Exception {
        Path old = project("old.json", "m", "旧", "Old");
        Path stale = project("new.json", "m", "新", "Old");
        Path other = project("other.json", "n", "别的", "Other");
        byte[] bytes = Files.readAllBytes(stale);

        assertThat(run(old, other, "--previous", old, "--report", temporary.resolve("clean.json"))).isZero();

        Path report = temporary.resolve("found.json");
        assertThat(run(stale, "--previous", old, "--report", report)).isEqualTo(1);
        var json = new ObjectMapper().readTree(report.toFile());
        assertThat(json.path("counts").path("STALE").asInt()).isEqualTo(1);
        assertThat(json.path("findings").path(0).path("key").asText()).isEqualTo("/a");
        assertThat(Files.readAllBytes(stale)).isEqualTo(bytes);

        assertThat(run(stale, "--previous", old, "--report", report)).as("a report is never overwritten").isEqualTo(2);
        assertThat(run(temporary.resolve("missing.json"), "--report", temporary.resolve("x.json"))).isEqualTo(2);
        assertThat(run(stale, "--previous", other, "--report", temporary.resolve("y.json"))).isEqualTo(2);
        assertThat(temporary.resolve("y.json")).doesNotExist();
    }
}
