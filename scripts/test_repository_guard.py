"""Negative controls for the single owned-window Android-test capture exception.

Each case runs the real guard in its own temporary, minimal repository fixture. No
canonical source is changed, no Android API is executed, and no real credential is
used. These checks establish the source-pattern boundary, not a privacy certification.
"""
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import unittest


ROOT = Path(__file__).resolve().parents[1]
APPROVED_CAPTURE = Path(
    "app/src/androidTest/kotlin/com/moth/app/MothAppearanceInstrumentedTest.kt"
)


class RepositoryGuardCaptureTest(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory(prefix="moth-guard-test-")
        self.addCleanup(temporary.cleanup)
        self.fixture = Path(temporary.name)
        for relative in (
            Path("scripts/check_repository.py"),
            Path("app/src/main/AndroidManifest.xml"),
            Path("app/src/main/res/xml/moth_observation_service.xml"),
            Path("app/src/main/res/values/observation_resources.xml"),
            Path("app/src/main/kotlin/com/moth/app/measurement/ObservationContracts.kt"),
            APPROVED_CAPTURE,
        ):
            destination = self.fixture / relative
            destination.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(ROOT / relative, destination)

    def run_guard(self):
        return subprocess.run(
            [sys.executable, str(self.fixture / "scripts/check_repository.py")],
            cwd=self.fixture,
            capture_output=True,
            text=True,
            timeout=10,
            check=False,
        )

    def add_source(self, relative, source):
        destination = self.fixture / relative
        destination.parent.mkdir(parents=True, exist_ok=True)
        destination.write_text(source, encoding="utf-8")

    def append_to_approved_test(self, source):
        destination = self.fixture / APPROVED_CAPTURE
        with destination.open("a", encoding="utf-8") as output:
            output.write("\n// Synthetic guard-negative-control source; never executed.\n")
            output.write(source + "\n")

    def assert_rejected(self, reason, relative):
        result = self.run_guard()
        self.assertEqual(1, result.returncode, result.stdout + result.stderr)
        self.assertIn(f"{reason}: {Path(relative).as_posix()}", result.stderr)

    def test_reviewed_owned_window_call_passes(self):
        result = self.run_guard()
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertIn("PASS:", result.stdout)

    def test_identical_call_in_product_source_is_rejected(self):
        relative = Path("app/src/main/kotlin/com/moth/app/GuardNegativeControl.kt")
        self.add_source(relative, "fun capture() = instrumentation.uiAutomation.takeScreenshot()\n")
        self.assert_rejected("Forbidden accessibility action", relative)

    def test_identical_call_in_another_instrumentation_file_is_rejected(self):
        relative = Path("app/src/androidTest/kotlin/com/moth/app/OtherCaptureTest.kt")
        self.add_source(relative, "fun capture() = instrumentation.uiAutomation.takeScreenshot()\n")
        self.assert_rejected("Forbidden accessibility action", relative)

    def test_service_screenshot_in_the_approved_file_is_rejected(self):
        self.append_to_approved_test("fun otherCapture() = service.takeScreenshot(display, executor, callback)")
        self.assert_rejected("Forbidden accessibility action", APPROVED_CAPTURE)

    def test_global_action_in_the_approved_file_is_rejected(self):
        self.append_to_approved_test("fun otherAction() = service.performGlobalAction(1)")
        self.assert_rejected("Forbidden accessibility action", APPROVED_CAPTURE)

    def test_gesture_in_the_approved_file_is_rejected(self):
        self.append_to_approved_test("fun otherGesture() = service.dispatchGesture(gesture, callback, handler)")
        self.assert_rejected("Forbidden accessibility action", APPROVED_CAPTURE)

    def test_a_second_identical_capture_in_the_approved_file_is_rejected(self):
        self.append_to_approved_test("fun duplicateCapture() = instrumentation.uiAutomation.takeScreenshot()")
        self.assert_rejected("Forbidden accessibility action", APPROVED_CAPTURE)

    def test_content_read_in_the_approved_file_is_rejected(self):
        self.append_to_approved_test("fun otherRead() = node.text")
        self.assert_rejected("Third-party content access", APPROVED_CAPTURE)

    def test_credential_pattern_in_the_approved_file_is_still_rejected(self):
        # Deliberately generated all-zero pattern, not a token or a committed secret literal.
        synthetic_pattern = "gh" + "p" + "_" + "0" * 32
        self.append_to_approved_test(f'val syntheticGuardPattern = "{synthetic_pattern}"')
        self.assert_rejected("Potential committed credential", APPROVED_CAPTURE)

    def git(self, *arguments):
        subprocess.run(["git", *arguments], cwd=self.fixture, capture_output=True, check=True, timeout=30)

    def test_tracked_signing_material_is_rejected(self):
        self.git("init", "-q")
        # An empty placeholder file, not a key: only the name and location are checked.
        for relative in ("signing/moth-tester.p12", "signing/tester-signing.properties", "other/release.jks"):
            self.add_source(Path(relative), "")
        self.git("add", "-A")
        result = self.run_guard()
        self.assertEqual(1, result.returncode, result.stdout + result.stderr)
        for relative in ("signing/moth-tester.p12", "signing/tester-signing.properties", "other/release.jks"):
            self.assertIn(f"Signing material is tracked: {relative}", result.stderr)

    def test_ignored_signing_material_passes(self):
        self.git("init", "-q")
        (self.fixture / ".gitignore").write_text("/signing/\n", encoding="utf-8")
        self.add_source(Path("signing/moth-tester.p12"), "")
        self.git("add", "-A")
        result = self.run_guard()
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)


if __name__ == "__main__":
    unittest.main()
