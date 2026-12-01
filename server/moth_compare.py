"""Standard-library domain + ASGI boundary for the synthetic comparison lab.

This module cannot authorize real measurement. It has no real intake route, no
production-enable setting, and no access to Android history. Never deploy it as
a production comparison service. See docs/COMPARISON.md.
"""

from __future__ import annotations

import asyncio
import hashlib
import json
import math
import re
import secrets
import sqlite3
import threading
from contextlib import contextmanager
from dataclasses import dataclass
from datetime import datetime, time, timedelta, timezone
from pathlib import Path
from typing import Any, Callable
from zoneinfo import ZoneInfo

UTC = timezone.utc
TOKEN_PATTERN = re.compile(r"^[A-Za-z0-9_-]{43}$")
AGES = frozenset({"age_13_15", "age_16_17", "adult_18_24", "adult_25_plus"})
SCENARIOS = frozenset({"normal", "sparse", "privacy_suppressed", "budget_exhausted"})
CITIES = {
    "IN-BBSR": ("Bhubaneswar", "Asia/Kolkata"),
    "GB-LON": ("London", "Europe/London"),
    "BR-SAO": ("São Paulo", "America/Sao_Paulo"),
    "PH-MNL": ("Manila", "Asia/Manila"),
    "MX-MEX": ("Mexico City", "America/Mexico_City"),
    "US-NYC": ("New York", "America/New_York"),
}


class ApiError(Exception):
    def __init__(self, status: int, code: str, message: str, retry_after: int | None = None):
        super().__init__(code)
        self.status, self.code, self.message, self.retry_after = status, code, message, retry_after


@dataclass(frozen=True)
class LabConfig:
    """Lab limits only. No option in this object enables real activity."""

    cadence_seconds: int = 5
    maximum_snapshot_age_seconds: int = 15
    session_ttl_seconds: int = 3600
    tombstone_ttl_seconds: int = 86400
    enrollment_per_minute: int = 30
    maximum_sessions: int = 1000

    def __post_init__(self) -> None:
        for value in self.__dict__.values():
            if type(value) is not int or value <= 0:
                raise ValueError("Lab limits must be positive integers")
        if not 1 <= self.cadence_seconds <= 900:
            raise ValueError("Lab cadence outside supported range")
        if not self.cadence_seconds <= self.maximum_snapshot_age_seconds <= 3600:
            raise ValueError("Invalid snapshot age")
        if not self.cadence_seconds <= self.session_ttl_seconds <= 86400:
            raise ValueError("Invalid lab session TTL")
        if self.tombstone_ttl_seconds > 172800:
            raise ValueError("Tombstones must expire within 48 hours")


def utc_now() -> datetime:
    return datetime.now(UTC)


def epoch_ms(value: datetime) -> int:
    if value.tzinfo is None:
        raise ValueError("Clock must be timezone-aware")
    return int(value.timestamp() * 1000)


def iso(value_ms: int) -> str:
    return datetime.fromtimestamp(value_ms / 1000, UTC).isoformat(timespec="milliseconds").replace("+00:00", "Z")


def comparison_day(now: datetime, zone_name: str) -> tuple[int, int, str]:
    """Proposed 04:00 city reset; calendar arithmetic preserves 23/25-hour days."""
    zone = ZoneInfo(zone_name)
    local = now.astimezone(zone)
    date = local.date() - timedelta(days=local.time() < time(4))
    start = datetime.combine(date, time(4), zone)
    end = datetime.combine(date + timedelta(days=1), time(4), zone)
    return epoch_ms(start), epoch_ms(end), date.isoformat()


def token_hash(token: str) -> str:
    if not isinstance(token, str) or TOKEN_PATTERN.fullmatch(token) is None:
        raise ApiError(401, "UNAUTHORIZED", "A valid scoped lab credential is required.")
    return hashlib.sha256(token.encode("ascii")).hexdigest()


def strict_fields(body: Any, fields: set[str], optional: frozenset[str] = frozenset()) -> dict[str, Any]:
    if type(body) is not dict or not fields <= set(body) or not set(body) <= fields | optional:
        raise ApiError(400, "INVALID_SCHEMA", "The request must contain exactly the documented fields.")
    return body


def nonnegative_integer(value: Any, label: str) -> int:
    if type(value) is not int or value < 0:
        raise ApiError(400, "INVALID_SCHEMA", f"{label} must be a non-negative integer.")
    return value


def synthetic_band(own_minutes: int, peer_minutes: list[int]) -> dict[str, int] | None:
    """Reference midrank, synthetic only. A rounded statistic is not privacy protection."""
    cohort = peer_minutes + [own_minutes]
    if len(cohort) < 100:
        return None
    smaller = sum(value < own_minutes for value in cohort)
    equal = sum(value == own_minutes for value in cohort)
    percentile = 100 * (smaller + equal / 2) / len(cohort)
    lower = min(90, int(percentile // 10) * 10)
    return {"lower": lower, "upper": lower + 10}


class ComparisonLab:
    """Serialized SQLite transactions; only generated scenario data is admitted."""

    def __init__(
        self,
        database: str | Path = ":memory:",
        clock: Callable[[], datetime] = utc_now,
        config: LabConfig = LabConfig(),
    ):
        self.clock, self.config = clock, config
        self.lock = threading.RLock()
        self.db = sqlite3.connect(str(database), check_same_thread=False, isolation_level="IMMEDIATE")
        self.db.row_factory = sqlite3.Row
        self.db.execute("PRAGMA foreign_keys=ON")
        self.db.execute("PRAGMA busy_timeout=5000")
        if self.db.execute("PRAGMA user_version").fetchone()[0] not in {0, 1}:
            self.db.close()
            raise ValueError("Unsupported lab database schema; do not downgrade it")
        if str(database) != ":memory:":
            self.db.execute("PRAGMA journal_mode=WAL")
        self.db.executescript("""
            CREATE TABLE IF NOT EXISTS sessions (
                access_hash TEXT PRIMARY KEY,
                delete_hash TEXT NOT NULL UNIQUE,
                city_id TEXT NOT NULL,
                age_band TEXT NOT NULL,
                scenario TEXT NOT NULL,
                day_start INTEGER NOT NULL,
                day_end INTEGER NOT NULL,
                created_at INTEGER NOT NULL,
                expires_at INTEGER NOT NULL
            );
            CREATE TABLE IF NOT EXISTS contributions (
                access_hash TEXT NOT NULL REFERENCES sessions(access_hash) ON DELETE CASCADE,
                sequence INTEGER NOT NULL,
                minutes INTEGER NOT NULL,
                accepted_at INTEGER NOT NULL,
                PRIMARY KEY (access_hash, sequence)
            );
            CREATE TABLE IF NOT EXISTS snapshots (
                access_hash TEXT PRIMARY KEY REFERENCES sessions(access_hash) ON DELETE CASCADE,
                cutoff INTEGER NOT NULL,
                json TEXT NOT NULL
            );
            CREATE TABLE IF NOT EXISTS tombstones (
                delete_hash TEXT PRIMARY KEY,
                access_hash TEXT NOT NULL UNIQUE,
                expires_at INTEGER NOT NULL
            );
            CREATE TABLE IF NOT EXISTS enrollments (
                minute INTEGER PRIMARY KEY,
                count INTEGER NOT NULL
            );
            PRAGMA user_version=1;
        """)

    def close(self) -> None:
        with self.lock:
            self.db.close()

    def _now(self) -> int:
        return epoch_ms(self.clock())

    @contextmanager
    def _transaction(self, now: int):
        with self.lock:
            # Expiry must persist even if the following operation is rejected.
            with self.db:
                self._expire(now)
            with self.db:
                yield

    def purge_expired(self) -> None:
        """Called by the ASGI lifespan sweeper and deterministic retention tests."""
        with self.lock, self.db:
            self._expire(self._now())

    def _retire(self, row: sqlite3.Row, now: int) -> None:
        self.db.execute(
            "INSERT OR REPLACE INTO tombstones VALUES (?, ?, ?)",
            (row["delete_hash"], row["access_hash"], now + self.config.tombstone_ttl_seconds * 1000),
        )
        self.db.execute("DELETE FROM sessions WHERE access_hash=?", (row["access_hash"],))

    def _expire(self, now: int) -> None:
        for row in self.db.execute("SELECT * FROM sessions WHERE expires_at<=?", (now,)).fetchall():
            self._retire(row, now)
        self.db.execute("DELETE FROM tombstones WHERE expires_at<=?", (now,))
        self.db.execute("DELETE FROM enrollments WHERE minute<?", (now // 60000 - 1,))

    def _session(self, access_hash: str) -> sqlite3.Row:
        row = self.db.execute("SELECT * FROM sessions WHERE access_hash=?", (access_hash,)).fetchone()
        if row is None:
            if self.db.execute("SELECT 1 FROM tombstones WHERE access_hash=?", (access_hash,)).fetchone():
                raise ApiError(410, "SESSION_CLOSED", "This synthetic session has expired or was deleted.")
            raise ApiError(401, "UNAUTHORIZED", "The scoped lab credential is invalid.")
        return row

    def create(self, body: Any) -> dict[str, Any]:
        body = strict_fields(body, {"city_id", "age_band", "scenario"}, frozenset({"synthetic_minutes"}))
        if any(type(body[key]) is not str for key in ("city_id", "age_band", "scenario")):
            raise ApiError(400, "INVALID_SCHEMA", "Scenario fields must be strings.")
        if body["city_id"] not in CITIES or body["age_band"] not in AGES or body["scenario"] not in SCENARIOS:
            raise ApiError(400, "INVALID_SCENARIO", "Choose a documented synthetic scenario.")
        now = self._now()
        start, end, _ = comparison_day(datetime.fromtimestamp(now / 1000, UTC), CITIES[body["city_id"]][1])
        initial_minutes = nonnegative_integer(body.get("synthetic_minutes", 18), "synthetic_minutes")
        if initial_minutes > (end - start) // 60000:
            raise ApiError(400, "INVALID_DURATION", "Synthetic duration must fit the comparison day.")
        access_token, delete_token = secrets.token_urlsafe(32), secrets.token_urlsafe(32)
        access_hash, delete_hash = token_hash(access_token), token_hash(delete_token)
        with self._transaction(now):
            minute = now // 60000
            count = self.db.execute("SELECT count FROM enrollments WHERE minute=?", (minute,)).fetchone()
            if count is not None and count[0] >= self.config.enrollment_per_minute:
                raise ApiError(429, "RATE_LIMITED", "The local lab enrollment limit was reached.", 60)
            if self.db.execute("SELECT COUNT(*) FROM sessions").fetchone()[0] >= self.config.maximum_sessions:
                raise ApiError(503, "LAB_CAPACITY", "The local lab is at capacity. Retry after sessions expire.")
            self.db.execute("INSERT INTO enrollments VALUES (?, 1) ON CONFLICT(minute) DO UPDATE SET count=count+1", (minute,))
            self.db.execute(
                "INSERT INTO sessions VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                (access_hash, delete_hash, body["city_id"], body["age_band"], body["scenario"], start, end,
                 now, min(end, now + self.config.session_ttl_seconds * 1000)),
            )
            # This initial number is a generated fixture, never a claimed observation.
            self.db.execute("INSERT INTO contributions VALUES (?, 1, ?, ?)", (access_hash, initial_minutes, now))
            response = self._view(self._session(access_hash), now)
        response.update(session_token=access_token, delete_token=delete_token)
        return response

    def get(self, token: str) -> dict[str, Any]:
        access_hash, now = token_hash(token), self._now()
        with self._transaction(now):
            return self._view(self._session(access_hash), now)

    def update(self, token: str, body: Any) -> dict[str, Any]:
        body = strict_fields(body, {"sequence", "synthetic_minutes"})
        sequence = nonnegative_integer(body["sequence"], "sequence")
        minutes = nonnegative_integer(body["synthetic_minutes"], "synthetic_minutes")
        access_hash, now = token_hash(token), self._now()
        with self._transaction(now):
            session = self._session(access_hash)
            current = self._current(access_hash)
            if sequence == current["sequence"] and minutes == current["minutes"]:
                return self._view(session, now)
            if sequence != current["sequence"] + 1:
                raise ApiError(409, "SEQUENCE_CONFLICT", "Use the next sequence or repeat the identical latest update.")
            if minutes < current["minutes"] or minutes > (session["day_end"] - session["day_start"]) // 60000:
                raise ApiError(400, "INVALID_DURATION", "Synthetic duration must be monotonic and fit the comparison day.")
            interval = self.config.cadence_seconds * 1000
            next_allowed = current["accepted_at"] + interval
            if now < next_allowed:
                raise ApiError(429, "RATE_LIMITED", "Wait for the next allowed synthetic update.", math.ceil((next_allowed - now) / 1000))
            self.db.execute("INSERT INTO contributions VALUES (?, ?, ?, ?)", (access_hash, sequence, minutes, now))
            return self._view(session, now)

    def delete(self, delete_token: str) -> None:
        delete_hash, now = token_hash(delete_token), self._now()
        with self._transaction(now):
            row = self.db.execute("SELECT * FROM sessions WHERE delete_hash=?", (delete_hash,)).fetchone()
            if row is not None:
                self._retire(row, now)
                return
            if self.db.execute("SELECT 1 FROM tombstones WHERE delete_hash=?", (delete_hash,)).fetchone():
                return
            raise ApiError(401, "UNAUTHORIZED", "A valid deletion-scoped lab credential is required.")

    def _current(self, access_hash: str) -> sqlite3.Row:
        return self.db.execute(
            "SELECT * FROM contributions WHERE access_hash=? ORDER BY sequence DESC LIMIT 1", (access_hash,),
        ).fetchone()

    def _view(self, session: sqlite3.Row, now: int) -> dict[str, Any]:
        if now < session["created_at"]:
            raise ApiError(503, "CLOCK_UNAVAILABLE", "The lab clock changed. Do not use a future snapshot.")
        own = self._current(session["access_hash"])
        label, zone = CITIES[session["city_id"]]
        return {
            "environment": "synthetic",
            "notice": "Synthetic lab data. No real users or measured activity.",
            "server_time": iso(now),
            "session_expires_at": iso(session["expires_at"]),
            "cadence_seconds": self.config.cadence_seconds,
            "maximum_snapshot_age_seconds": self.config.maximum_snapshot_age_seconds,
            "city_id": session["city_id"],
            "age_band": session["age_band"],
            "day": {"starts_at": iso(session["day_start"]), "ends_at": iso(session["day_end"]), "zone_id": zone},
            "own": {"sequence": own["sequence"], "minutes": own["minutes"], "accepted_at": iso(own["accepted_at"])},
            "snapshot": self._snapshot(session, label, now),
        }

    def _snapshot(self, session: sqlite3.Row, label: str, now: int) -> dict[str, Any]:
        interval = self.config.cadence_seconds * 1000
        cutoff = session["day_start"] + (now - session["day_start"]) // interval * interval
        cached = self.db.execute("SELECT * FROM snapshots WHERE access_hash=?", (session["access_hash"],)).fetchone()
        if cached is not None and cached["cutoff"] == cutoff:
            return json.loads(cached["json"])
        if cached is not None and cached["cutoff"] > cutoff:
            raise ApiError(503, "CLOCK_UNAVAILABLE", "The lab clock changed. Do not use a future snapshot.")
        own = self.db.execute(
            "SELECT * FROM contributions WHERE access_hash=? AND accepted_at<=? ORDER BY sequence DESC LIMIT 1",
            (session["access_hash"], cutoff),
        ).fetchone()
        scenario = session["scenario"]
        status = "pending" if own is None else ("available" if scenario == "normal" else scenario)
        band = None
        if status == "available":
            seed = int.from_bytes(hashlib.sha256(
                f"{session['city_id']}:{session['age_band']}:{session['day_start']}".encode()
            ).digest()[:2])
            peers = [(seed + index * 7) % 181 for index in range(119)]
            band = synthetic_band(own["minutes"], peers)
        snapshot = {
            "environment": "synthetic", "city_id": session["city_id"],
            "scope_label": f"{label} · synthetic participants", "age_band": session["age_band"],
            "coverage_version": 1, "metric_version": 1,
            "day_start": iso(session["day_start"]), "day_end": iso(session["day_end"]),
            "cutoff": iso(cutoff),
            "expires_at": iso(min(cutoff + self.config.maximum_snapshot_age_seconds * 1000,
                                  session["day_end"], session["expires_at"])),
            "status": status, "band": band,
            "own_contribution_sequence": own["sequence"] if own else None,
            "own_minutes_at_cutoff": own["minutes"] if own else None,
            "own_accepted_at_cutoff": iso(own["accepted_at"]) if own else None,
        }
        self.db.execute(
            "INSERT INTO snapshots VALUES (?, ?, ?) ON CONFLICT(access_hash) DO UPDATE SET cutoff=excluded.cutoff, json=excluded.json",
            (session["access_hash"], cutoff, json.dumps(snapshot, separators=(",", ":"))),
        )
        return snapshot


def decode_body(raw: bytes) -> Any:
    def object_pairs(pairs: list[tuple[str, Any]]) -> dict[str, Any]:
        result: dict[str, Any] = {}
        for key, value in pairs:
            if key in result:
                raise ValueError("Duplicate JSON key")
            result[key] = value
        return result

    def reject_constant(_: str) -> None:
        raise ValueError("Nonfinite JSON constant")

    try:
        return json.loads(raw.decode("utf-8"), object_pairs_hook=object_pairs, parse_constant=reject_constant)
    except (ValueError, UnicodeError, RecursionError):
        raise ApiError(400, "INVALID_JSON", "A valid, bounded JSON object is required.") from None


class LabAsgiApp:
    """Small ASGI adapter; bounded input, no access logs, no CORS, no real routes."""

    def __init__(self, lab: ComparisonLab):
        self.lab = lab

    async def _sweep(self) -> None:
        while True:
            await asyncio.sleep(30)
            try:
                await asyncio.to_thread(self.lab.purge_expired)
            except sqlite3.Error:
                # HTTP operations also attempt expiry and report store failure.
                # No raw request data, credentials, or SQLite details are logged.
                pass

    async def __call__(self, scope: dict, receive: Callable, send: Callable) -> None:
        if scope["type"] == "lifespan":
            sweep_task = None
            while True:
                message = await receive()
                if message["type"] == "lifespan.startup":
                    await asyncio.to_thread(self.lab.purge_expired)
                    sweep_task = asyncio.create_task(self._sweep())
                    await send({"type": "lifespan.startup.complete"})
                elif message["type"] == "lifespan.shutdown":
                    if sweep_task is not None:
                        sweep_task.cancel()
                        try:
                            await sweep_task
                        except asyncio.CancelledError:
                            pass
                    self.lab.close()
                    await send({"type": "lifespan.shutdown.complete"})
                    return
        if scope["type"] != "http":
            return
        status, payload, retry_after = 200, None, None
        try:
            path, method = scope.get("path", ""), scope.get("method", "GET").upper()
            # Deliberately no flag, config, environment variable or credential can open this boundary.
            if path.startswith(("/v1/real", "/v1/rank", "/v1/comparison")):
                raise ApiError(403, "REAL_RELEASE_GATED", "Real comparison intake is not implemented or authorized.")
            if scope.get("query_string", b""):
                raise ApiError(400, "INVALID_QUERY", "This API does not accept query parameters or cohort filters.")
            header_pairs = [(name.lower(), value) for name, value in scope.get("headers", [])]
            if any(sum(name == candidate for name, _ in header_pairs) > 1
                   for candidate in (b"authorization", b"content-type", b"content-length", b"origin")):
                raise ApiError(400, "INVALID_HEADERS", "Duplicate security-relevant headers are not accepted.")
            headers = dict(header_pairs)
            if b"origin" in headers:
                raise ApiError(403, "ORIGIN_DENIED", "Browser-origin requests are not supported by this local lab.")
            if path == "/health" and method == "GET":
                payload = {"status": "ok", "environment": "synthetic", "real_intake": "disabled"}
            elif path not in {"/v1/lab/sessions", "/v1/lab/me"}:
                raise ApiError(404, "NOT_FOUND", "No such lab route.")
            else:
                allowed = {"POST"} if path == "/v1/lab/sessions" else {"GET", "PUT", "DELETE"}
                if method not in allowed:
                    raise ApiError(405, "METHOD_NOT_ALLOWED", "Use the documented method for this lab route.")
                raw = bytearray()
                if method in {"POST", "PUT"}:
                    if headers.get(b"content-type", b"").split(b";")[0].strip().lower() != b"application/json":
                        raise ApiError(415, "CONTENT_TYPE_REQUIRED", "Use application/json.")
                    if b"content-length" in headers:
                        try:
                            length = int(headers[b"content-length"])
                        except ValueError:
                            raise ApiError(400, "INVALID_HEADERS", "Invalid content length.") from None
                        if length < 0 or length > 2048:
                            raise ApiError(413, "BODY_TOO_LARGE", "The lab request limit is 2048 bytes.")
                    while True:
                        message = await receive()
                        if message["type"] == "http.disconnect":
                            return
                        raw.extend(message.get("body", b""))
                        if len(raw) > 2048:
                            raise ApiError(413, "BODY_TOO_LARGE", "The lab request limit is 2048 bytes.")
                        if not message.get("more_body", False):
                            break
                body = decode_body(bytes(raw)) if raw else None
                if path == "/v1/lab/sessions":
                    payload, status = await asyncio.to_thread(self.lab.create, body), 201
                else:
                    authorization = headers.get(b"authorization", b"")
                    try:
                        scheme, token = authorization.decode("ascii").split(" ", 1)
                    except (UnicodeError, ValueError):
                        raise ApiError(401, "UNAUTHORIZED", "A scoped Bearer lab credential is required.") from None
                    if scheme != "Bearer":
                        raise ApiError(401, "UNAUTHORIZED", "Use a scoped Bearer lab credential.")
                    if method == "GET":
                        payload = await asyncio.to_thread(self.lab.get, token)
                    elif method == "PUT":
                        payload = await asyncio.to_thread(self.lab.update, token, body)
                    else:
                        await asyncio.to_thread(self.lab.delete, token)
                        status = 204
        except ApiError as error:
            status, retry_after = error.status, error.retry_after
            payload = {"environment": "synthetic", "error": {"code": error.code, "message": error.message}}
            if retry_after is not None:
                payload["error"]["retry_after_seconds"] = retry_after
        except sqlite3.Error:
            status, payload = 503, {"environment": "synthetic", "error": {
                "code": "STORE_UNAVAILABLE", "message": "The local lab store is unavailable. No update was confirmed.",
            }}
        response = b"" if status == 204 else json.dumps(payload, separators=(",", ":"), ensure_ascii=False).encode("utf-8")
        headers = [(b"content-type", b"application/json; charset=utf-8"),
                   (b"cache-control", b"no-store"), (b"x-content-type-options", b"nosniff")]
        if retry_after is not None:
            headers.append((b"retry-after", str(retry_after).encode()))
        await send({"type": "http.response.start", "status": status, "headers": headers})
        await send({"type": "http.response.body", "body": response})


def create_app(database: str | Path = ":memory:") -> LabAsgiApp:
    return LabAsgiApp(ComparisonLab(database))


app = create_app()
