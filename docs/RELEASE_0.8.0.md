# Project Go 0.8.0

Prepared 2027-01-01 for GitHub distribution as a full release, the first one of Project Go. Changes since the 0.8.0-rc.3 pre-release:

- **Safer changes.** Applying a translation in place takes a snapshot first and either finishes or changes nothing;
  `ssmt-cli translate restore MOD [TIMESTAMP]` goes back to it.
- **More text is found.** Mission and strings `.txt` files, loose `.class` files and custom option CSVs are read, an unreadable file no longer stops a
  project, and every text left over has a reason. CSV comment rows and Java number suffixes are read as the game reads them.
- **Less work by hand.** Similar earlier translations are ranked, a glossary is built from the mod and your approvals, approvals carry over to a new
  version of a mod, interrupted drafts resume, and the desktop application has a review inbox.
- **Checks between versions and mods.** `check-translations` compares translations across versions and mods, and `string-diff` compares the
  translatable text of two game or mod folders.
- **BridgeForge genes.** The strings of one feature can be exported as one unit, and `gene-carry` says what carries into another mod.
- **Repaired.** Applying or importing keeps the id of a dialogue that has a single option, and a withdrawn automatic approval stays withdrawn.

The automated tests pass on Windows and Linux, and the packages pass their start-up tests. This exact build has not been tried by hand in the desktop application or in the game.

Download `Project-Go-0.8.0-windows-x64.zip` and its `.sha256` from GitHub, extract the whole bundle and start `Project Go/Project Go.exe`; its
Java runtime is included. The separate ssmt ZIPs require JDK 25.
