# Performance budgets and evidence

These are provisional engineering budgets, not research findings or measured physical-device performance. Standard public CI runners now execute Android emulators, including an actual 16 KiB image. Their functional checks and individual launch timings do not establish representative phone performance. Real-feed activation requires measurements on physical devices.

## Proposed device budgets

| Measure | Initial budget | Procedure |
|---|---|---|
| Cold startup, first useful frame | p95 ≤ 2 s on a 2–4 GB RAM device | Release-profile build; 30 cold starts, Android Macrobenchmark startup metric; separate first install/key creation from returning starts |
| Warm startup | p95 ≤ 500 ms | 30 warm starts with fixed thermal state and comparable process conditions |
| Overlay response | p95 ≤ 100 ms after a qualified signal | Perfetto input-to-render timestamps; exclude the explicitly required exposure dwell from processing latency |
| Counter response | p95 ≤ 200 ms after count qualification | Record only synthetic event timestamps and rendered counter values, never feed content |
| Frame rendering | < 1% missed frames at 60 Hz during normal navigation | Frame timing/jank trace; also inspect large text, history scrolling and theme changes |
| Memory | Idle PSS ≤ 90 MiB; active ≤ 140 MiB | Repeated `dumpsys meminfo` samples after stabilization, rotation and long-session loops; inspect retained objects |
| Battery overhead | ≤ 1 percentage point/hour over matched feed-only baseline | Repeated two-hour physical-device runs with fixed brightness/network/thermal conditions; report uncertainty and device battery health |
| Local network | Zero network access | Inspect final local APK permissions and exercise offline behavior; no Internet permission is permitted |
| Synthetic lab network | ≤ 2 MiB/hour of ordinary fixture traffic | Measure actual bytes with request/response size counters on loopback; requests only while the explicitly requested session remains open |
| History size | ≤ 4 MiB plaintext aggregate encoding; at most 10,000 completed records | Codec bounds are tested. Ciphertext adds version/IV/tag overhead; atomic replacement may temporarily retain an additional ciphertext copy |
| Install artifact | Unsigned minified local APK ≤ 15 MiB; debug test APK ≤ 40 MiB | Actual APK byte length; debug tooling is reported separately from release packaging |

Targets may change only with documented workload/device justification. A low-memory device does not pass because a desktop build succeeds.

## Implemented resource controls

The manual timer has a one-second ticker only while RUNNING and foreground. Input timestamps are captured before queuing, so storage delay cannot become measured background time. The inactive observation bridge has at most one active heartbeat per second, a short positive-context lease and checkpoints at most every 30 seconds plus state transitions. There are no wake locks, alarms, permanent connections, background polling jobs or advertising/analytics SDKs.

Synthetic comparison uses finite HTTP requests. Lifecycle and stop intents synchronously cancel/disconnect work; credentials are cleaned up through the serial owner. Snapshot expiry runs independently of slower storage actions. The five-second lab cadence exercises freshness; it is not a production refresh decision. Local operation does not depend on that service.

History is a bounded aggregate file; no raw event stream is retained. Its whole-file rewrite is deliberately simple for the current workload. Profile write latency and memory near the 10,000-record boundary before raising the bound or adding more frequent durable writes. Relational storage should be introduced only if measured requirements justify it.

## Actual evidence and limitations

JVM tests verify bounded storage, monotonic intervals and suppression logic. Headless Compose renders verify specific visible layouts, not frame timing, battery, touch response or system overlays. Actual build duration, artifact bytes and source binding belong in [verification.json](evidence/verification.json). The artifact-size gate is evaluated from those bytes; no repeated physical-device performance budget has a measured result.

The corrected host build at source aggregate `1731ce5a22ca64414528658745fae7ec41ba7bc97bda6e8c06be0b33f40bd6a1` produced the following application packages. Both explicit artifact-size budgets pass; APK size is not installed size or process memory.

| Application artifact | Actual bytes | MiB | Applicable size budget |
|---|---:|---:|---|
| Local debug | 37,056,692 | 35.34 | PASS, ≤ 40 MiB |
| Synthetic lab debug | 37,057,298 | 35.34 | PASS, ≤ 40 MiB |
| Local unsigned minified | 3,020,591 | 2.88 | PASS, ≤ 15 MiB |

All eight native libraries in each app APK passed recorded ELF LOAD/RELRO and stored-library ZIP alignment checks; `zipalign -c -P 16 4` passed for local debug, lab debug and unsigned local release. These static checks are distinct from execution. Run `46704463819` at `51d5145` confirmed 16,384-byte pages on the API 35 emulator and passed 20 local cases, three process-recovery phases and debug startup there. Its lab UI failures stopped that run before minified startup; its gate must not be represented as fully passed. Updated matrix results are recorded separately in [TESTING.md](TESTING.md).

The earlier passing API 30/36 launch smokes at `9415c800` recorded one `am start -W` TotalTime sample per build: API 30 debug 1,090 ms/minified 805 ms; API 36 debug 1,483 ms/minified 942 ms. These are N=1 emulator launch observations from an older revision, not p95 results, a regression baseline or a physical-device budget assessment. They establish that the exercised processes launched; repeated controlled measurements remain necessary for performance claims.

## Bounded emulator observation procedure

MTH-017 adds a separate procedure after successful TEST-signed minified startup. On each owned API 30, API 36 and API 35/16 KiB image, it requests 30 returning process-cold launches while preserving application data. Each sample must prove no Moth process after force-stop, a successful `am start -W`, the correct resumed activity, a stable process ID and an unambiguous total PSS from that process after a fixed two-second idle interval. The installed APK hash, source SHA, image fingerprint, page size, AVD and display/font settings are recorded. No page-cache flush, app-data reset or production signing occurs in this procedure.

The collector retains every raw command result, including failures. It reports median, range and the descriptive nearest-rank sample p95 for `TotalTime`, plus median and range for idle total PSS. Invalid or incomplete samples fail the procedure; there is no new latency or memory pass threshold for a shared CI runner. `TotalTime` is not the Macrobenchmark first-useful-frame metric. Two seconds of idle time does not establish steady-state memory, and these samples cannot satisfy the proposed phone, active-history, battery, overlay or frame-rendering budgets.

The first complete observations were recorded at `306fe908` in run `46723321337`. Both successful images have 30 raw samples and 346 command records independently checked against source, installed TEST-signed APK, actual image/page size, process identity and configuration. The workload is the empty onboarding screen after a separately recorded fresh-install launch; each measured restart retains app data. No user history or active feed is involved.

| Emulator | Samples | TotalTime median / sample p95 / range (ms) | Idle total PSS median / range (KiB) |
|---|---:|---|---|
| API 30, x86_64, 4 KiB | 30 | 786.5 / 965 / 519–1,009 | 26,693 / 26,210–26,800 |
| API 35, x86_64, 16 KiB | 30 | 839 / 946 / 765–1,008 | 22,831 / 22,530–23,483 |
| API 36 | 0 | Not reached after appearance failure | Not reached |

These historical observations remain under `artifacts/device-runs/46723321337/`; the API 36 failure and unexecuted measurements are preserved. They do not establish an operating-system performance comparison.

### Current source observations

The complete [run 46728111353](https://github.com/DecoyINDIA/Moth/actions/runs/46728111353) at `1f15812491db78e38dd753a49d4a539167808bf9` produced **90 valid observations: 30 on each image**. The same bounded procedure, unchanged collector and explicit process/source/APK checks apply. All 1,038 retained command records and raw samples are available under `artifacts/device-runs/46728111353/`; independent review is recorded in [MTH-017](reviews/MTH-017.md). These are separate measurements, not 90 additional JUnit tests.

| Emulator | Samples | TotalTime median / sample p95 / range (ms) | Idle total PSS median / range (KiB) |
|---|---:|---|---|
| API 30, x86_64, 4 KiB | 30 | 888 / 1,297 / 700–1,316 | 26,426.5 / 26,220–26,567 |
| API 35, x86_64, 16 KiB | 30 | 955 / 1,107 / 677–1,167 | 23,360 / 22,935–24,760 |
| API 36, x86_64, 4 KiB | 30 | 1,308 / 1,455 / 1,193–1,484 | 20,600.5 / 20,192–20,677 |

The collector prescribes a two-second idle interval for each sample. Raw command records retain durations but lack absolute timestamps, so the individual intervals are source-reviewed rather than independently remeasured from per-sample clock records.

The empty-onboarding workload, shared CI hardware and separate images prevent causal or cross-OS performance conclusions. These observations do not assess first-install key creation, active history, warm startup, first useful frame, frame pacing, overlay latency, physical memory pressure or battery overhead. Representative device budgets remain open. The installed minified copies were TEST-signed only; no production key was created or used.

An initial concurrent Gradle/R8/lint run lost its daemon without a reported cause. The daemon log did not identify an out-of-memory or fatal JVM failure, and cgroup memory telemetry was unavailable. A clean serialized retry succeeded in 4m17s with one worker and a 1536 MiB Gradle heap. Those empirically working bounds became the checked-in defaults. Build-host duration is not Android startup performance.

Physical validation should cover an Android 11 low-end phone, a current mid-range phone, a current Pixel-class reference device, and at least two OEM background-management implementations. Record exact device/OS/app/detector versions, screen refresh rate, font scale, thermal state, scenario and repeated measurements. No model is currently listed as verified.
