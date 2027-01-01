# Project Go Auto: Drag-and-Drop Workflow

`Last updated: 2026-10-18 (unreadable inputs, optional AI provider, rule-based approval)`

`Project Go Auto.exe` is the advanced headless compatibility helper for scripts
and existing drag-to-executable habits. New desktop users can drop the same input
onto the main Project Go window. Drop one
Starsector mod ZIP on it and it either makes your personal translated copy or
creates one clear file for an AI translation pass. It never edits the archive
or an unpacked original mod.

The rebuilt native Windows launcher accepts CJK input command arguments using
the original Unicode Windows command line. Packaged folder and metadata-path
workflow tests verify exact output and unchanged sources. An actual Explorer
drag/drop still has a separate visual acceptance gate; see
[the P8 acceptance notes](docs/GUI_WORKFLOW_ENHANCEMENTS.md).

## First run

1. Open the development bundle's `Project Go Auto` folder.
2. Drag a mod ZIP onto `Project Go Auto.exe`. (An unpacked mod folder or its
   `mod_info.json` also works for development.)
3. Project Go keeps its project, extraction, state, and recovery files in its
   application-data folder. Beside the ZIP it creates only this handoff file:

```text
Original Mod Name - Translate to English.json
```

4. Give it to an online AI and ask it to follow the embedded instructions.
5. Save the returned complete JSON beside the ZIP. Any JSON filename works; this
   documented name remains the clearest choice:

```text
Original Mod Name - AI translation library.json
```

6. Drag the same ZIP onto `Project Go Auto.exe` again.

Project Go validates the response, imports it into the persistent translation
library, updates its internal project, and publishes one `<mod name> - English`
translated copy beside the ZIP when every nonblank source string has a
translation. The original ZIP remains the pristine source.

## Files you see

```text
Original Mod.zip
Original Mod Name - Translate to English.json
Original Mod Name - AI translation library.json
<mod name> - English\
```

The request and response are temporary handoff files. Project Go does not create
a visible project file, state file, extracted-archive folder, changes report, or
pristine-backup tree in the normal Auto flow.

Project Go-owned state lives under the operating system's application-data
location. On Windows this is:

```text
%LOCALAPPDATA%\Project Go\
  project-go-catalog.db
  projects\<project-name-and-source-hash>\
```

All automated projects look for and grow the same persistent SQLite **master
translation library**:

```text
%LOCALAPPDATA%\Project Go\project-go-catalog.db
```

This is a normal Project Go translation-memory database and can be selected from
the GUI or supplied to the CLI. Auto checks it first for safe exact matches;
each validated AI response is added to it, so later mods can reuse the growing
index. To use an already-established database as the master library, set
`SSMT_TRANSLATION_MEMORY` to its full path before starting `Project Go Auto.exe`.
The Java system property `-Dssmt.catalog=<path>` is also supported.

Auto can adopt a `project-go-catalog.db` found in its current internal workspace
when the master library does not yet exist. It does not search former sibling
`Project Go - ...` workspaces. To adopt one, open the mod in the main program or
use `ssmt-cli translation load MOD --adopt-legacy FILE`. Old folders are left
untouched.

No generated file is written inside the source mod. Move or copy only the
translated copy into Starsector's `mods` directory and disable the original mod
while using it. When the selected source is already a folder in `mods`, Auto
creates the translated copy beside it.

## What happens on every drop

1. Safely unpack a ZIP (when dropped) and find its one `mod_info.json`.
2. Create or open the saved project.
3. If the declared mod version changed, reconcile against the updated mod.
4. Check the master translation library, applying an exact entry only when the same source/language pair
   has one unambiguous translated value.
5. Find a new sibling JSON response by its embedded project identity and entry-set
   integrity (the documented name is checked first), then validate it and add it to both
   the project and the master SQLite library.
6. If the master library is missing or incomplete, export only the remaining nonblank
   strings in `<mod name> - Translate to English.json`; no copy is made yet.
7. Build one translated copy only when nothing remains.
8. Report `PATCH_UNCHANGED` when identical clone outputs already exist.

Conflicting exact catalog translations and fuzzy matches are ranked (same file, same field, neighbouring ids, similarity).
The leader of conflicting exact matches is applied, marked `POLICY_APPROVED`, only when its score passes the threshold, its
margin over the runner-up holds and every approval rule passes. A fuzzy match (different source text) is only proposed. Every
proposal with its score breakdown is written to `suggestions.json` in the project folder; whatever is not applied is left
untranslated for the AI/reviewer.

## Headless command-line use

The same executable accepts a ZIP, mod directory, or `mod_info.json`:

```powershell
& ".\Project Go Auto\Project Go Auto.exe" `
  "C:\Downloads\ExampleMod.zip"
```

For a development JVM launch:

```powershell
.\gradlew.bat :ssmt-auto:run --args='"C:\Games\Starsector\mods\ExampleMod\mod_info.json"'
```

## Files that cannot be read

If some input files cannot be read (for example bytes that are neither UTF-8 nor a supported legacy encoding), Auto stops with
`UNREADABLE_INPUTS_NEED_ACCEPTANCE` and lists them. Nothing is built. Run Auto with `--accept-unreadable` after the mod path to
translate the rest; the listed files are copied unchanged and stay untranslated.

## Optional: let Auto call your AI provider

Off by default. If a file `ai-provider.json` sits beside the master library (`{"type":"OLLAMA|OPENAI|GEMINI","baseUri":"...",
"model":"...","credentialEnvironmentVariable":"NAME_OF_ENV_VAR"}`; the variable holds the key, the file never does) Auto uses that
provider for the strings still untranslated instead of waiting for a response file. Nothing is sent until you run Auto with
`--confirm-ai-send`; without it Auto only reports which provider and how many strings. Strings go out in chunks of 20 with one
progress line per chunk and a checkpoint (`ai-checkpoint.jsonl` in the project folder), so a stopped run resumes where it
stopped. A result is used only when its placeholders and option ids survived and every approval rule passes (unit kind TEXT,
glossary terms used, no Chinese left, sensible length); it is then marked `POLICY_APPROVED`. Everything else stays untranslated
and is listed in `ai-review.json`; the normal response-file round trip then handles it.

## Safety and recovery

- Keep `%LOCALAPPDATA%\Project Go`; it contains the master library and internal
  automated projects.
- Back up the catalog using the normal `ssmt-cli tm backup` command.
- Auto and the normal desktop Import action both accept a response under any JSON
  filename. Auto ignores request files and unrelated JSON by checking embedded
  project identity, entry-set integrity, protected source text, and completed
  translations. If multiple new matching responses are present, keep only the one
  you intend to import or give it the documented response filename.
- If the library is absent or incomplete, Project Go writes a new request with
  only the remaining strings.
- Changed IDs, source strings, schema, or source-mod identity reject the whole
  response.
- P7 discovers text in tolerant CSV and JSON-like syntax without normalizing or
  repairing source bytes. Unsupported inputs are reported; extraction does not
  establish that the source is valid for the game.
- ZIP archives must contain exactly one `mod_info.json`. Entries that escape
  the workspace, archives with more than 10,000 entries, and archives that
  expand past 1 GB are rejected.
