# Dependency inventory and notices

`dependencies/runtime-inventory.json` records the resolved local-debug, lab-debug and local-release Android runtime graphs. They contain 128 distinct coordinates across the configurations; metadata/BOM components are included, so this is not a count of executable libraries. Artifact hashes identify the actual resolved archives. No tracker, advertising SDK or data-broker integration was added.

The sole artifact without an explicit child-POM license entry is `com.google.guava:listenablefuture:1.0`. Its actual POM declares `com.google.guava:guava-parent:26.0-android`; that parent declares Apache-2.0. The primary parent metadata is available at [Maven Central](https://repo.maven.apache.org/maven2/com/google/guava/guava-parent/26.0-android/guava-parent-26.0-android.pom). The raw inventory preserves the missing child field; the notices generator records the inherited source rather than silently inventing a declaration.

The app bundles `THIRD_PARTY_NOTICES.txt` and displays it in About. The file contains all runtime coordinates, the [Apache-2.0 license](https://www.apache.org/licenses/LICENSE-2.0.txt), and matching archive license/notice text, including the BSD-3-Clause protobuf notice. A hash-matching archive must be present for regeneration. Bundled Audiowide is included in the notices under the SIL Open Font License 1.1; its font and license are sourced from Google Fonts. Build/test tools, Android itself and system fonts are outside the runtime dependency inventory; Moth's own source license has not been selected on the owner's behalf. `server/requirements-test.txt` pins `tzdata` for Windows `server/tests` execution only (`sys_platform == "win32"`); it is test-only and Windows-only, so `scripts/audit_dependencies.py` continues to read only `server/requirements-run.txt`.

## Advisory query

`dependencies/osv-report.json` records a completed [OSV batch API](https://google.github.io/osv.dev/post-v1-querybatch/) query at 2026-12-01T15:44:46Z for 128 Android runtime coordinates and three pinned optional Python runner packages. It returned **zero matching advisories for those 131 package/version queries**. This does not establish absence of vulnerabilities, exploitability, coverage of every ecosystem, or production readiness. Re-run before release and investigate any matches; do not weaken a gate to obtain a green report.

## Refresh procedure

```sh
./gradlew -I scripts/dependency-inventory.gradle :app:mothDependencyInventory
python3 scripts/generate_notices.py
python3 scripts/audit_dependencies.py
```

Review the exact dependency/license/advisory diff, refresh the checked-in evidence JSON files, rebuild, run proportional tests and obtain independent review. New versions are not adopted solely to silence a lint availability warning. The selected versions are pinned and compiled together; available updates and the current target-SDK diagnostic are documented in release evidence.
