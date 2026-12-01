# Moth live city comparison

Status: synthetic domain/HTTP implementation and automated tests; real comparisons disabled for everyone. No server has been publicly deployed. No real cohort, approved disclosure mechanism, age assurance, legal clearance, behavioral safety study, or production authorization exists. A synthetic test is not evidence that real rankings are safe.

## Implemented boundary

`server/moth_compare.py` implements an isolated Python 3.11+ SQLite domain and ASGI application. The local Android build has no network capability; the separate lab client may call this service only through explicit synthetic testing. It must never upload measured session history, self-declared age, or personal activity as a fixture. All scenario parameters describe generated examples.

The service has no real admission implementation, no production-enable environment variable, and no user-facing switch that can supply external approvals. `/v1/real*`, `/v1/rank*`, and `/v1/comparison*` return `403 REAL_RELEASE_GATED` for every method. Other unknown routes reject. Future real activation requires a reviewed implementation change and the release evidence below.

## Synthetic comparison semantics

| Parameter | Implemented lab behavior |
|---|---|
| Metric | Generated fixture minutes; never observed attention or measured scrolling |
| Normal cohort | 119 deterministic generated peer totals plus the session's generated own total |
| Own starting value | Explicit optional `synthetic_minutes` fixture, default 18; sequence 1; integer 0 through the comparison day's actual minute length |
| Ranking | Reference midrank `(smaller + 0.5 × equal) / N`, returned as a 10-point band |
| Ties | Equal totals yield equal reference midrank; no arbitrary ordinal tie-break |
| Geography | Six fixed test cities and IANA zones; no GPS, residence inference, or arbitrary city query |
| Age | Synthetic cohort parameter; under-13 and unknown values rejected; no actual age proof collected |
| Day | Proposed local 04:00 to next local 04:00; calendar arithmetic covers 23/25-hour DST days |
| Updates | At most one accepted update per configured interval; default 5 seconds for fast lab exercise |
| Snapshot | Fixed day-relative cutoff; repeated reads reuse a cached result in that window |
| Freshness | Cutoff and expiry returned; default maximum snapshot age 15 seconds in lab |
| Sparse/failure | Explicit `pending`, `sparse`, `privacy_suppressed`, `budget_exhausted` scenarios; no band |
| Session lifetime | One hour or the current comparison-day end, whichever comes first |
| Retention | Expired/deleted session aggregates and snapshots removed; hashed tombstones expire after 24 hours |
| Background expiry | ASGI lifespan sweep every 30 seconds; each operation also purges expired records |
| Abuse bounds | 30 enrollments per minute globally, 1,000 active lab sessions, bounded JSON/schema, sequence/rate/day checks |

Five-second refresh and 15-second expiry are test acceleration settings, not proposed production values. The report's 15-minute cadence and one-tap placement remain hypotheses. The product requirement is current comparison during an active session, subject to valid data and release gates. No weekly reveal is substituted.

The synthetic statistic is not differential privacy. A cohort threshold, rounding, caching, or token rotation alone cannot authorize real disclosure. No exact cohort count, peer identity, ordered distribution, raw individual activity, rank improvement prompt, or competitive reward is returned.

## Client-server contract

The complete machine-readable contract is [../spec/openapi.json](../spec/openapi.json).

| Request | Purpose | Authentication |
|---|---|---|
| `POST /v1/lab/sessions` | Select `city_id`, simulated `age_band`, `scenario`, and optional `synthetic_minutes`; receive one-time access/delete credentials | None; local global enrollment limit |
| `GET /v1/lab/me` | Fetch own current receipt plus fixed-window synthetic snapshot | Bearer access token |
| `PUT /v1/lab/me` | Submit exactly `sequence` and `synthetic_minutes` | Bearer access token |
| `DELETE /v1/lab/me` | Revoke/delete isolated lab session | Distinct Bearer delete token |
| `GET /health` | Report synthetic environment and disabled real intake | None |

Tokens are 256-bit random scoped capabilities. Only SHA-256 hashes are stored. They must remain in lab-client memory; do not print, persist in normal preferences, include in URLs, or attach them to diagnostics. Access credentials cannot delete; deletion credentials cannot read/update. Deleted or expired credentials cannot resurrect a session. Repeated deletion succeeds while its tombstone remains. No route accepts a user-specified session ID or arbitrary cohort filter.

An update's sequence must be exactly current + 1, with nondecreasing synthetic duration bounded by the comparison day's actual duration. Repeating the identical latest update is idempotent, including during a rate-limited interval. Conflicting reuse and skipped sequences reject. To demonstrate a smaller fixture value, delete the prior synthetic session and create a new one with the chosen initial value; do not decrement an accepted total. This is lab integrity validation, not proof of honest human measurement.

The response's `own` is the newest accepted fixture receipt. The snapshot's `own_contribution_sequence`, `own_minutes_at_cutoff`, and `own_accepted_at_cutoff` identify the receipt used in the released window. Clients must use those matching fields for comparison validation, not mix the newer `own.minutes` with older peers. A new session may return `pending` until the next fixed cutoff; the server does not backdate its receipt.

Every successful JSON session response has `environment: synthetic` and clear synthetic wording; successful deletion returns an empty 204 response. `snapshot.expires_at`, `cutoff`, day bounds, city, age, metric and coverage versions must all match the client context before display. On timeout/offline, an unexpired cached snapshot may be labeled with its age; after expiry, suppress it and show unavailable. A 410 closes the session; a 429 supplies a retry delay; a 503 confirms no successful update. No automatic creation loop after a 410 or user stop.

## Schema and storage protections

Mutations accept exactly documented fields, typed integers (not booleans/floats), finite JSON, unique JSON keys, and at most 2,048 bytes. Prohibited extra fields such as text, username, birth date, location, real-duration names, or environment overrides reject before persistence. Errors never echo payloads or tokens. No access/request-body logs are emitted by the application; run the optional ASGI server with access logging disabled. Browser-origin and query-filter requests are denied; there is no CORS enablement.

SQLite mutations are serialized by a process lock and database transactions. Foreign-key cascades remove contributions/snapshots on deletion. Cleanup commits independently of rejected operations, so an expired-token error cannot roll back expiry. File-backed lab storage uses WAL; it contains only synthetic fixtures and hashed credentials, not production personal data. Unknown database schema versions fail instead of silently downgrading. Multi-process deployment is not validated; use one local worker.

## Run locally

From the repository root:

```bash
python3 -m unittest discover -s server/tests -v
python3 -m pip install -r server/requirements-run.txt
python3 -m uvicorn server.moth_compare:app --host 127.0.0.1 --port 8765 --workers 1 --no-access-log --no-proxy-headers --http h11 --ws none
```

The domain and tests use the standard library. The optional runner is pinned to Uvicorn 0.55.0, verified as the current release on [PyPI](https://pypi.org/project/uvicorn/) on 2026-12-01. Transport verification must record the actual runner version. Binding loopback is mandatory for this lab; there is no public deployment/TLS configuration or production operational approval. Android may connect through `adb reverse tcp:8765 tcp:8765` or an emulator's host alias in the lab-only network configuration. Do not change the normal build's network manifest to exercise the lab.

## Validation evidence

`server/tests/test_comparison.py` exercises the create/read/update/delete flow through ASGI and domain boundaries; cutoff/self consistency; expiry; fixed-window caching; ties; sparse and privacy-suppressed scenarios; day rollover and DST; sequence/idempotency/rate validation; scoped credentials; token hashing; prohibited data; schema/size/header/JSON controls; deletion/update races; restart/schema handling; store-failure sanitization; and unconditional real-route denial. Test totals and independent review verdict are recorded in the implementation ledger after review.

No synthetic scenario establishes real user-level privacy, true age/residence, measurement accuracy, scale, battery efficiency, or behavioral benefit. Offline/stale client display is separately verified by client tests/device review. No server load/performance result is claimed here.

The Android HTTP/JSON/elapsed-clock transport cases executed against the loopback service on API 30, API 36 and API 35 with 16 KiB pages. In expanded run `46704463819`, all three direct transport methods and the same-turn Run/Stop method passed on every image; two additional UI lifecycle methods failed before reaching Run. Those navigation fixtures were corrected by clearing prior owned notices and waiting for the real City destination. At that checkpoint, full live UI/lifecycle acceptance still required a corrected run; [TESTING.md](TESTING.md) records the later source-specific results, XML and screenshots. Host HTTP results are not substituted for Android execution, and no synthetic result enables a real cohort.

The subsequent run `46715336168` at `baf3df91` passed five of six lab methods on API 30 and API 35/16 KiB; the live UI/navigation method timed out. API 36 stopped at its appearance assertion before lab execution. The next correction explicitly drives pending Compose route disposal after Back before waiting for controller state, while retaining all freshness, stop and no-restart expectations. Its new bounded diagnostics identify future failed stages. The previous generic timeout does not prove which wait failed; corrected Android execution was still necessary at that checkpoint.

At `306fe908`, run `46723321337` passed all six Android transport and UI/controller lab methods on API 30 and API 35/16 KiB. This includes matching live contribution/cutoff updates, Stop, leaving and reopening the City screen without restart, background/age restriction and same-turn Run/Stop. The actual live and stopped Compose-root images were inspected independently; their scroll crops are distinct from full-window appearance evidence. API 36 stopped at its earlier appearance check, so its lab cases were unexecuted. This was a scoped historical result; all real intake and comparison activation remained disabled.

The current [run 46728111353](https://github.com/DecoyINDIA/Moth/actions/runs/46728111353) at `1f15812491db78e38dd753a49d4a539167808bf9` passes all six Android transport and UI/controller lab methods on **all three images**, including API 36 and the actual API 35/16 KiB image. The real activity, transport and disposal assertions remain unchanged; the source-specific raw XML, direct-phase transcripts and owned-app images are retained with independent reviews. Live updates, matching contribution/cutoff, sparse/expired suppression, explicit Stop, leaving without restart and background/age restriction are exercised with clearly synthetic fixtures. These results do not prove every delayed-I/O race or validate a real cohort; the earlier failed checkpoints above are retained.

## Real activation blockers

1. Verified qualified-feed metric and compatible coverage/version rules; measured app-time/manual/synthetic intervals never contribute.
2. Reviewed age/jurisdiction authorization, assurance and consent/withdrawal system; no reliance on client-declared age/city.
3. Formal disclosure design: user-level adjacency, bounded contributions, sensitivity, privacy accountant across releases/cohorts/days, private suppression, query/participation/deletion attacks, utility and residual risks.
4. Approved live cadence and placement validated for usefulness, disclosure, battery/network cost, comprehension and competitive harm.
5. Qualified legal and youth-safety review plus staged ethical evidence; teen cohorts require separate approval.
6. Production security/operations: TLS, access controls, provider/log/retention review, incident response, deletion and backup evidence, dependency audit and abuse/Sybil analysis.
7. Public deployment, production signing and store-submission authorization.

Keep all real comparisons disabled while any applicable item remains unresolved. If exact rank is indefensible, keep exact rank disabled; do not mislabel an approximate private statistic or synthetic fixture as an exact live production rank.
