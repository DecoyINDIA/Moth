# Testing and verification

## Repeatable checks

Use the committed Gradle wrapper with JDK 17 and the SDK versions in `docs/RELEASE.md`.

```sh
python3 scripts/check_repository.py
python3 scripts/import_research_copy.py --check
python3 -m unittest discover -s scripts -p 'test_copy_catalog.py' -v
python3 -m unittest discover -s server/tests -v
./gradlew :core:test :app:testLocalDebugUnitTest :app:lintLocalDebug :app:assembleLocalDebug :app:assembleLabDebug :app:assembleLocalDebugAndroidTest :app:assembleLocalRelease
python3 scripts/check_repository.py --merged
```

The local release artifact is unsigned and is built to exercise resource shrinking/R8; it is not a production release. The local and lab debug APKs are installable test artifacts. Instrumentation compilation is distinct from execution.

## Behavioral coverage

| Suite | Verified behavior |
|---|---|
| Core measurement/session | Forward/reverse/repeated/index-gap signals, dwell, comments/nesting, unknown layouts, time-only fallback, monotonic clocks, interruption, expiry and metric provenance |
| Core policy/comparison/recap | Age/region/consent gates, separate review evidence, calendar day/DST/cutoff, matching own receipt, stale/sparse suppression and approximate equivalents |
| History codec | v1/v2 migration into v3, separate manual/observed checkpoints, corruption/truncation, duplicate IDs, bounded records, synthetic rejection and retention |
| Android structural mapper | Positive window trust, exact metadata contract, delayed/unknown/changed windows, separate Reels/X semantics, profile gates and measured-only overlay eligibility |
| Lab presentation | Preserve newer fixture input, reject already-expired queued responses, missing freshness fail-closed, atomic snapshot removal |
| Daily recap | Metric/feed separation, unknown-source isolation, start-date/time-zone assignment, overnight sessions and empty/deleted days |
| Copy resolver/importer | All 225 drafts preserved, no automatic promotion, factual provenance, age/tone/trigger gates, safe placeholders and global fallback |
| Synthetic service | Strict payloads, own-only tokens, replay/idempotence, concurrency, deletion/expiry, fixed snapshots, day/DST, sparse/suppression states and unconditional real-route rejection |

The coordinated execution reports 81 JVM cases (37 core, 44 app), 34 Python backend cases and six Python copy-preservation cases. Final evidence binds these counts to source and artifact hashes. A passing test count is not a statement that all Android runtime paths were executed.

## Android execution still required

Twelve instrumentation cases are authored and compiled for onboarding/under-age safety, manual provenance, deletion confirmation, retention actions, stale/sparse comparison, daily navigation, AES-GCM/key isolation/tamper behavior and manifest boundaries. They have not run on a device in this environment. With an authorized test device:

```sh
./gradlew :app:connectedLocalDebugAndroidTest
```

Also execute delayed storage/document-provider scenarios: pause/background timestamps captured before a blocked actor resumes; immediate lab disconnect while storage/export is pending; queued Run invalidated by Stop/background; deletion and retention failures; history-off → on boundaries; under-13 corrections during slow preference writes; rotation, process death and key loss. Source reviews found and corrected defects in these paths, but do not replace instrumented failure injection.

Include natural expiry on a surviving process's foreground return and on a retained checkpoint. Inject a failed prune/erase, verify expired rows disappear immediately, and verify that a looser retention or under-13 age correction cannot be persisted while cleanup is locked. Relaunch after each failure to inspect the durable boundary. INT-07/08 were corrected and rebuilt; these Android failure scenarios have not been executed here.

## Synthetic transport exercise

The optional service binds loopback. Install only the lab test build and forward its loopback port with `adb reverse tcp:8765 tcp:8765` on the authorized test device. Run the service as documented in `docs/COMPARISON.md`. Open City comparison, explicitly run the synthetic scenario, change the fixture minutes, and verify matching cutoff amounts, live updates, Stop, leaving the screen, backgrounding, sparse, stale and offline behavior. No personal session history is submitted. No real comparison endpoint exists.

The backend received a real loopback HTTP/schema smoke on the host; an Android-to-service execution remains device-blocked. The five-second lab update is a fixture value, not the proposed production cadence.

## Visual/accessibility verification

Debug-only preview fixtures render actual Compose screens through Android's preview renderer. Light/dark, 320dp/200% text, RTL fallback, onboarding, under-13, history, recaps, activities, settings, permissions, unavailable feeds, comparison suppression and notices are included. Rendered screenshots and component trees are evidence of those static states only. Initial large-text navigation and RTL punctuation defects were corrected and re-rendered. Native view overlays and window system bars still require device inspection.

Run TalkBack, Switch Access and keyboard/switch navigation; verify focus order, all labels, 48dp targets, large text, contrast and reduced motion on device. Validate keyboard/system/secure-window overlay suppression and touch pass-through. Test real translations only after native review; six draft voice packs are not six complete interface translations.

## Dependency and repository checks

`scripts/dependency-inventory.gradle` resolves runtime coordinates, artifact SHA-256 values and declared POM licenses. `scripts/generate_notices.py` inspects matching archives and creates the bundled offline notices. `scripts/audit_dependencies.py` queries public package coordinates against OSV; the stored report states scope and query time. Test/build tooling and OS components are not covered by that runtime advisory query.

The repository guard checks offline local manifests, backups, cleartext policy, forbidden content/action APIs, credential patterns and disabled observer resources. Independent negative fixtures verified that capabilities, metadata redirection, bool/item overrides, nonempty profiles and merged service enablement are rejected. It is a narrow regression guard, not full taint analysis or a security certification.
