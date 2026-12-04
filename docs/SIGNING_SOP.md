# APK signing: standard operating procedure

**Status:** owner decision of 2026-12-04 (MTH-032): Moth Tester stays signed with the debug key of whichever machine builds it. No signing key is committed or stored anywhere. This page records that decision, the procedure that goes with it, and the practice to move to when the tester group grows or a release is authorized.

## 1. Why the key matters

Android installs an update only when it is signed with the same key as the installed app. A different key means the tester must uninstall first, and uninstalling deletes the app's data. For Moth Tester that is the on-phone daily record (MTH-031) and the settings.

Without a `signingConfig`, Gradle signs debug and capture builds with `~/.android/debug.keystore`. Gradle creates that key on a machine's first build, and each cloud session runs on a new machine. So **every new build machine produces a new key**. This is what happened between the `a5109c4` APK (key `f7092f2a…`) and the `c2f51c6` APK (key `1b53a58e…`).

## 2. How app teams usually handle this

The usual Android setup keeps a separate key for each purpose and keeps every shared key out of source control.

| Key | Used for | Where it lives | Who can use it |
|---|---|---|---|
| Personal debug key | A developer's own local builds | That developer's machine, generated automatically | That developer; never distributed |
| Internal or QA key | Builds sent to testers | A secret manager or CI secrets (for example a base64 keystore in a GitHub Actions secret), decoded only during the build | The CI job; a few named people |
| Upload key | Signing release bundles before upload to the store | Secret manager or CI, with an offline backup | Release owners |
| App signing key | The signature users actually receive | Held by the store (Google Play App Signing) | The store; the team never handles it directly |

Practices that go with that setup:

1. **Only CI builds what testers install.** Developer machines build for themselves; distributed APKs come from one CI pipeline with one key, so every build installs over the last one.
2. **Keys never go in the repository,** not even "harmless" debug ones. Anyone with repository access could otherwise sign an APK that replaces the app on testers' phones.
3. **Tester distribution goes through a channel** such as Firebase App Distribution or a Play internal or closed testing track. These handle tester lists, update notices and install links, instead of committing APKs to the repository.
4. **`versionCode` goes up on every distributed build,** usually the CI build number. Android refuses to install a lower `versionCode` over a higher one.
5. **Each release's certificate fingerprint is recorded** (SHA-256, from `apksigner verify --print-certs`) and checked before publishing.
6. **Keys are backed up in two separate places, and access is limited.** With Play App Signing, a lost upload key can be reset through Google. Without it, an app signed with a lost key can never be updated, only replaced under a new package.
7. **Key changes are planned.** APK Signature Scheme v3 (Android 9 and later) and Play App Signing support rotating to a new key without forcing users to uninstall.

## 3. Procedure for Moth now

Moth is at the stage of a single owner with a handful of testers, which is where a per-machine debug key is still workable.

**When building a tester APK:**

1. Build with `./gradlew :app:assembleLocalCapture`.
2. Read the key fingerprint:
   `apksigner verify --print-certs app/build/outputs/apk/local/capture/app-local-capture.apk`
3. Compare it with the last row of the fingerprint table in [MOTH_TESTER.md §9](MOTH_TESTER.md#9-distribution-and-its-limits).
4. Add a row for the new APK. If the key changed, say so in the commit message and in the message to testers.

**When a tester installs it:**

- **Same key as before:** install over the existing app. Data is kept.
- **Different key:** uninstall Moth Tester first, then install. Today's counts and the daily record are lost; this is accepted under the current decision. Turn the accessibility service on again afterwards.

**Never:**

- commit a keystore, key password or signing config that points at one;
- sign anything with a production key, or upload to a store or public channel, without the separate authorization `AGENTS.md` requires.

## 4. When to change this

| Trigger | Move to | Needs |
|---|---|---|
| More than a few testers, or reinstalling becomes a real cost | A shared internal tester key stored as a CI secret; CI builds and signs every tester APK; `versionCode` from the CI run number | Owner approval for the key and its storage. This is not production signing |
| Testers outside the owner's own circle | A distribution channel (Firebase App Distribution or a Play testing track) instead of APKs committed to the repository | Owner approval; a store or testing track also needs the separate deployment authorization |
| Public release | Play App Signing with a separate upload key held outside the repository | Explicit production-signing, deployment and store-submission authorization under `AGENTS.md` and [RELEASE.md](RELEASE.md) |
