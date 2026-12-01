# Synthetic backend verification evidence

Run date: 2026-12-01. Implementer: research_privacy agent. Independent reviewer: root (review pending when this record was written).

- `python3 -m unittest discover -s server/tests -v`: **34 tests passed** after adding optional strictly validated initial synthetic minutes. Includes domain, ASGI, concurrency, expiry/deletion, malformed/prohibited fields, auth scope, snapshot cutoff consistency, DST and hard real-route rejection.
- A local Uvicorn **0.55.0** process using **h11 0.16.0**, **click 8.5.1**, loopback binding and disabled access/proxy logging was started for an actual HTTP smoke and terminated afterward. Health → synthetic creation → accepted update → later fixed-cutoff read → deletion → old-token 410 succeeded. A real `/v1/rank/day` request returned 403. No credentials or payloads were printed.
- Live HTTP responses were checked against the OpenAPI JSON Schema for creation, session response and typed errors using the environment's JSON Schema validator. Schemas accepted those actual responses.
- No server was publicly deployed; no real participants/data were used. No latency, scale, privacy guarantee, age-assurance, teen-safety or production-readiness claim follows from these checks.

Changes after this record require proportional revalidation. The implementation ledger records the final reviewed task commit and independent verdict.
