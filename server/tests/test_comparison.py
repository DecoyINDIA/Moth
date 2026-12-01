import asyncio
import json
import os
import sqlite3
import tempfile
import unittest
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timedelta, timezone
from pathlib import Path
from unittest.mock import patch

from server.moth_compare import (
    ApiError, ComparisonLab, LabAsgiApp, LabConfig, comparison_day, decode_body, synthetic_band,
)

UTC = timezone.utc


class Clock:
    def __init__(self, value=datetime(2026, 12, 1, 12, 0, 1, tzinfo=UTC)):
        self.value = value

    def __call__(self):
        return self.value

    def advance(self, seconds):
        self.value += timedelta(seconds=seconds)


def enrollment(**changes):
    return {"city_id": "IN-BBSR", "age_band": "adult_18_24", "scenario": "normal", **changes}


async def request(app, method, path, body=None, token=None, raw=None, extra_headers=(), query=b""):
    headers = [(b"content-type", b"application/json")]
    if token is not None:
        headers.append((b"authorization", ("Bearer " + token).encode()))
    headers.extend(extra_headers)
    payload = raw if raw is not None else (json.dumps(body).encode() if body is not None else b"")
    messages = [{"type": "http.request", "body": payload, "more_body": False}]
    output = []

    async def receive():
        return messages.pop(0) if messages else {"type": "http.disconnect"}

    async def send(message):
        output.append(message)

    await app({"type": "http", "method": method, "path": path,
               "query_string": query, "headers": headers}, receive, send)
    return output[0]["status"], json.loads(output[1]["body"]) if output[1]["body"] else None, dict(output[0]["headers"])


class DomainTests(unittest.TestCase):
    def setUp(self):
        self.clock = Clock()
        self.lab = ComparisonLab(clock=self.clock)

    def tearDown(self):
        self.lab.close()

    def assertError(self, code, action):
        with self.assertRaises(ApiError) as context:
            action()
        self.assertEqual(code, context.exception.code)
        return context.exception

    def test_new_session_is_synthetic_pending_then_available_at_cutoff(self):
        initial = self.lab.create(enrollment())
        self.assertEqual("synthetic", initial["environment"])
        self.assertEqual("pending", initial["snapshot"]["status"])
        self.assertEqual(18, initial["own"]["minutes"])
        self.clock.advance(4)
        current = self.lab.get(initial["session_token"])
        self.assertEqual("available", current["snapshot"]["status"])
        self.assertEqual(1, current["snapshot"]["own_contribution_sequence"])
        self.assertEqual(initial["own"]["accepted_at"], current["snapshot"]["own_accepted_at_cutoff"])
        self.assertNotIn("session_token", current)
        self.assertNotIn("delete_token", current)

    def test_selected_initial_synthetic_minutes_are_honored(self):
        for minutes in (0, 1, 17, 720, 1440):
            with self.subTest(minutes=minutes):
                created = self.lab.create(enrollment(synthetic_minutes=minutes))
                self.assertEqual(minutes, created["own"]["minutes"])
                self.assertEqual(1, created["own"]["sequence"])

    def test_initial_synthetic_minutes_are_strict_and_day_bounded(self):
        for value in (True, 1.5, -1, "10", None):
            with self.subTest(value=value):
                self.assertError("INVALID_SCHEMA", lambda: self.lab.create(enrollment(synthetic_minutes=value)))
        self.assertError("INVALID_DURATION", lambda: self.lab.create(enrollment(synthetic_minutes=1441)))
        self.clock.value = datetime(2026, 3, 7, 17, tzinfo=UTC)
        self.assertError("INVALID_DURATION", lambda: self.lab.create(enrollment(city_id="US-NYC", synthetic_minutes=1381)))
        self.clock.value = datetime(2026, 10, 31, 17, tzinfo=UTC)
        self.assertEqual(1500, self.lab.create(enrollment(city_id="US-NYC", synthetic_minutes=1500))["own"]["minutes"])

    def test_repeated_queries_reuse_identical_snapshot(self):
        session = self.lab.create(enrollment())
        self.clock.advance(4)
        first = self.lab.get(session["session_token"])["snapshot"]
        self.clock.advance(1)
        second = self.lab.get(session["session_token"])["snapshot"]
        self.assertEqual(first, second)
        self.assertEqual(1, self.lab.db.execute("SELECT count(*) FROM snapshots").fetchone()[0])

    def test_current_self_is_not_mixed_into_old_snapshot(self):
        session = self.lab.create(enrollment())
        self.clock.advance(5)
        updated = self.lab.update(session["session_token"], {"sequence": 2, "synthetic_minutes": 22})
        self.assertEqual(22, updated["own"]["minutes"])
        self.assertEqual(18, updated["snapshot"]["own_minutes_at_cutoff"])
        self.assertEqual(1, updated["snapshot"]["own_contribution_sequence"])
        self.clock.advance(4)
        current = self.lab.get(session["session_token"])
        self.assertEqual(22, current["snapshot"]["own_minutes_at_cutoff"])

    def test_identical_latest_update_is_idempotent_and_conflict_is_rejected(self):
        session = self.lab.create(enrollment())
        token = session["session_token"]
        self.clock.advance(5)
        body = {"sequence": 2, "synthetic_minutes": 23}
        self.lab.update(token, body)
        self.lab.update(token, body)
        self.assertEqual(2, self.lab.db.execute("SELECT count(*) FROM contributions").fetchone()[0])
        self.assertError("SEQUENCE_CONFLICT", lambda: self.lab.update(token, {"sequence": 2, "synthetic_minutes": 24}))
        self.assertError("SEQUENCE_CONFLICT", lambda: self.lab.update(token, {"sequence": 4, "synthetic_minutes": 24}))

    def test_update_rate_limit_does_not_mutate(self):
        session = self.lab.create(enrollment())
        error = self.assertError("RATE_LIMITED", lambda: self.lab.update(session["session_token"], {
            "sequence": 2, "synthetic_minutes": 19,
        }))
        self.assertEqual(5, error.retry_after)
        self.assertEqual(1, self.lab.get(session["session_token"])["own"]["sequence"])

    def test_decreasing_or_impossible_duration_rejected(self):
        session = self.lab.create(enrollment())
        self.clock.advance(5)
        for value in (17, 1441):
            with self.subTest(value=value):
                self.assertError("INVALID_DURATION", lambda: self.lab.update(session["session_token"], {
                    "sequence": 2, "synthetic_minutes": value,
                }))

    def test_bool_float_negative_and_unknown_fields_are_not_numbers(self):
        session = self.lab.create(enrollment())
        for value in (True, 2.5, -1, "3", None):
            with self.subTest(value=value):
                self.assertError("INVALID_SCHEMA", lambda: self.lab.update(session["session_token"], {
                    "sequence": 2, "synthetic_minutes": value,
                }))
        self.assertError("INVALID_SCHEMA", lambda: self.lab.update(session["session_token"], {
            "sequence": 2, "synthetic_minutes": 20, "qualified_feed_minutes": 20,
        }))

    def test_prohibited_content_and_environment_fields_are_rejected(self):
        for field in ("username", "feed_text", "birthday", "latitude", "environment", "user_id", "proof"):
            with self.subTest(field=field):
                self.assertError("INVALID_SCHEMA", lambda: self.lab.create({**enrollment(), field: "private"}))
        self.assertEqual(0, self.lab.db.execute("SELECT count(*) FROM sessions").fetchone()[0])

    def test_invalid_age_city_or_scenario_cannot_enroll(self):
        for body in (enrollment(age_band="under_13"), enrollment(age_band="unknown"),
                     enrollment(city_id="arbitrary-city"), enrollment(scenario="real")):
            self.assertError("INVALID_SCENARIO", lambda: self.lab.create(body))

    def test_suppression_states_do_not_disclose_band(self):
        for scenario in ("sparse", "privacy_suppressed", "budget_exhausted"):
            with self.subTest(scenario=scenario):
                session = self.lab.create(enrollment(scenario=scenario))
                self.clock.advance(5)
                snapshot = self.lab.get(session["session_token"])["snapshot"]
                self.assertEqual(scenario, snapshot["status"])
                self.assertIsNone(snapshot["band"])
                self.assertNotIn("cohort_count", snapshot)
                self.assertNotIn("peers", snapshot)

    def test_separate_own_only_credentials(self):
        one = self.lab.create(enrollment())
        two = self.lab.create(enrollment(city_id="GB-LON"))
        self.assertEqual("IN-BBSR", self.lab.get(one["session_token"])["city_id"])
        self.assertEqual("GB-LON", self.lab.get(two["session_token"])["city_id"])
        self.assertError("UNAUTHORIZED", lambda: self.lab.get(one["delete_token"]))
        self.assertError("UNAUTHORIZED", lambda: self.lab.delete(one["session_token"]))

    def test_raw_tokens_are_not_stored(self):
        session = self.lab.create(enrollment())
        stored = "\n".join(self.lab.db.iterdump())
        self.assertNotIn(session["session_token"], stored)
        self.assertNotIn(session["delete_token"], stored)
        self.assertNotEqual(session["session_token"], session["delete_token"])
        self.assertEqual(43, len(session["session_token"]))

    def test_delete_is_idempotent_and_revokes_future_updates(self):
        session = self.lab.create(enrollment())
        self.lab.delete(session["delete_token"])
        self.lab.delete(session["delete_token"])
        self.assertError("SESSION_CLOSED", lambda: self.lab.get(session["session_token"]))
        self.assertError("SESSION_CLOSED", lambda: self.lab.update(session["session_token"], {
            "sequence": 2, "synthetic_minutes": 20,
        }))
        for table in ("sessions", "contributions", "snapshots"):
            self.assertEqual(0, self.lab.db.execute(f"SELECT count(*) FROM {table}").fetchone()[0])

    def test_expiry_cleans_records_even_when_get_is_rejected(self):
        session = self.lab.create(enrollment())
        self.clock.advance(3600)
        self.assertError("SESSION_CLOSED", lambda: self.lab.get(session["session_token"]))
        self.assertEqual(0, self.lab.db.execute("SELECT count(*) FROM contributions").fetchone()[0])
        self.lab.delete(session["delete_token"])

    def test_tombstones_expire(self):
        session = self.lab.create(enrollment())
        self.lab.delete(session["delete_token"])
        self.clock.advance(86400)
        self.lab.purge_expired()
        self.assertEqual(0, self.lab.db.execute("SELECT count(*) FROM tombstones").fetchone()[0])

    def test_snapshot_expiry_is_explicit_for_offline_client(self):
        session = self.lab.create(enrollment())
        self.clock.advance(4)
        snapshot = self.lab.get(session["session_token"])["snapshot"]
        cutoff = datetime.fromisoformat(snapshot["cutoff"].replace("Z", "+00:00"))
        expiry = datetime.fromisoformat(snapshot["expires_at"].replace("Z", "+00:00"))
        self.assertEqual(timedelta(seconds=15), expiry - cutoff)

    def test_server_clock_rollback_fails_without_new_contribution(self):
        session = self.lab.create(enrollment())
        self.clock.advance(-10)
        self.assertError("CLOCK_UNAVAILABLE", lambda: self.lab.get(session["session_token"]))

    def test_global_enrollment_limit_bounds_unauthenticated_work(self):
        lab = ComparisonLab(clock=self.clock, config=LabConfig(enrollment_per_minute=2))
        try:
            lab.create(enrollment())
            lab.create(enrollment())
            self.assertError("RATE_LIMITED", lambda: lab.create(enrollment()))
        finally:
            lab.close()

    def test_identical_racing_updates_have_one_effect(self):
        session = self.lab.create(enrollment())
        self.clock.advance(5)
        with ThreadPoolExecutor(max_workers=8) as pool:
            results = list(pool.map(lambda _: self.lab.update(session["session_token"], {
                "sequence": 2, "synthetic_minutes": 20,
            }), range(8)))
        self.assertTrue(all(value["own"]["sequence"] == 2 for value in results))
        self.assertEqual(2, self.lab.db.execute("SELECT count(*) FROM contributions").fetchone()[0])

    def test_update_delete_race_cannot_resurrect(self):
        session = self.lab.create(enrollment())
        self.clock.advance(5)

        def update():
            try:
                self.lab.update(session["session_token"], {"sequence": 2, "synthetic_minutes": 20})
            except ApiError as error:
                self.assertEqual("SESSION_CLOSED", error.code)

        with ThreadPoolExecutor(max_workers=2) as pool:
            futures = [pool.submit(update), pool.submit(self.lab.delete, session["delete_token"])]
            for future in futures:
                future.result()
        self.assertError("SESSION_CLOSED", lambda: self.lab.get(session["session_token"]))
        self.assertEqual(0, self.lab.db.execute("SELECT count(*) FROM contributions").fetchone()[0])

    def test_day_boundary_closes_session(self):
        self.clock.value = datetime(2026, 11, 30, 22, 29, 58, tzinfo=UTC)
        session = self.lab.create(enrollment())
        self.clock.advance(2)
        self.assertError("SESSION_CLOSED", lambda: self.lab.get(session["session_token"]))

    def test_ties_and_sparse_reference(self):
        self.assertEqual({"lower": 50, "upper": 60}, synthetic_band(18, [18] * 99))
        self.assertEqual({"lower": 90, "upper": 100}, synthetic_band(200, list(range(119))))
        self.assertIsNone(synthetic_band(18, list(range(98))))

    def test_calendar_day_handles_dst(self):
        spring = comparison_day(datetime(2026, 3, 7, 17, tzinfo=UTC), "America/New_York")
        autumn = comparison_day(datetime(2026, 10, 31, 17, tzinfo=UTC), "America/New_York")
        self.assertEqual(23 * 3600000, spring[1] - spring[0])
        self.assertEqual(25 * 3600000, autumn[1] - autumn[0])

    def test_restart_preserves_tokens_but_unknown_schema_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "lab.sqlite"
            lab = ComparisonLab(path, clock=self.clock)
            session = lab.create(enrollment())
            lab.close()
            reopened = ComparisonLab(path, clock=self.clock)
            self.assertEqual(18, reopened.get(session["session_token"])["own"]["minutes"])
            reopened.close()
            connection = sqlite3.connect(path)
            connection.execute("PRAGMA user_version=99")
            connection.close()
            with self.assertRaisesRegex(ValueError, "Unsupported"):
                ComparisonLab(path, clock=self.clock)


class AsgiTests(unittest.IsolatedAsyncioTestCase):
    def setUp(self):
        self.clock = Clock()
        self.lab = ComparisonLab(clock=self.clock)
        self.app = LabAsgiApp(self.lab)

    def tearDown(self):
        self.lab.close()

    async def test_http_create_get_update_delete_contract(self):
        status, initial, headers = await request(self.app, "POST", "/v1/lab/sessions", enrollment(synthetic_minutes=1))
        self.assertEqual(201, status)
        self.assertEqual(1, initial["own"]["minutes"])
        self.assertEqual(b"no-store", headers[b"cache-control"])
        self.clock.advance(5)
        status, updated, _ = await request(self.app, "PUT", "/v1/lab/me", {
            "sequence": 2, "synthetic_minutes": 22,
        }, token=initial["session_token"])
        self.assertEqual(200, status)
        self.assertEqual(22, updated["own"]["minutes"])
        status, body, _ = await request(self.app, "DELETE", "/v1/lab/me", token=initial["delete_token"])
        self.assertEqual((204, None), (status, body))
        status, body, _ = await request(self.app, "GET", "/v1/lab/me", token=initial["session_token"])
        self.assertEqual((410, "SESSION_CLOSED"), (status, body["error"]["code"]))

    async def test_real_routes_stay_gated_despite_environment_variable(self):
        with patch.dict(os.environ, {"MOTH_REAL_ENABLED": "true", "REAL_COMPARISON_ENABLED": "1"}):
            for path in ("/v1/real/sessions", "/v1/rank/day", "/v1/comparison"):
                for method in ("GET", "POST", "PUT", "DELETE"):
                    status, body, _ = await request(self.app, method, path, enrollment())
                    self.assertEqual((403, "REAL_RELEASE_GATED"), (status, body["error"]["code"]))
        self.assertEqual(0, self.lab.db.execute("SELECT count(*) FROM sessions").fetchone()[0])

    async def test_query_filters_and_browser_origin_rejected(self):
        status, body, _ = await request(self.app, "GET", "/v1/lab/me", query=b"city_id=GB-LON")
        self.assertEqual((400, "INVALID_QUERY"), (status, body["error"]["code"]))
        status, body, _ = await request(self.app, "POST", "/v1/lab/sessions", enrollment(),
                                        extra_headers=[(b"origin", b"https://example.com")])
        self.assertEqual((403, "ORIGIN_DENIED"), (status, body["error"]["code"]))

    async def test_duplicates_nonfinite_and_oversize_payloads_rejected(self):
        for raw, code, expected in (
            (b'{"city_id":"IN-BBSR","city_id":"GB-LON"}', "INVALID_JSON", 400),
            (b'{"value":NaN}', "INVALID_JSON", 400),
            (b"x" * 2049, "BODY_TOO_LARGE", 413),
        ):
            status, body, _ = await request(self.app, "POST", "/v1/lab/sessions", raw=raw)
            self.assertEqual((expected, code), (status, body["error"]["code"]))

    async def test_duplicate_auth_and_missing_auth_rejected(self):
        status, body, _ = await request(self.app, "GET", "/v1/lab/me")
        self.assertEqual(401, status)
        status, body, _ = await request(self.app, "GET", "/v1/lab/me", extra_headers=[
            (b"authorization", b"Bearer first"), (b"authorization", b"Bearer second"),
        ])
        self.assertEqual((400, "INVALID_HEADERS"), (status, body["error"]["code"]))

    async def test_method_and_route_contract(self):
        status, _, _ = await request(self.app, "POST", "/v1/lab/me", {})
        self.assertEqual(405, status)
        status, _, _ = await request(self.app, "GET", "/v1/lab/peer")
        self.assertEqual(404, status)
        status, health, _ = await request(self.app, "GET", "/health")
        self.assertEqual((200, "disabled"), (status, health["real_intake"]))

    async def test_denied_payload_is_not_echoed(self):
        canary = "DO_NOT_RECORD_PRIVATE_CONTENT"
        status, body, _ = await request(self.app, "POST", "/v1/lab/sessions", {**enrollment(), "feed_text": canary})
        self.assertEqual(400, status)
        self.assertNotIn(canary, json.dumps(body))
        self.assertNotIn(canary, "\n".join(self.lab.db.iterdump()))

    async def test_store_failure_is_sanitized(self):
        with patch.object(self.lab, "create", side_effect=sqlite3.OperationalError("secret payload")):
            status, body, _ = await request(self.app, "POST", "/v1/lab/sessions", enrollment())
        self.assertEqual(503, status)
        self.assertNotIn("secret", json.dumps(body))


if __name__ == "__main__":
    unittest.main()
