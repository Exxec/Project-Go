# Distribution and Native Packaging

`Last updated: 2026-09-11 (normal single-copy and Advanced output distinction)`

Project Go release versioning is controlled by `ssmtVersion` in `gradle.properties`
(currently `0.8.0-rc.4`, not tagged). The release build includes PNG and Windows ICO
application assets and uses the JDK 25 `jpackage` tool without an
additional packaging plugin.

Development JAR metadata and archive names retain the prerelease suffix. Native
`jpackage` metadata uses its required numeric projection (`0.8.0`); this is a
container-format constraint, not evidence of a release or tag.

The version property alone is not release evidence. `main` currently contains
post-tag development changes beyond the `v0.8.0-rc.3` pre-release (`v0.7.0` has
no published GitHub Release); do not describe an arbitrary build from `main` as
a tagged release.

## Application image

Every completed migration phase that changes user-facing behavior must ship from
its final source commit. Run the full applicable checks first, then rebuild all
published distributions, smoke-test their launchers, and verify their versions.
Only after these gates pass may the source commit/tag be pushed and matching
binaries published. A failed test or version check blocks publication.

JAR manifests contain `Implementation-Version` and `Implementation-Commit`.
Release tags must equal `v<ssmtVersion>`. CI repeats tests on Linux and Windows,
checks launcher versions and Windows executable version metadata, and publishes
source-commit evidence alongside GUI, CLI, Auto and Windows portable bundles.
Generated release binaries and local mod outputs belong in release assets, not
normal source history. Test corpus ZIPs and the Gradle wrapper remain deliberate
source dependencies.

```powershell
.\gradlew.bat :ssmt-gui:jpackageImage
```

The host-native self-contained image is written under
`ssmt-gui/build/jpackage/Project Go`. It includes a trimmed Java runtime and does not
require a separately installed JDK.

## Development-testing bundle

```powershell
.\gradlew.bat :ssmt-gui:developmentBundleChecksum
```

This builds and headlessly smoke-tests the application image, then writes a
self-contained Windows x64 ZIP and adjacent SHA-256 file under
`build/development`. The ZIP includes the guides and other documents at
the repository root, the licence, and `docs/`. It is unsigned and intended for real-world
development testing before installer/signing acceptance.

Generated translated copies—and any explicit pristine backup produced by the
Advanced portable-project flow—contain the original mod's assets and code. They
are personal-use output only; never include them in Project Go release bundles
or share them with others.

## Installer

```powershell
.\gradlew.bat :ssmt-gui:jpackageInstaller
```

The release installer is EXE on Windows and requires the packaging tools
expected by `jpackage`, including WiX. Linux DEB output is best effort.
macOS is not a release target. Native packages must be built and tested on
their target operating system.

## Optional signing

Signing identities are supplied at invocation time and must not be committed:

```powershell
.\gradlew.bat :ssmt-gui:signNativePackage `
  -PpackageFile="C:\release\Project-Go-<version>.exe" `
  -PsigningIdentity="CERTIFICATE_SHA1_THUMBPRINT" `
  -PtimestampUrl="http://timestamp.digicert.com"
```

Windows signing uses `signtool`. Linux packages should use the signing process
of their distribution channel. Secrets and private keys are never read from
repository files.

## SBOM and checksums

```powershell
.\gradlew.bat generateSbom releaseChecksums scanReleaseArchives checkReleaseMetadata
```

The tasks emit `build/reports/ssmt-sbom.cdx.json` and
`build/distributions/SHA256SUMS`. Archive names include the project version and
checksums are ordered by archive filename.
