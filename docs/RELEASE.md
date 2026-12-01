# Build and release record

Status: implementation in progress; no installable artifact or public-release approval yet.

Requirements: JDK 17; Android SDK platform matching `compileSdk`, build tools 36.0.0; the checked-in Gradle wrapper. The build uses dependency versions in `gradle/libs.versions.toml` and no production signing material.

Planned verification commands (not yet reported as run):

```sh
./gradlew :core:test :app:testLocalDebugUnitTest :app:lintLocalDebug :app:assembleLocalDebug :app:assembleLabDebug
python -m unittest discover -s server/tests -v
python scripts/check_repository.py
```

`localDebug` is an installable development build with no network permission. `labDebug` is a separate explicitly synthetic integration build. Neither is a production release. Artifact paths and SHA-256 hashes are recorded only after an actual successful build.

## Gates

| Gate | Initial status |
|---|---|
| Build / JVM / API checks | Pending |
| Measurement accuracy | Blocked: no validated feed/version/device matrix |
| Privacy mechanism / teen safety / regional law | External review required; real comparison disabled |
| UI rendering / accessibility | Pending actual device/emulator inspection |
| Performance / battery / OEM behavior | Unmeasured |
| Offline / lifecycle / deletion | Pending implementation and tests |
| Dependency and security review | Pending |
| Independent integrated code review | Pending |
| Production signing / public deployment / Play submission | Separate user authorization required |

## Toolchain references

Checked 1 December 2026: [AGP compatibility](https://developer.android.com/build/releases/agp-9-3-0-release-notes), [Kotlin compatibility](https://kotlinlang.org/docs/gradle-configure-project.html), [Compose BOM](https://developer.android.com/develop/ui/compose/bom), [DataStore](https://developer.android.com/jetpack/androidx/releases/datastore), [AndroidX versions](https://developer.android.com/jetpack/androidx/versions). Package metadata and an actual build decide final availability; no floating dependency versions.
