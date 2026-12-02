#!/usr/bin/env python3
"""Bounded observations of an owned disposable CI emulator, not a phone benchmark.

No installation, app-data reset, signing, screenshots, instrumentation or page-cache flush.
Run only after this same minified TEST-signed APK passed its separately recorded smoke.
Parser references (primary Android documentation/source, checked 2026-12-01):
https://developer.android.com/tools/dumpsys#meminfo
https://developer.android.com/tools/adb#am
https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-11.0.0_r48/core/java/android/app/ActivityThread.java
https://android.googlesource.com/platform/frameworks/base/+/ea4eb326cfc4a8221be5fdab9639d468c632aee2^2..ea4eb326cfc4a8221be5fdab9639d468c632aee2/
The legacy AOSP App Summary has a Pss(KB) column and TOTAL; newer source labels
TOTAL PSS and TOTAL RSS separately. Never substitute an RSS or unlabelled table total.
"""

import argparse
import datetime
import hashlib
import json
import math
import os
from pathlib import Path
import re
import statistics
import subprocess
import sys
import time

PACKAGE = "com.moth.app"
ACTIVITY = "com.moth.app.MainActivity"
SAMPLES = 30
IDLE_SECONDS = 2
COMMAND_SECONDS = 30
GLOBAL_SECONDS = 360
MAX_RAW_BYTES = 512 * 1024
REFERENCES = [
    "https://developer.android.com/tools/dumpsys#meminfo",
    "https://developer.android.com/tools/adb#am",
    "https://android.googlesource.com/platform/frameworks/base/+/refs/tags/android-11.0.0_r48/core/java/android/app/ActivityThread.java",
    "https://android.googlesource.com/platform/frameworks/base/+/ea4eb326cfc4a8221be5fdab9639d468c632aee2^2..ea4eb326cfc4a8221be5fdab9639d468c632aee2/",
]


def require(condition, message):
    if not condition:
        raise ValueError(message)


def component(value):
    parts = value.split("/")
    require(len(parts) == 2, "Invalid activity component")
    return parts[0], parts[0] + parts[1] if parts[1].startswith(".") else parts[1]


def parse_launch(raw):
    require(not re.search(r"\b(?:Error|Exception|Warning):", raw), "Launch reported an error or reused activity")
    require(re.findall(r"^Status: (.+)$", raw, re.M) == ["ok"], "Missing unique successful launch status")
    activities = re.findall(r"^Activity: (\S+)$", raw, re.M)
    require(len(activities) == 1 and component(activities[0]) == (PACKAGE, ACTIVITY), "Wrong launched activity")
    totals = re.findall(r"^TotalTime: ([0-9]+)$", raw, re.M)
    require(len(totals) == 1 and int(totals[0]) > 0, "Missing or ambiguous positive TotalTime")
    states = re.findall(r"^LaunchState: (.+)$", raw, re.M)
    require(not states or states == ["COLD"], "LaunchState was not process-cold")
    require(len(re.findall(r"^Complete\s*$", raw, re.M)) == 1, "Incomplete am start output")
    return int(totals[0])


def parse_pid(raw, absent=False):
    values = raw.split()
    if absent:
        require(not values, "Own app still has a PID after force-stop")
        return None
    require(len(values) == 1 and re.fullmatch(r"[1-9][0-9]*", values[0]), "Expected exactly one own app PID")
    return int(values[0])


def parse_resumed(raw):
    lines = [line for line in raw.splitlines()
             if re.search(r"\b(?:mResumedActivity:|topResumedActivity=)", line)]
    require(lines, "No resumed-activity evidence")
    for line in lines:
        matches = re.findall(r"\bu[0-9]+\s+([A-Za-z0-9_.]+/[A-Za-z0-9_.$]+)(?=\s|})", line)
        require(len(matches) == 1 and component(matches[0]) == (PACKAGE, ACTIVITY), "A different activity was resumed")


def parse_pss(raw, expected_pid, api):
    headers = re.findall(r"\*\* MEMINFO in pid ([0-9]+) \[([^\]]+)\] \*\*", raw)
    require(headers == [(str(expected_pid), PACKAGE)], "Memory report is not exclusively the exact own PID")
    require(len(re.findall(r"^\s*App Summary\s*$", raw, re.M)) == 1, "Missing or duplicate App Summary")
    summary = re.split(r"^\s*App Summary\s*$", raw, flags=re.M)[1]
    summary = re.split(r"^\s*(?:Objects|SQL|DATABASES)\b", summary, flags=re.M)[0]
    swap = r"(?:[ \t]+TOTAL SWAP (?:PSS|\(KB\)):[ \t]*[0-9]+)?"
    explicit = re.findall(r"^[ \t]*TOTAL PSS:[ \t]*([0-9]+)(?:[ \t]+TOTAL RSS:[ \t]*[0-9]+)?" + swap + r"[ \t]*$", summary, re.M)
    legacy = re.findall(r"^[ \t]*TOTAL:[ \t]*([0-9]+)" + swap + r"[ \t]*$", summary, re.M)
    if "TOTAL PSS:" in summary:
        require(len(explicit) == 1 and summary.count("TOTAL PSS:") == 1 and "TOTAL:" not in summary, "Ambiguous PSS total")
        value, kind = int(explicit[0]), "explicit_TOTAL_PSS"
    else:
        require(api == 30 and re.search(r"^\s*Pss\(KB\)\s*$", summary, re.M), "Unlabelled total is not a proven legacy PSS column")
        require("Rss(KB)" not in summary and len(legacy) == 1 and summary.count("TOTAL:") == 1,
                "Ambiguous legacy memory total")
        value, kind = int(legacy[0]), "legacy_Pss_KB_TOTAL"
    require(value > 0, "PSS must be positive for the live resumed process")
    return value, kind


def describe(values, p95=False):
    require(values, "No valid observations")
    ordered = sorted(values)
    result = {"n": len(values), "median": statistics.median(values), "minimum": ordered[0], "maximum": ordered[-1]}
    if p95:
        rank = math.ceil(0.95 * len(values))
        result.update(sample_p95_nearest_rank=ordered[rank - 1], sample_p95_rank=rank)
    return result


def write_json(path, value):
    path.write_text(json.dumps(value, indent=2) + "\n")


class Recorder:
    def __init__(self, root, serial):
        self.root, self.serial = root, serial
        self.started = time.monotonic()

    def remaining(self):
        remaining = GLOBAL_SECONDS - (time.monotonic() - self.started)
        require(remaining > 0, "Global observation deadline exceeded")
        return remaining

    def run(self, folder, name, argv, allowed=(0,)):
        folder.mkdir(parents=True, exist_ok=True)
        start = time.monotonic()
        stdout = folder / (name + ".stdout.txt")
        stderr = folder / (name + ".stderr.txt")
        timed_out = False
        with stdout.open("xb") as output, stderr.open("xb") as errors:
            try:
                result = subprocess.run(argv, stdout=output, stderr=errors,
                                        timeout=min(COMMAND_SECONDS, self.remaining()), check=False)
                code = result.returncode
            except subprocess.TimeoutExpired:
                timed_out, code = True, None
        record = {"argv": argv, "returncode": code, "timed_out": timed_out,
                  "host_elapsed_ms": round((time.monotonic() - start) * 1000, 3),
                  "stdout": str(stdout.relative_to(self.root)), "stderr": str(stderr.relative_to(self.root))}
        write_json(folder / (name + ".command.json"), record)
        require(not timed_out, name + " exceeded its command/global deadline")
        require(code in allowed, name + " returned an unsuccessful exit status")
        require(stdout.stat().st_size <= MAX_RAW_BYTES and stderr.stat().st_size <= MAX_RAW_BYTES,
                name + " produced unexpectedly large output")
        if "pidof" in argv:
            require(stderr.stat().st_size == 0, "PID query returned diagnostic errors; absence is unproven")
        return stdout.read_text(encoding="utf-8").replace("\r", "")

    def adb(self, folder, name, *args, allowed=(0,)):
        return self.run(folder, name, ["adb", "-s", self.serial, *args], allowed)

    def configuration(self, folder, prefix):
        values = {}
        for name, command in {
            "size": ("wm", "size"), "density": ("wm", "density"),
            "font_scale": ("settings", "get", "system", "font_scale"),
        }.items():
            values[name] = self.adb(folder, prefix + "-" + name, "shell", *command).strip()
        require(re.fullmatch(r"Physical size: [1-9][0-9]*x[1-9][0-9]*", values["size"]), "Expected restored physical display size without override")
        require(re.fullmatch(r"Physical density: [1-9][0-9]*", values["density"]), "Expected restored physical density without override")
        require(values["font_scale"] == "null" or float(values["font_scale"]) == 1.0, "Expected default font scale")
        return values


def collect(args):
    require(os.environ.get("GITHUB_ACTIONS") == "true" and os.environ.get("CI") == "true", "Only the explicitly owned disposable GitHub CI fixture is supported")
    require(re.fullmatch(r"[0-9a-f]{40}", args.source_sha), "Expected exact Git source SHA")
    require(re.fullmatch(r"emulator-[0-9]+", args.serial), "Only an emulator serial is allowed")
    require((args.expected_api, args.expected_image, args.expected_page_size) in {
        (30, "google_apis", 4096), (36, "google_apis", 4096), (35, "google_apis_ps16k", 16384)}, "Unreviewed emulator matrix case")
    output = Path(args.output)
    output.mkdir(parents=True, exist_ok=False)
    recorder = Recorder(output, args.serial)
    report = {"schema": 1, "source_sha": args.source_sha, "passed": False,
              "captured_at_utc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
              "requested_samples": SAMPLES, "idle_seconds": IDLE_SECONDS,
              "command_timeout_seconds": COMMAND_SECONDS, "global_timeout_seconds": GLOBAL_SECONDS,
              "scope": "Returning process-cold starts on a disposable CI emulator, retaining app data; no page-cache-cold, physical-device, frame-timing or Macrobenchmark claim.",
              "performance_budget_verdict": "NOT ASSESSED", "production_signing": False,
              "primary_parser_references": REFERENCES, "samples": [], "statistics": None}
    try:
        env = output / "environment"
        head = recorder.run(env, "git-head", ["git", "rev-parse", "HEAD"]).strip()
        require(head == args.source_sha, "Working checkout does not match supplied source SHA")
        require(recorder.adb(env, "state", "get-state").strip() == "device", "Emulator is not online")
        require(recorder.adb(env, "qemu", "shell", "getprop", "ro.kernel.qemu").strip() == "1", "Target is not an Android emulator")
        api = int(recorder.adb(env, "api", "shell", "getprop", "ro.build.version.sdk").strip())
        pages = int(recorder.adb(env, "pages", "shell", "getconf", "PAGE_SIZE").strip())
        abi = recorder.adb(env, "abi", "shell", "getprop", "ro.product.cpu.abi").strip()
        fingerprint = recorder.adb(env, "fingerprint", "shell", "getprop", "ro.build.fingerprint").strip()
        require(api == args.expected_api and pages == args.expected_page_size and abi == "x86_64", "Actual API/page-size/ABI differs from the selected matrix image")
        require(fingerprint and "\n" not in fingerprint, "Missing actual image fingerprint")
        avd = recorder.adb(env, "avd-name", "emu", "avd", "name").strip().splitlines()
        require(avd == ["test", "OK"], "Only the owned test AVD is supported")
        avd_file = Path(args.avd_config)
        require(avd_file.is_file() and avd_file.stat().st_size <= 32768, "Missing bounded AVD configuration")
        avd_bytes = avd_file.read_bytes()
        config_text = avd_bytes.decode()
        image = re.findall(r"^image\.sysdir\.1\s*=\s*(.+)$", config_text, re.M)
        require(len(image) == 1 and image[0].rstrip("/").endswith(
            f"system-images/android-{api}/{args.expected_image}/x86_64"), "AVD configuration does not select the expected system image")
        (env / "avd-config.ini").write_bytes(avd_bytes)
        config = recorder.configuration(env, "initial")
        smoke = Path(args.smoke_directory)
        signing = json.loads((smoke / "signing-status.json").read_text(encoding="utf-8"))
        require(signing.get("production_signing") is False and signing.get("debuggable") is False and
                signing.get("disposable_key") is True and signing.get("original_unsigned_preserved") is True,
                "Prior smoke did not establish the disposable non-debuggable signature")
        require((smoke / "launch-result.txt").read_text(encoding="utf-8").startswith("PASS:"), "The separate first-install minified smoke has not passed")
        apk = Path(args.apk)
        require(apk.is_file() and 0 < apk.stat().st_size <= 100 * 1024 * 1024, "Missing bounded existing TEST-signed APK")
        apk_sha = hashlib.sha256(apk.read_bytes()).hexdigest()
        require(any(line.split(maxsplit=1)[0] == apk_sha for line in (smoke / "hashes.sha256").read_text(encoding="utf-8").splitlines() if line.strip()), "APK does not match the prior minified smoke hash record")
        paths = recorder.adb(env, "package-path", "shell", "pm", "path", PACKAGE).strip().splitlines()
        require(len(paths) == 1 and re.fullmatch(r"package:/data/app/[A-Za-z0-9_./=+~\-]+/base\.apk", paths[0]), "Unexpected installed package paths")
        installed = recorder.adb(env, "installed-apk-sha256", "shell", "sha256sum", paths[0][8:]).split()
        require(len(installed) == 2 and installed[0] == apk_sha, "Installed APK bytes differ from the supplied TEST-signed APK")
        report["environment"] = {"api": api, "image": args.expected_image, "abi": abi,
            "page_size_bytes": pages, "fingerprint": fingerprint, "configuration": config,
            "avd_config_sha256": hashlib.sha256(avd_bytes).hexdigest(), "apk_sha256": apk_sha,
            "apk_bytes": apk.stat().st_size, "package": PACKAGE, "activity": ACTIVITY}
        for index in range(1, SAMPLES + 1):
            folder = output / "samples" / f"{index:02d}"
            sample = {"index": index, "passed": False}
            report["samples"].append(sample)
            try:
                recorder.adb(folder, "force-stop", "shell", "am", "force-stop", PACKAGE)
                parse_pid(recorder.adb(folder, "no-pid", "shell", "pidof", PACKAGE, allowed=(0, 1)), absent=True)
                launch = recorder.adb(folder, "launch", "shell", "am", "start", "-W", "-n", PACKAGE + "/" + ACTIVITY)
                sample["total_time_ms"] = parse_launch(launch)
                pid = parse_pid(recorder.adb(folder, "pid", "shell", "pidof", PACKAGE))
                require(recorder.remaining() > IDLE_SECONDS, "Insufficient time for the fixed idle interval")
                time.sleep(IDLE_SECONDS)
                parse_resumed(recorder.adb(folder, "resumed", "shell", "dumpsys", "activity", "activities", PACKAGE))
                require(parse_pid(recorder.adb(folder, "pid-before-memory", "shell", "pidof", PACKAGE)) == pid, "Process changed during stabilization")
                memory = recorder.adb(folder, "meminfo", "shell", "dumpsys", "meminfo", str(pid))
                pss, pss_format = parse_pss(memory, pid, api)
                require(parse_pid(recorder.adb(folder, "pid-after-memory", "shell", "pidof", PACKAGE)) == pid, "Process changed during memory capture")
                require(recorder.configuration(folder, "configuration") == config, "Emulator display/font configuration changed")
                sample.update(pid=pid, total_pss_kib=pss, pss_format=pss_format, passed=True)
            except Exception as failure:
                sample["error"] = type(failure).__name__ + ": " + str(failure)
                raise
            finally:
                write_json(folder / "sample.json", sample)
        require(hashlib.sha256(apk.read_bytes()).hexdigest() == apk_sha, "Supplied APK changed during observations")
        require(recorder.configuration(env, "final") == config, "Final configuration differs")
        require(recorder.remaining() > 0, "Observation deadline exceeded")
        report["statistics"] = {
            "am_start_total_time_ms": describe([s["total_time_ms"] for s in report["samples"]], p95=True),
            "idle_total_pss_kib": describe([s["total_pss_kib"] for s in report["samples"]]),
            "interpretation": "Descriptive sample statistics only; nearest-rank p95 is sorted sample ceil(0.95*n). No population tail estimate, stabilization guarantee or phone-budget pass."}
        report["passed"] = True
    except Exception as failure:
        report["error"] = type(failure).__name__ + ": " + str(failure)
    finally:
        report["completed_samples"] = sum(s["passed"] for s in report["samples"])
        report["host_elapsed_seconds"] = round(time.monotonic() - recorder.started, 3)
        write_json(output / "result.json", report)
    print(json.dumps({key: report[key] for key in ["passed", "requested_samples", "completed_samples", "statistics"]}, indent=2))
    return 0 if report["passed"] else 1


def self_test():
    import tempfile
    import unittest

    class ParserControls(unittest.TestCase):
        launch = "Status: ok\nLaunchState: COLD\nActivity: com.moth.app/.MainActivity\nTotalTime: 123\nComplete\n"
        header = "** MEMINFO in pid 123 [com.moth.app] **\n App Summary\n"

        def test_explicit_pss_does_not_select_rss(self):
            self.assertEqual((456, "explicit_TOTAL_PSS"), parse_pss(self.header + "Pss(KB) Rss(KB)\nTOTAL PSS: 456 TOTAL RSS: 987 TOTAL SWAP PSS: 0\n", 123, 36))

        def test_documented_legacy_pss(self):
            self.assertEqual((456, "legacy_Pss_KB_TOTAL"), parse_pss(self.header + "   Pss(KB)\n  TOTAL: 456 TOTAL SWAP PSS: 0\n", 123, 30))

        def test_rss_and_ambiguous_totals_are_rejected(self):
            for body in ["Rss(KB)\nTOTAL: 987", "TOTAL: 456", "Pss(KB) Rss(KB)\nTOTAL: 456", "Pss(KB)\nTOTAL: 456\nTOTAL: malformed", "TOTAL RSS: 987", "TOTAL PSS: 456\nTOTAL PSS: 457", "TOTAL PSS: 456 TOTAL PSS: 457", "TOTAL PSS: 456 unknown", "TOTAL PSS: 456\nTOTAL: 789"]:
                with self.subTest(body=body), self.assertRaises(ValueError):
                    parse_pss(self.header + body, 123, 30)

        def test_other_process_and_duplicate_reports_are_rejected(self):
            body = self.header + "TOTAL PSS: 456\n"
            for bad in [body.replace("pid 123", "pid 124"), body.replace(PACKAGE, "other.app"), body + body]:
                with self.subTest(raw=bad), self.assertRaises(ValueError):
                    parse_pss(bad, 123, 36)

        def test_successful_own_cold_launch(self):
            self.assertEqual(123, parse_launch(self.launch))

        def test_reused_wrong_incomplete_or_ambiguous_launch_rejected(self):
            for bad in [self.launch.replace("COLD", "HOT"), self.launch.replace(PACKAGE, "other.app"), self.launch.replace("Complete\n", ""), self.launch + "TotalTime: 99\n", "Warning: Activity not started\n" + self.launch]:
                with self.subTest(raw=bad), self.assertRaises(ValueError):
                    parse_launch(bad)

        def test_process_absence_and_unique_pid(self):
            self.assertIsNone(parse_pid("", absent=True))
            self.assertEqual(123, parse_pid("123\n"))
            for raw, absent in [("123", True), ("", False), ("123 456", False), ("error", False)]:
                with self.subTest(raw=raw), self.assertRaises(ValueError):
                    parse_pid(raw, absent)

        def test_resumed_activity_must_be_exact(self):
            parse_resumed("mResumedActivity: ActivityRecord{a u0 com.moth.app/.MainActivity t1}")
            with self.assertRaises(ValueError):
                parse_resumed("mResumedActivity: ActivityRecord{a u0 other.app/.MainActivity t1}")

        def test_nearest_rank_and_median_are_descriptive(self):
            self.assertEqual({"n": 30, "median": 15.5, "minimum": 1, "maximum": 30,
                              "sample_p95_nearest_rank": 29, "sample_p95_rank": 29}, describe(list(range(30, 0, -1)), True))

        def test_pid_query_error_does_not_prove_absence(self):
            with tempfile.TemporaryDirectory() as directory:
                root = Path(directory)
                runner = Recorder(root, "unused")
                with self.assertRaises(ValueError):
                    runner.run(root / "sample", "pid", [sys.executable, "-c", "import sys; sys.stderr.write('denied'); sys.exit(1)", "pidof"], allowed=(0, 1))

        def test_global_deadline_limits_a_command_and_retains_raw_output(self):
            with tempfile.TemporaryDirectory() as directory:
                root = Path(directory)
                runner = Recorder(root, "unused")
                runner.started -= GLOBAL_SECONDS - 0.1
                with self.assertRaises(ValueError):
                    runner.run(root / "sample", "bounded", [sys.executable, "-c", "import time; time.sleep(2)"])
                self.assertTrue(json.loads((root / "sample/bounded.command.json").read_text(encoding="utf-8"))["timed_out"])
                self.assertTrue((root / "sample/bounded.stdout.txt").exists())

    result = unittest.TextTestRunner(verbosity=2).run(unittest.defaultTestLoader.loadTestsFromTestCase(ParserControls))
    return 0 if result.wasSuccessful() else 1


def main():
    if sys.argv[1:] == ["--self-test"]:
        return self_test()
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--owned-ci-fixture", choices=["moth-disposable-avd"], required=True)
    parser.add_argument("--apk", required=True)
    parser.add_argument("--source-sha", required=True)
    parser.add_argument("--expected-api", type=int, required=True)
    parser.add_argument("--expected-image", required=True)
    parser.add_argument("--expected-page-size", type=int, required=True)
    parser.add_argument("--serial", default="emulator-5554")
    parser.add_argument("--avd-config", default=str(Path(os.environ.get("ANDROID_AVD_HOME", Path.home() / ".android/avd")) / "test.avd/config.ini"))
    parser.add_argument("--smoke-directory", default="artifacts/device/minified-smoke")
    parser.add_argument("--output", default="artifacts/device/performance")
    return collect(parser.parse_args())


if __name__ == "__main__":
    sys.exit(main())
