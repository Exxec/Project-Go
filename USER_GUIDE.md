# Project Go Personal-Use Guide

`Last updated: 2027-01-01 (finished features, button names and command list)`

## What this build is

Project Go is an offline-first Starsector localization tool. The Windows
development bundle is self-contained: it includes the application and its Java
runtime, so testers do not need to install Java. It is a development-testing
build, not a signed installer.

Project Go reads source mods and makes one translated copy for your own game.
It must never edit the source mod. P7 discovers text in tolerant CSV and JSON-like
syntax without normalizing or repairing source bytes. Unsupported inputs are
reported; extraction does not establish that the source is valid for the game.

## Start the Windows program

1. Extract the development ZIP to a writable folder.
2. Open the `Project Go` folder.
3. Run `Project Go.exe`.
4. Read the personal-use reminder. Generated copies are for your own game and
   should not be shared.

Windows SmartScreen may warn because the development build is unsigned. Verify
the ZIP against its adjacent `.sha256` file before testing.

The normal workflow has three stages: **Choose Mod**, **Translate Text**, and
**Install Copy**.
It shows one primary next action instead of asking you to manage project files.
Project state, history, reports, recovery data, and translation memory remain in
Project Go-owned storage outside the source mod. The desktop workspace currently
defaults to `%LOCALAPPDATA%\Project Go\workspaces`; Auto projects and the shared
catalog use the same application-data parent. Custom internal locations remain
available for advanced use.

When reusing an unpacked ZIP cache, Project Go verifies its files against the selected archive. If cached files have
changed, it stops and preserves them for review rather than treating them as the original ZIP.

The normal workflow creates only one visible result:

```text
<chosen destination>\<mod name> - English\
```

Your selected ZIP or mod directory remains the pristine original. Project Go
uses temporary rollback data while replacing an existing translated copy and
removes that data after success. It does not publish a second permanent source
backup or `Project Go Changes.csv` in the normal output.

The SQLite translation-memory pool remains separate. The GUI and Project Go Auto
share `%LOCALAPPDATA%\Project Go\project-go-catalog.db` as their master translation
library by default. Auto checks it first, then adds validated AI results so it
becomes a reusable index across mods. It is created automatically, reused after
restart, and never stored inside a source mod.
Opening another database makes that catalog the remembered GUI default.
Portable projects and custom locations remain available under Advanced.

## Withdrawing automatic approvals

Open **Review Changes** and choose **Revoke automatic approvals** to withdraw the rule approvals in this project.
Your wording and other approvals are kept. Installation waits for review, including after you close and reopen the mod.
Export a fresh translation file and return corrected entries to resolve the review; blank entries and drafts that fail
the approval rules do not approve the retained wording.

## Files that cannot be read

When some of the mod's files cannot be read, the program still opens the mod and translates the rest. The status area lists each
file with its error under "PARTIAL", and a checkbox asks you to accept that those files stay untranslated; installing is
disabled until you tick it. After installing, "Output quality" shows the remaining Chinese text with a reason per item
(`UNSUPPORTED_TYPE`, `UNREADABLE`, `PROTECTED_IDENTIFIER`, `UNTRANSLATED`, `REJECTED`). On the command line use `project create --accept-unreadable`
and `translate check --accept-unreadable --json report.json`; `translate restore <mod> [timestamp]` returns an in-place
translated working copy to its pre-apply snapshot.

**Comment rows in tables:** a CSV row whose line starts with `#` is a comment: the game ignores it, and so does the
program. It is neither translated nor written to. A row whose first cell is quoted (`"#Light Mortar",...`) or starts with
a space is a row the game reads. It is translated like any other, and it can fail like any other: a duplicate id, or a
blank id with text, makes the table unreadable. This follows the game's loader (BridgeForge RC8_BEHAVIOUR RC8-47).
Before 2026-11-22 such rows were skipped, so a project made earlier from a mod that has them can show them as new
strings.

## Unit roles, linked groups and approval by rules

Every extracted text unit has a role, set by data rules
(`ssmt-project/src/main/resources/com/ssmt/project/unit-roles.json`), not by hand:
`TEXT` is shown to the player and can be translated; `IDENTIFIER` (ids, tags,
lookup keys, strings passed to settings or memory lookups in class files) is never
translated; `LINKED` units share a key with other units and are translated together
or not at all; `UNKNOWN` is not yet classified. Applying refuses a translation of an
`IDENTIFIER`.

Drafts that come back from an AI are approved per unit by rules (`PolicyApproval`):
only `TEXT` units, only when every validator and the glossary, no-Chinese-left and
length checks pass. Those entries carry the provenance `POLICY_APPROVED`, rank like
AI drafts in the translation memory (never as human-approved entries) and can be
returned to drafts. The normal workflow's Import and Auto use this; the advanced
**Import AI Response** keeps its explicit yes/no choice below.

Approved glossary terms come from your own approvals (per mod `glossary.json` in the
workspace and a global `global-glossary.json`), from names the mod itself spells in
English in a parallel CSV row, and from library units with exactly one human-approved
translation. Terms that disagree are proposed as conflicts; terms repeated three or
more times are only proposed. **Glossary terms...** in the normal workflow shows the
proposals for approval.

## Recommended first test

If you do not want to begin with a real mod, select **Try a Practice Project**.
Choose a writable parent folder; Project Go creates or resets
`ssmt-sample-project` there and opens a synthetic localization project. The
copy contains no proprietary Starsector or community-mod content.

1. In **Translate a Mod**, drop a ZIP, mod folder, or `mod_info.json` onto the
   large drop area. File and folder pickers remain under the primary and
   **Other actions** controls.
2. If saved translations are already complete, Project Go advances directly to
   **Install**. Otherwise select **Create Translation File**.
3. Give that JSON to the translator and drop the returned JSON onto the same
   area. The response filename does not matter; a file picker remains available.
4. Project Go validates the entire response before saving anything. If entries
   remain unfinished, it returns to the translation step.
5. Open **Review Changes** when pending source changes or validation findings
   block installation. Viewing findings does not resolve them; import corrected
   translations before continuing.
6. Select **Install English Copy**, choose the destination parent on the first
   install, and use the one generated `<mod name> - English` folder.
   A successful build remembers that validated parent for the next install. A
   missing, linked, or unwritable remembered folder is ignored safely.
7. Disable the original mod, enable only the translated copy, and launch
   Starsector. In-game behavior remains a separate manual validation gate.

After a successful install, use **Open Mod Folder** or **Translate Another Mod**.
The latter clears only the active screen; saved translation work remains internal.

Repeat installs use the remembered destination directly. **Other actions >
Install to a different destination** opens the chooser. **Review Changes**
shows stale source text, previous translations, missing entries and validation
findings; viewing it does not approve or change translations. Output quality
reports observed remaining CJK units and unreadable inputs. **Verify Installed
Copy** compares file bytes against the saved publication; **Test Instructions**
explains separate game checks. Operation stages and cooperative **Cancel** keep
pre-publication work responsive; publication itself finishes without interruption.

**Other actions > Export Diagnostics** exports status and only logs selected by
the user. **Advanced > Tools > Extractor Comparison** compares observed discovery
against a BridgeForge export. See [the P8 acceptance notes](docs/GUI_WORKFLOW_ENHANCEMENTS.md)
for evidence boundaries and the outstanding visual checks.

## Advanced project files and recovery

Normal **Settings** shows the remembered install parent, previews old disposable
cache/staging paths before enabling cleanup, and offers automatic restore only
when recovery is unambiguous. Ambiguous output/staging combinations are reported
for manual review and left unchanged. A first-ever install interrupted by a full
process crash may require the CLI or manual path selection because no successful
install parent has been remembered yet. The same cleanup contract is available to
the CLI, where the preview is sorted, saved
to `cleanup-preview.json`, and includes file counts, byte counts, and a SHA-256
tree identity. Cleanup consumes that saved preview, does not discover new
candidates, and stops if any approved candidate changed:

```powershell
ssmt-cli storage preview --older-than-days 30
ssmt-cli storage clean --older-than-days 30
```

Only old archive extraction caches and interrupted `.ssmt-stage` files under the
default application-owned root qualify. Saved projects, translation memory,
responses, source mods, and translated copies are never cleanup candidates.
Interrupted translated-copy publication has a
separate hash-bound recovery API; ambiguous old/new outputs require review.

The Advanced **Project Info** tab shows every active
location Project Go can identify: source mod, project document, translated clone,
pristine source backup,
translation-memory database, JSON/CSV schema catalogs, and recovery snapshot
directory. **Open Folder** is enabled only after that location exists.

For an Advanced portable project, autosave snapshots live in `.ssmt-recovery`
next to the project document—not inside the source mod. Advanced builds retain
the explicit pristine-backup and change-report behavior for maintainers. Never
enable the source and translated copies together.

## Advanced translation editor

| Control | Effect |
|---|---|
| Start New Translation | Extracts supported text into a new editable project. Source files remain untouched. |
| Start with JSON Settings | Also loads an explicit exact-path JSON schema. Use this only for mod-specific visible JSON fields. |
| Start with CSV Settings | Also loads an explicit exact-path/column CSV schema. Use this only for mod-specific unrecognized CSV columns. |
| Continue Saved Translation | Loads an existing versioned `.ssmt.json` project. Unsupported major versions are rejected. |
| Save | Atomically saves current translations. Recovery snapshots are stored outside source mods. |
| Preview My Copy | Performs every validation needed for a build without changing any mod files. It shows what will be translated and what will stay untouched. |
| Save Restore Point | Saves an explicit point you can safely return to before trying a large edit or AI import. |
| Undo to Restore Point | Restores the last explicit restore point. This replaces the open project document, so use it only when you want to discard later edits. |
| Refresh Project | Compares the project with an updated source mod and shows unchanged, changed, added, removed, and conflicted entries before replacement. |
| Refresh with Master Library | Adds translation-memory suggestions to refresh results. Suggestions are never applied automatically. |
| Open Master Library | Opens and integrity-checks an existing SQLite `.db`/`.sqlite` catalog and remembers it for later GUI sessions. |
| Compare / Merge Master Library | Compares another database with the active catalog before writing. Missing entries and strictly higher-confidence provenance can be merged; equal/lower-confidence disagreements remain reported conflicts. |
| Export for Online AI | Writes every project entry to an ID-keyed JSON document with source text, context, existing provenance, and strict output instructions. Ship CSV names and SHIP descriptions include shared context matched by exact ship ID, including across export parts. |
| Import AI Response | Validates a complete AI response, then imports reviewable drafts or explicitly bulk-approves every validated result. It can also update the patch name and translation memory. |
| Make My Personal Copy | Validates entries and transactionally creates a pristine source backup plus a translated copy for your own use. A failure restores prior outputs and does not modify the source. The copy includes `Project Go Changes.csv`, a simple record of every source file, key, status, and translation. |
| Search | Filters by source text, translated text, identity, or related displayed content. |
| Status filter | Shows all, untranslated, translated, or invalid entries. |
| Mark Reviewed | Marks every selected row reviewed. Multi-selection is supported. |
| Suggestion list | Shows exact/fuzzy translation-memory candidates for the selected entry. |
| Apply Suggestion | Copies the selected suggestion into the editable translation; it remains subject to validation and review. |

The first toolbar is the normal path. Use **More Actions** only when you need
catalog, AI, browser-review, or advanced project tools. Use **Selected Rows**
when you need to review, approve, reject, or inspect the rows you selected.

Shortcuts:

- `Ctrl+S`: save the open project.
- `Ctrl+F`: focus the search field.
- Standard table navigation and multi-selection keys are supported.

Protected placeholders, format tokens, escapes, and other syntax must remain
compatible with the source. Invalid translations are blocked from publication.
Ordinary numeric percentages such as `85%` and `1.5% of capacity` are treated
as prose, not as `printf` placeholders. Error details are selectable and can
be copied with `Ctrl+A`, then `Ctrl+C`.

## Bounded project translation

Use **Translate Blank Entries** to process only untranslated rows. Select
`LOCAL_ONLY`, `SMART_DEFAULT`, or `AI_ASSISTED`, choose Argos or
TranslateLocally as the preferred local provider, and set a bounded batch size.
The progress dialog can pause/resume or cancel safely between batches. Existing local drafts,
human edits, and author translations are preserved. Results remain drafts and
the status/log reports the backends actually used and unresolved work.

The AI Provider Settings tab stores provider type, endpoint, model, and only
the *name* of a credential environment variable—never the credential value.
Before a remote provider can receive routed text, SSMT displays a per-run
disclosure and requires confirmation. With no configured AI, routing stays
offline. Argos remains the preferred default; TranslateLocally uses
`Helsinki-NLP/opus-mt-zh-en` by default and can be selected explicitly.

The CLI equivalent is:

```text
ssmt-cli translate-project project.ssmt.json --source-language zh --target-language en --mode SMART_DEFAULT --preferred-local ARGOS --maximum-batch-size 32
```

Optional retained lineage is written beside the project as schema-v2 JSON.
Use `--discard-lineage` when unreviewed provider metadata should not persist.
Remote CLI providers additionally require `--allow-remote-ai`; API provider
type, endpoint, model, and credential environment-variable name must be
configured together.

## Manual browser AI review (no API key)

Select **Export Browser Review**, acknowledge the privacy notice, confirm the
languages, choose the maximum entries per part, and optionally enter approved
terminology. SSMT writes `PROMPT.txt`, `TRANSLATION_REQUEST.json`, and
`README.txt`. When more than one deterministic part is required, each
`part-NNN` folder contains those files and the root contains `manifest.json`.

Use **Open AI Website** to configure a provider name and HTTP(S) URL and launch
it in your default browser. ChatGPT, Claude, and Gemini names provide URL
presets. **Copy Prompt**, **Open Export Folder**, and **Reopen Last Export**
operate only on the local export. SSMT does not log in, upload, paste, click,
download, or read a website. You must deliberately send the content and save
the returned complete JSON yourself.

Use **Import Browser Response** for either a single request or one batch part.
Every expected entry must be present, nonblank, identity-stable, and valid.
Import is fail-closed and transactional. Browser-AI results are unapproved
drafts and fill only blank translations; existing local drafts, human edits,
and author localizations remain untouched. This workflow is independent of the
optional API-provider workflow below.

## External online-AI round trip

1. Open or create a project.
2. Select **Export for Online AI**. SSMT examines the loaded strings and
   suggests `zh`, `ja`, `ko`, `ru`, or `en` when confident; `und` means the
   source language is uncertain. Correct this advisory value if needed.
3. English (`en`) is suggested as the target. Change it only when you want a
   different target language. Set the batch size (default 250) to the maximum
   entries one AI response should contain. SSMT writes `<Mod Name> words.json`
   when the project fits in one file, or numbered sibling files
   (`<Mod Name> words1.json`, `<Mod Name> words2.json`, ...) when it doesn't —
   this keeps a single AI response from being silently truncated on a large mod.
4. Upload that JSON to the online AI of your choice without editing its IDs or
   source fields. Upload/translate each numbered file separately if the
   project was split.
5. Ask the AI to follow the embedded `instructions` field and return the
   complete JSON object only.
6. Save the returned JSON beside the project as
   `<Mod Name> words translated.json`.
7. Select **Import AI Response**. SSMT loads that expected file automatically;
   if it is absent, you can locate a response manually.
8. Choose whether the response should also be added to a translation
   memory database.
9. Choose **No** at the approval prompt to import reviewable drafts. Choose
   **Yes** only when deliberately approving every valid result. Approval is
   all-or-nothing: any protected-syntax or required line-break failure rejects
   the entire import before project or translation-memory state changes.

The response must preserve `schemaVersion`, `sourceModId`, every `id`, and
every `source` exactly. Unknown or duplicate IDs and modified source text cause
the entire import to fail. Blank translations are skipped. If
`translatedModName` is present, the patch name becomes:

```text
Translated Mod Name (Original Mod Name)
```

Importing as reviewable drafts remains the default. SSMT never sends the
document itself and never approves a response merely because it arrived.

Bulk approval is a separate explicit user decision; receiving a response never
approves it by itself. Approved entries become trusted human-approved
translations while provider/model, generation time, AI-refined state, and
review status remain in translation-memory lineage metadata.

The embedded prompt requests natural, polished Starsector English, consistent
terminology, use of IDs and context for ambiguous names, exact preservation of
schema/source/tokens/formatting/line breaks, and no invented lore or mechanics.

Existing translations populate the export's `translation` and `existingTranslation`
fields. Only new or untranslated entries have blank response slots. Starting again
at an existing project destination refreshes that saved project through the normal
refresh service instead of replacing its translations with fresh extraction. If that
project is open, current editor edits are included.

Mods can restrict bytecode translation to reviewed text with a
[bytecode allowlist](BYTECODE_ALLOWLIST.md). VoidTec r13 includes one; use an updated
SSMT build to enforce it.

## JSON Schema Editor

Custom schemas opt specific JSON files and pointers into extraction.

- **Add Pointer** adds an exact relative path and JSON pointer.
- **Save Schema** writes the versioned schema catalog.
- Broad wildcard extraction is intentionally unavailable.

Incorrect schemas can extract internal identifiers or omit visible text. Review
the mod structure and use the narrowest pointers possible.

## AI Provider Settings

Providers generate drafts only. Their output is never accepted automatically.

| Option | Effect |
|---|---|
| Ollama | Uses a configurable local HTTP endpoint and model. Normally requires no cloud credential. |
| Gemini | Uses the Gemini adapter and the named credential environment variable. |
| OpenAI | Uses the Responses API adapter and the named credential environment variable. |
| Endpoint | Provider base URL. Change only for the selected provider or a compatible gateway. |
| Model | Provider model identifier sent with requests. |
| Credential variable | Name of an environment variable containing the secret, not the secret itself. |
| Validate Settings | Checks configuration shape; it does not approve future AI output. |

## Fully Offline Translation Chain

The command-line build includes bundled adapters for
[Argos Translate](https://github.com/argosopentech/argos-translate) and
[TranslateLocally](https://github.com/XapaJIaMnu/translateLocally). Install
both tools and the desired language models separately; SSMT never downloads a
model. TranslateLocally also needs the installed model ID shown by
`translateLocally -l`.

Run one glossary-first draft like this (quote paths containing spaces):

```text
ssmt-cli offline-translate "你好，舰长" --source-language zh --target-language en --argos path/to/argos-translate --translate-locally path/to/translateLocally
```

Argos uses CPU by default. Add `--argos-device AUTO` to let Argos/CTranslate2
try supported acceleration, or `--argos-device CUDA` to request CUDA. `AUTO`
lazily attempts CUDA so SSMT can report the backend actually used. If GPU
initialization, execution, or memory allocation fails, SSMT retries once on
CPU, reports the reason, and uses CPU for later requests through that provider
instance. GPU failure alone never fails the translation job. SSMT does not
install or configure GPU drivers. TranslateLocally remains CPU-only and never
receives GPU settings.

Resource controls are also available:

```text
--maximum-worker-threads 1 --maximum-batch-size 32 --maximum-gpu-memory-mib 4096
```

Worker and batch values must be positive and are passed to Argos using its
documented CTranslate2 settings. The GPU-memory value is capability-aware:
Argos currently has no supported hard-cap control, so SSMT prints a warning and
does not claim to enforce it. Omit that option unless another provider later
advertises real support.

The current providers run sequentially as one-shot processes. This means two
large local models are not loaded simultaneously and each inactive model is
unloaded when its process exits. Cancelling the translation interrupts and
terminates an active provider process and is honored between provider stages.
`offline-translate` translates one item and never calls AI. `translate-project`
and **Translate Blank Entries** work in batches and can be cancelled between
them (see "Bounded project translation").

Pipeline safety is strict: machine drafts are never automatically accepted;
human edits cannot be replaced by lower-trust automation; source mods are never
written; protected placeholders/tokens and exact line-break sequences must
validate before approval; AI requires explicit provider configuration; CPU
always remains supported; and SSMT never downloads Argos or TranslateLocally
models implicitly. Exact duplicate requests reuse a bounded session draft, and
accepted exact translations stop at the glossary/TM unless you deliberately
request a revision.

The routing modes for project translation are deliberately simple:

- **Local Only:** trusted reuse, one selected local provider, then review.
- **Smart Default:** the same path, with AI only for entries whose observable
  routing signals justify it and only after explicit provider configuration.
- **AI Assisted:** permits routed refinement of long-form or complex entries,
  while preserving the same validation and review gates.

Routing scores are not translation-quality scores: `0–2` uses the local draft,
`3–4` calls AI only in AI Assisted, and `5+` calls it in Smart Default too. AI is
called only when you have configured it.

`offline-translate` checks for one unambiguous approved exact match. On a miss it
runs Argos.
High-confidence Argos output stops there; failed, difficult, uncertain, or
structurally unsafe output advances to an independent TranslateLocally
translation of the original source. Output identifies the selected provider,
confidence category, reasons, and says `review-required`. Repeat the command
with `--approve` only after reviewing the result; that explicit action saves it
to the glossary/translation memory as a human-approved entry. A future request
for the same source/language pair then stops at the glossary.

`translate-project` and **Translate Blank Entries** can go one step further: when
the mode and score allow it, the configured AI receives the local candidates with
the project's terminology, context, and style brief. Its answer is a draft too.
If no local provider works, those modes ask the configured AI directly.

When that final stage runs, its prompt is structured rather than conversational:

```text
Source:
[untouched source]

Local machine draft (Argos Translate or TranslateLocally):
[selected local draft]

Context:
[ship/system/file context, approved terms, style brief, escalation reasons]

Instruction:
Produce polished Starsector <target language>. Preserve mechanics, protected
syntax, line breaks, terminology, and creator intent. Correct the local draft
where needed. Do not invent lore or mechanics. Return only the translation.
```

Secrets must not be entered into project files or committed configuration.
Network providers send selected text to that provider; Ollama can remain local.

## Font coverage and translation progress

The Translation Editor toolbar shows a live "Translated X/Y (Z%)" summary as
you edit.

The Font Coverage tab lets you select a Starsector BMFont `.fnt` file (found
under `starsector-core/graphics/fonts/` in a Starsector installation, with the
currently active one named by `data/config/settings.json`'s `defaultFont`
key) and checks every translated entry's text against that font's actual
glyph coverage. It reports entries containing characters the font cannot
render — useful for catching incomplete or wrong-script translations before
they show up in-game as `???`. This is a warning only, never a build
failure, and it is not a substitute for extraction-schema coverage: a field
SSMT never extracted at all won't appear here, since it never became a
project entry.

## Translation execution and review

**Translate Blank Entries** works in bounded batches and writes a project-
adjacent checkpoint after each completed batch. **Resume Last Translation**
restores that checkpoint only when its source-mod identity and source-text
digest still match the open project; it never writes to the source mod.
Cancellation and pause/resume take effect between batches.

The review table can filter by status, text, and provenance. **Approve Draft**
promotes only valid, nonblank selected drafts to human-reviewed provenance;
**Reject Draft** clears selected drafts without touching accepted human or
author translations. **View Lineage** loads provider/model/version/generation
metadata on demand when the optional generation sidecar exists.

In Provider Settings, **Check Local Providers** performs a read-only setup
check. It neither starts a provider nor installs/downloads a model. **Inspect
Routing Evidence** reports conservative context clues for the selected entry;
these findings currently have zero routing weight and cannot enable AI.

**Check Glossary** opens the versioned data-only JSON format documented in
`GLOSSARY_FORMAT.md` and reports conflicts without applying changes. **Export
Translation Report** writes a deterministic CSV containing stable file/key
identity, status, provenance, source, and translation for author review.

## Translation memory

Translation memory stores reusable translations persistently in the selected
SQLite `.db` file. It survives application restarts and can grow across many
projects. Reimporting AI results for the same source/language/context updates
that catalog record; new identities are added transactionally. General CLI
JSON/CSV imports remain collision-strict. Exact matches are preferred and
fuzzy matches are advisory. Back up a database before migration or large
imports and run an integrity check after recovery.

The default shared catalog is:

```text
%LOCALAPPDATA%\Project Go\project-go-catalog.db
```

Use **Open Master Library** to switch to an existing catalog. Use
**Compare / Merge Master Library** to select an older or secondary database. SSMT
first reports additions, higher-confidence upgrades, identical entries, and
conflicts. It changes nothing until you approve. Conflicts are never
overwritten automatically.

For a short first-run walkthrough, see `BEGINNERS_GUIDE.md`.

## Command-line interface

The CLI distribution requires JDK 25 and is mainly intended for automation:

```text
ssmt-cli translation load MOD [--adopt-legacy OLD.ssmt.json | --start-fresh]
ssmt-cli translation legacy MOD
ssmt-cli translation export MOD REQUEST.json
ssmt-cli translation import MOD RESPONSE.json
ssmt-cli translation build MOD DESTINATION
ssmt-cli scan MODS_DIRECTORY
ssmt-cli extract MOD_DIRECTORY
ssmt-cli extract MOD_DIRECTORY --suggest-csv-schema DRAFT.json
ssmt-cli extract MOD_DIRECTORY --suggest-csv-schema DRAFT.json --merge-into SCHEMA
ssmt-cli validate "SOURCE TEXT" "TRANSLATED TEXT"
ssmt-cli project create SOURCE PROJECT --patch-id ID --patch-name NAME
ssmt-cli project create SOURCE PROJECT --patch-id ID --patch-name NAME --json-schema SCHEMA
ssmt-cli project create SOURCE PROJECT --patch-id ID --patch-name NAME --csv-schema SCHEMA
ssmt-cli project create SOURCE PROJECT --patch-id ID --patch-name NAME --accept-unreadable
ssmt-cli project refresh SOURCE PROJECT
ssmt-cli project refresh SOURCE PROJECT --apply
ssmt-cli project refresh SOURCE PROJECT --tm MEMORY --source-language en --target-language zh --minimum-score 0.8
ssmt-cli project build SOURCE PROJECT OUTPUT
ssmt-cli project check-fonts PROJECT FONT.fnt
ssmt-cli project coverage PROJECT
ssmt-cli project import-ai-response PROJECT RESPONSE.json
ssmt-cli project import-ai-response PROJECT RESPONSE.json --tm MEMORY --approve
ssmt-cli project import-ai-response PROJECT RESPONSE.json --tm MEMORY --approve-by-rules
ssmt-cli project carry-forward --from OLD_PROJECT --to NEW_PROJECT --out CARRIED_PROJECT [--report REPORT.json]
ssmt-cli offline-translate "SOURCE TEXT" --source-language zh --target-language en
ssmt-cli translate-project PROJECT [--mode SMART_DEFAULT]
ssmt-cli recover-drafts plan|export --packet DIRECTORY --workspace DIRECTORY
ssmt-cli recover-drafts import BATCH --packet DIRECTORY --workspace DIRECTORY
ssmt-cli recover-drafts status --workspace DIRECTORY
ssmt-cli string-diff OLD_ROOT NEW_ROOT --report REPORT.json [--pack PROJECT] [--glossary GLOSSARY.json]
ssmt-cli check-translations PROJECT... --report CHECK.json
ssmt-cli gene-strings GENE_OR_PROOF_FOLDER MOD_ROOT --out STRINGS.json
ssmt-cli gene-carry GENE_OR_PROOF_FOLDER GENE_STRINGS.json HOST_ROOT --report REPORT.json
ssmt-cli translate export MOD --out DOCUMENT.json
ssmt-cli translate import DOCUMENT.json [--out COPY.json]
ssmt-cli translate prefill MOD --document DOCUMENT.json --out FILLED.json [--record FILE] [--reference ENGLISH_MOD]
ssmt-cli translate compare MOD --reference BRIDGEFORGE_EXPORT.json --out COMPARISON.json
ssmt-cli translate apply MOD --document DOCUMENT.json --out TRANSLATED_MOD
ssmt-cli translate apply WORKING_COPY --document DOCUMENT.json --in-place
ssmt-cli translate check MOD [--accept-unreadable] [--json REPORT.json]
ssmt-cli translate restore MOD [TIMESTAMP]
ssmt-cli translate bytecode-audit MOD --out PROPOSAL.tsv [--json REPORT.json]
ssmt-cli translate glossary MOD --out PROPOSAL.json [--tm MEMORY] [--mod-glossary FILE] [--global-glossary FILE]
ssmt-cli translate glossary-approve GLOSSARY.json --term SOURCE=TARGET [--term ...]
ssmt-cli audit-candidate CANDIDATE.zip --manifest installed-copy.json --ledger LEDGER [--expect-id ID] [--expect-version V]
ssmt-cli assurance --candidate DIR --import-run RUN_RECORD.json --ledger-out LEDGER
ssmt-cli tm export DATABASE json OUTPUT
ssmt-cli tm export DATABASE csv OUTPUT
ssmt-cli tm import DATABASE json INPUT
ssmt-cli tm import DATABASE csv INPUT
ssmt-cli tm backup DATABASE BACKUP
ssmt-cli tm integrity DATABASE
ssmt-cli storage preview|clean [--older-than-days 30]
```

These check evidence for a finished copy or a release; `--template` prints an
empty record to fill in:

```text
ssmt-cli assess MOD_OR_ZIP [--json] [--coverage [--coverage-manifest FILE]]
ssmt-cli assurance LEDGER --candidate DIR
ssmt-cli assurance --template --candidate DIR
ssmt-cli build-evidence EVIDENCE.json|--template --candidate DIR
ssmt-cli runtime-evidence EVIDENCE.json|--template --candidate DIR
ssmt-cli attempt-feedback FEEDBACK.json|--template --candidate DIR
ssmt-cli finalize-evidence --candidate DIR --package ZIP --ledger LEDGER --feedback FEEDBACK.json --output REPORT.json
ssmt-cli release-chain --source-record FILE --archive FILE [--downloaded-asset FILE]
ssmt-cli review-inbox list
ssmt-cli review-inbox record --row N --status PASS|FAIL|NOT_TESTED [--note TEXT]
```

`ssmt-cli COMMAND --help` lists the options of most commands; the others print
theirs when run without arguments.

`recover-drafts plan|export|import|status` recovers missing review drafts in resumable batches keyed by unit id and
source digest; see `docs/NON_LIVE_ROADMAP_FOLLOWUP.md`.

`project refresh` is a dry run unless `--apply` is supplied. `--minimum-score`
controls which fuzzy TM candidates are shown; it never enables automatic
application.

`project import-ai-response` applies the same reviewable-draft validation as
the GUI's Import AI Response: unknown/duplicate ids, changed source text, or
invalid protected syntax fail the whole import before anything is written.
Results are always left as `AI_TRANSLATED` review drafts unless `--approve`
is supplied. With `--approve-by-rules` each result is checked on its own instead:
a draft for a `TEXT` unit that passes every validator and approval rule (glossary
terms used, no Chinese left, length ratio per unit kind, protected syntax intact)
becomes `POLICY_APPROVED`; the others stay `AI_TRANSLATED` drafts with the failed
rule recorded. `--approve` and `--approve-by-rules` cannot be combined.

### Carrying approvals forward when a mod updates

```text
ssmt-cli project create NEW_SOURCE NEW_PROJECT          (the new version, as usual)
ssmt-cli project carry-forward --from OLD_PROJECT --to NEW_PROJECT --out CARRIED_PROJECT [--report REPORT.json]
```

An approval (a non-blank translation marked `HUMAN_EDITED` or `POLICY_APPROVED`) is reused only when the unit's
identity (source file and stable key), exact source text (compared by SHA-256 digest) and context are all unchanged.
Context is what the unit already carries: its kind, its role, the extractor's context fields (row and column, JSON
path, class and so on) and, for a `LINKED` unit, the identities of every member of its group. Each unit is classified:

| Class | Meaning | Result |
|---|---|---|
| `CARRIED` | identity, digest and context unchanged, old unit approved | approval copied; report names the old approval |
| `CHANGED` | same identity, different text or context | review; old translation shown as a hint only |
| `MOVED` | same text found only under a different identity | review; hint only |
| `GROUP_HELD` | qualified alone, but a `LINKED` group member did not (or old members disagreed) | whole group to review |
| `UNCHANGED_UNAPPROVED` | unchanged, but the old unit was only a draft | review; nothing carried |
| `NEW` / `REMOVED` | only in the new / old version | review / listed only |

An approval never crosses a changed source digest, and a hint is never applied. `LINKED` groups are carried all or
none. Neither `--from` nor `--to` is modified; `--out` and the reports must not already exist. The JSON report and a
`.txt` summary are deterministic (no timestamps) and record the old project's SHA-256. The carried project goes
through the normal review and build gates; carrying changes no gate state.

### Comparing two game or mod versions side by side

```text
ssmt-cli string-diff OLD_ROOT NEW_ROOT --report DIFF.json [--pack OLD_PROJECT.json] [--glossary GLOSSARY.json]
```

Both roots (for example the `starsector-core` folders of two game versions) are read with the standard extractors only
(CSV, JSON-like and mission text; never jars or classes) and matched by source file plus stable key. Each string is
`ADDED`, `REMOVED`, `CHANGED` (same identity, different text) or `UNCHANGED`. With a translation pack (a project JSON
whose entries were extracted from the old root) and/or a glossary, each string also gets a verdict: `CARRIED_OVER`
(unchanged, and the translation was written for exactly that text), `STALE` (source changed since),
`NEEDS_TRANSLATION` (added, or no usable translation), `ORPHANED` (removed but translated) or `NONE`. A glossary term
applies only to a string whose whole old text equals the term source. A file an extractor cannot read in either root is listed as `unreadableFiles` and left out of the comparison on both sides (never reported as added or removed). Nothing is written into either root. The JSON
report and its `.txt` count summary hold identities and SHA-256 digests only, never source or translated text, so they
are safe to share; neither may already exist.

### Checking translations across versions and mods

```text
ssmt-cli check-translations PROJECT... --report CHECK.json [--previous OLD_PROJECT]... [--glossary GLOSSARY.json] [--exceptions EXCEPTIONS.json]
```

Give one project per mod. The command changes nothing and ends with 0 (nothing found), 1 (something found) or 2 (could not
check, for example a project without a single translation). The report holds the texts themselves.

| Finding | Meaning |
|---|---|
| `STALE` | the source text changed since `--previous` and the translation did not |
| `TRANSLATION_LOST` | the source text is unchanged and was translated before; now the translation is missing |
| `APPROVED_TEXT_CHANGED` | the source text is unchanged and its approved translation is another text now |
| `BROKEN_PLACEHOLDER` | placeholders, `$tokens`, markers, line breaks or dialogue option ids differ from the source |
| `GLOSSARY_TERM` | a glossary term is in the source and its translation is not in the text |
| `GLOSSARY_OVERRIDE` | the mod's own glossary translates a term of the shared one differently |
| `TERM_DIFFERS` | the same source text is worded differently, in one mod or in two; named at the rarer wording |
| `TOO_LONG` | a line in a short field (names, roles, manufacturers) is over a quarter longer than the longest the game ships there |
| `UNUSED_EXCEPTION` | an exception that matches nothing any more |

Without `--previous` for a mod, the summary says that stale texts were not looked for there. `TOO_LONG` compares with what the
game's own files hold (`ui-limits.json`, measured on 0.98.5a-RC10); it does not prove that the text is cut off on screen.
Glossary terms are searched as plain text, so a common word in a glossary can be reported where a sentence rightly says it another way.

A difference you want to keep goes into the exceptions file, with a reason. It holds for that one translation only:

```json
{"schemaVersion": 1, "exceptions": [{"check": "TERM_DIFFERS", "mod": "MOD_ID", "file": "data/hulls/ship_data.csv",
  "key": "KEY_FROM_THE_REPORT", "translation": "Overlord", "reason": "the mod's own name for them"}]}
```

### Exporting a BridgeForge gene's strings (P9, BridgeForge 94.G2)

```text
ssmt-cli gene-strings GENE_OR_PROOF_FOLDER MOD_ROOT --out STRINGS.json
```

The first argument can be a BridgeForge `gene.json`, or a BridgeForge proof folder: its `gene.json` first, then every
carried gene under `closure/`. Each manifest must pass the pinned contract (`fixtures/gene-contract`). The export filters
the units the standard extractors and the bytecode extractor already produce, so every string keeps its stable key. Each
gene member selects its own units:
- **file:** every unit of the file;
- **csv-row:** that row's units;
- **json-entry:** the units at or under its pointer;
- **jar-class:** that class's units.

For each gene the export lists:
- **units:** every selected string, with its text and the first member that selected it;
- **uncovered:** CSV units in rows keyed by one of the gene's own ids that no member selects (a gap in BridgeForge's
  closure, to report there). Only tables keyed by `id` are searched;
- **not_mappable:** members Project Go cannot map:
  - a row of a table it keys by another column;
  - a row whose id has more than one row in a table keyed by id and type, such as a SHIP and a CUSTOM row in
    `descriptions.csv` (BridgeForge's member names only the first);
  - a member path that is malformed or leaves the mod folder;
- **no_units:** rows, entries and classes that hold no text Project Go extracts. Examples: a numeric settings entry, a
  class without string constants, a table no standard extractor reads (`factions.csv`), or a row the extractor skips as a
  comment (its line starts with `#`). A file member is not listed here, since most hold no text;
- **licence and provenance:** they travel with the strings.

The file starts with BridgeForge's evidence header (`bridgeforge gene evidence check` accepts it). It is about the first
gene, so that gene must be a manifest: a top-level `gene.json` that is not one is refused, while a stray JSON under
`closure/` is skipped with a warning. The header lists each member file as an input with its SHA-256. The verdict is FAIL
when a member file is missing or unreadable.

**Not checked:** the export does not compare the mod with the manifest's member hashes. A different build of the mod
exports without warning. Run `bridgeforge gene evidence check` against the folder the gene was described from.

**Bytecode text:** without a reviewed `ssmt-bytecode-allowlist.tsv`, jar strings are raw constants. The export says so in
`bytecode_catalog` and does not claim they are player-visible.

**Keep it local:** the export holds the mod's text, so keep it on your machine when the gene's licence is LOCAL_ONLY.
The mod is never written: `--out` must not already exist and must not be inside the mod folder.

### Reporting how a gene's strings carry into a host (P9, BridgeForge 94.G4)

```text
ssmt-cli gene-carry GENE_OR_PROOF_FOLDER GENE_STRINGS.json HOST_ROOT --report REPORT.json [--pack DONOR_PROJECT.json]
```

The inputs:
- the gene manifests the export was made from (the same first argument as `gene-strings`);
- the donor's `gene-strings` export, which must be PASS and about exactly those genes;
- a host mod folder.

The host's strings are selected by the same gene members, under the same rules as the export. Both sides then go
through `string-diff`'s comparison:
- **each string:** `ADDED`, `REMOVED`, `CHANGED` or `UNCHANGED`;
- **with `--pack`:** a project whose translations were written for the donor's strings adds `string-diff`'s carry
  verdict (`CARRIED_OVER`, `STALE`, `NEEDS_TRANSLATION`, `ORPHANED` or `NONE`), and gene-carry refines two of them
  in its own rows (report `format_version` 2; `string-diff`'s output is unchanged):
  - `TRANSLATED_IN_HOST`: the host's text already equals the pack entry's translated text, so there is nothing to
    carry. It replaces `STALE` or `NEEDS_TRANSLATION`. A host text that still holds Chinese never reads this;
  - `NOT_NEEDED`: the donor's text holds no Chinese, so it is already in the target language. It replaces
    `NEEDS_TRANSLATION` only when the host's text is not Chinese either and the row is not `pack_for_other_text`.
    `ADDED` strings (no donor text) stay `NEEDS_TRANSLATION`;
  - the order is: `TRANSLATED_IN_HOST`, then `NOT_NEEDED`, then `string-diff`'s verdict. `CARRIED_OVER`, `ORPHANED`
    and `NONE` are never changed.

  Without a pack every unit's carry verdict is `NOT_EVALUATED`, `NOT_NEEDED` included;
- **`pack_for_other_text`** (only with `--pack`): the pack holds an entry for this string that was written for other
  source text, so it does not apply: a string the host still has reads `NEEDS_TRANSLATION`, one it lacks `NONE`. The
  command warns when any string has one.
  A typical cause: a pack written for a mod's original build, given with an export of its translated build;
- **`host_cjk`:** a host string that still holds Chinese characters;
- **`crlf_only`:** a changed table cell that differs only in CRLF against LF line endings. The game turns CRLF into LF
  before it reads a table, so the player sees the same text. BridgeForge's carrier writes LF.

Jar strings are raw constants, counted apart and not judged. The verdict is FAIL when, in any gene, a data string is
missing from the host or a host data string is still Chinese, or when a host member file cannot be read. The summary
counts each string once, keeping its worst state across the genes that share it.

The report records the export's SHA-256 and the host member files' hashes under BridgeForge's evidence header. It holds
identities and digests only, never text. It reports and does not carry: nothing is written into the host and no
translation is approved. `--report` must not exist and must not be inside the host.

### Other `translate` operations

- `translate check MOD` lists the Chinese text still left in a translated working
  copy. It exits 2 while anything is left, or while some inputs were unreadable
  unless `--accept-unreadable` is given. `--json REPORT.json` writes every leftover
  with its reason (`UNSUPPORTED_TYPE`, `UNREADABLE`, `PROTECTED_IDENTIFIER`,
  `UNTRANSLATED`, `REJECTED`).
- `translate apply --in-place` first copies the files it will change to
  `MOD/.ssmt-backup/<timestamp>/` with a SHA-256 manifest and writes each file
  atomically. `translate restore MOD` lists the snapshots; `translate restore MOD
  TIMESTAMP` puts the files back and verifies the hashes.
- `translate glossary MOD --out PROPOSAL.json` writes approved and proposed
  glossary terms (see the approved glossary terms above); `translate glossary-approve
  FILE --term SOURCE=TARGET` records approvals in a per-mod or global glossary file.
- `translate bytecode-audit MOD --out PROPOSAL.tsv` reads the mod's class files
  (never runs them) and proposes a [bytecode allowlist](BYTECODE_ALLOWLIST.md).
  The output file must not already exist.
- `audit-candidate ZIP --manifest installed-copy.json --ledger LEDGER` extracts a
  finished candidate ZIP safely, compares every file hash with the manifest the
  build wrote (`installed-copy.json` in the workspace) and writes the
  `PACKAGE_IDENTITY` and `STATIC_VALIDATION` gates to the assurance ledger. Exit 0
  means both passed, 2 means review is needed, 1 a failure. It claims nothing about
  game behaviour.
- `assurance --candidate DIR --import-run RECORD.json --ledger-out LEDGER` reads a
  BridgeForge live run record (`<queue>/_live/<TESTID>.json`, the R1 format with
  `manifest_id`, `manifest` and `evidence`). A record counts only when it has a
  manifest id, a `BOUND` member whose `shipped_sha256` equals the candidate's
  BridgeForge shipped hash, and `evidence.status` `ACCEPTABLE` for the same manifest.
  Then `AUTOMATED_BOOT` is `PASS` when `evidence.milestones.main_menu` is true and the
  triage shows no FATAL or MOD-ERROR, no JVM crash and a `PASS` verdict (these signs
  give `FAIL`), and `CAMPAIGN` is `PASS` when `campaign_load` is true as well.
  `SAVE_RELOAD` stays `NOT_TESTED`: the record says a save finished, not that it was
  reloaded. Project Go also needs `manifest.java_version` and `process_exit_code`.
  BridgeForge records both since 2026-11-22 when the run's exit is observed
  (`probe-group live --natural-exit`, `record --observe-exit`); a record without
  them leaves every gate `NOT_TESTED` and the reason names what is missing. Older
  records without a manifest never count.

On Windows, start the CLI with `ssmt-cli.bat` and keep `ssmt-cli.ps1` beside it;
paths with non-ASCII characters then work.

## What testers should report

Include:

- Windows version and display scaling;
- source mod name/version;
- operation performed;
- expected and actual behavior;
- diagnostic export or exact error;
- whether any source hash or timestamp changed;
- whether the translated clone loads in Starsector with the original disabled;
- whether a second unchanged build differs.

Do not attach proprietary mod contents unless distribution permission allows it.

See [workflow migration details](docs/translation-workflow-migration.md) for
persistence, compatibility, and separate release gates.
