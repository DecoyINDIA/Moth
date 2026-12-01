# Performance budgets and evidence

These are provisional engineering budgets, not research findings or measured Android performance. Real-feed activation requires measurements on representative physical devices. No physical device or supported emulator was available in this environment.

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

JVM tests verify bounded storage, monotonic intervals and suppression logic. Headless Compose renders verify specific visible layouts, not frame timing, battery, touch response or system overlays. The corrected-source clean build took 4 min 7 sec. Its local debug APK is 37,018,188 bytes (35.30 MiB), lab debug is 37,018,790 bytes (35.30 MiB), and unsigned minified local APK is 3,014,855 bytes (2.88 MiB). The proposed artifact-size budgets pass; no other Android performance budget has a measured result. Exact hashes and source binding are in [verification.json](evidence/verification.json).

All eight native libraries in each app APK passed recorded ELF LOAD/RELRO and stored-library ZIP alignment checks; `zipalign -c -P 16 4` passed for local debug, lab debug and unsigned local release. This is packaging evidence only. Actual startup and operation on a 16 KiB page-size device remain unexecuted.

An initial concurrent Gradle/R8/lint run lost its daemon without a reported cause. The daemon log did not identify an out-of-memory or fatal JVM failure, and cgroup memory telemetry was unavailable. A clean serialized retry succeeded in 4m17s with one worker and a 1536 MiB Gradle heap. Those empirically working bounds became the checked-in defaults. Build-host duration is not Android startup performance.

Physical validation should cover an Android 11 low-end phone, a current mid-range phone, a current Pixel-class reference device, and at least two OEM background-management implementations. Record exact device/OS/app/detector versions, screen refresh rate, font scale, thermal state, scenario and repeated measurements. No model is currently listed as verified.
