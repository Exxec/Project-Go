package com.ssmt.cli;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ssmt.project.GlossaryDocument;
import com.ssmt.project.GlossaryInterchangeService;
import com.ssmt.project.LocalizationProject;
import com.ssmt.project.LocalizationProjectService;
import com.ssmt.project.ProjectException;
import com.ssmt.project.TranslationCheckService;
import com.ssmt.project.TranslationExceptions;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

/** Checks the translations of one or more mods against their earlier versions, a shared glossary and each other. */
@Command(name = "check-translations",
        description = "Find stale or lost translations, broken placeholders, inconsistent terms and texts too long for"
                + " their field, in one or more projects. Changes nothing. Ends with 0 when nothing was found, 1 when"
                + " something was, 2 when it could not check.")
final class CheckTranslationsCommand implements Callable<Integer> {
    private static final Logger LOG = LoggerFactory.getLogger(CheckTranslationsCommand.class);
    private static final int FOUND = 1;
    private static final int NOT_CHECKED = 2;

    @Parameters(arity = "1..*", description = "Project JSON of each mod (read only). Where two mods word a text"
            + " differently equally often, the first one given is taken as the usual wording.")
    private List<Path> projects;

    @Option(names = "--previous", description = "Project JSON of the previous version of one of the mods (repeatable,"
            + " read only).")
    private List<Path> previous = new ArrayList<>();

    @Option(names = "--glossary", description = "Glossary JSON shared by all the mods (read only).")
    private Path glossary;

    @Option(names = "--exceptions", description = "JSON with the differences to keep, each with a reason (read only).")
    private Path exceptions;

    @Option(names = "--report", required = true, description = "JSON report path; must not exist. It holds the texts"
            + " themselves.")
    private Path report;

    @Override
    public Integer call() {
        try {
            if (Files.exists(report)) {
                throw new IllegalArgumentException("Refusing to overwrite " + report);
            }
            GlossaryDocument shared = glossary == null ? null : new GlossaryInterchangeService().read(glossary);
            var decided = exceptions == null ? TranslationExceptions.none() : TranslationExceptions.read(exceptions);
            var result = new TranslationCheckService().check(read(projects), read(previous), shared, decided);
            new ObjectMapper().writerWithDefaultPrettyPrinter()
                    .writeValue(report.toFile(), TranslationCheckService.toJson(result));
            LOG.info(TranslationCheckService.summary(result));
            return result.findings().isEmpty() ? 0 : FOUND;
        } catch (ProjectException | IllegalArgumentException | IOException exception) {
            LOG.error(CliDiagnostics.explain("Translation check", exception));
            return NOT_CHECKED;
        }
    }

    private static List<LocalizationProject> read(List<Path> files) throws ProjectException {
        List<LocalizationProject> read = new ArrayList<>();
        for (Path file : files) {
            read.add(new LocalizationProjectService().read(file));
        }
        return read;
    }
}
