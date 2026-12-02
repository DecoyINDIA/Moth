#!/usr/bin/env bash
set -euo pipefail
mkdir -p artifacts/device
moth_lab_pid=''
moth_test_key="$RUNNER_TEMP/moth-release-smoke-test.p12"
moth_test_signed="$RUNNER_TEMP/moth-release-smoke-TEST-ONLY.apk"
moth_appearance_changed=false
moth_original_size_override=''
moth_original_density_override=''
moth_original_font_scale=''
restore_appearance_configuration() {
  if [ "$moth_appearance_changed" != true ]; then return 0; fi
  if [ -n "$moth_original_size_override" ]; then
    adb shell wm size "$moth_original_size_override" > /dev/null || return 1
  else
    adb shell wm size reset > /dev/null || return 1
  fi
  if [ -n "$moth_original_density_override" ]; then
    adb shell wm density "$moth_original_density_override" > /dev/null || return 1
  else
    adb shell wm density reset > /dev/null || return 1
  fi
  if [ "$moth_original_font_scale" = null ]; then
    adb shell settings delete system font_scale > /dev/null || return 1
  else
    adb shell settings put system font_scale "$moth_original_font_scale" > /dev/null || return 1
  fi
  adb shell wm size | tr -d '\r' > artifacts/device/appearance/size-restored.txt || return 1
  adb shell wm density | tr -d '\r' > artifacts/device/appearance/density-restored.txt || return 1
  adb shell settings get system font_scale | tr -d '\r' > artifacts/device/appearance/font-restored.txt || return 1
  cmp artifacts/device/appearance/size-before.txt artifacts/device/appearance/size-restored.txt || return 1
  cmp artifacts/device/appearance/density-before.txt artifacts/device/appearance/density-restored.txt || return 1
  cmp artifacts/device/appearance/font-before.txt artifacts/device/appearance/font-restored.txt || return 1
  moth_appearance_changed=false
  printf 'PASS: original disposable AVD size, density and font settings restored.\n' > artifacts/device/appearance/restoration-result.txt
}
bound_diagnostic_file() {
  local moth_diag_file="$1"
  local moth_max_bytes=5242880
  local moth_keep_bytes=2097152
  local moth_size=0
  if [ ! -f "$moth_diag_file" ]; then return 0; fi
  moth_size=$(wc -c < "$moth_diag_file" 2>/dev/null || printf '0')
  moth_size="${moth_size//[[:space:]]/}"
  if [ "${moth_size:-0}" -gt "$moth_max_bytes" ]; then
    local moth_tmp="${moth_diag_file}.tmp"
    {
      head -c "$moth_keep_bytes" "$moth_diag_file"
      printf '\n\n--- TRUNCATED (%s bytes total; kept first %s and last %s bytes) ---\n\n' \
        "$moth_size" "$moth_keep_bytes" "$moth_keep_bytes"
      tail -c "$moth_keep_bytes" "$moth_diag_file"
    } > "$moth_tmp" 2>/dev/null && mv -f "$moth_tmp" "$moth_diag_file" || rm -f "$moth_tmp"
  fi
}
cleanup() {
  moth_exit_status=$?
  trap - EXIT
  if ! restore_appearance_configuration; then
    echo 'Failed to confirm restoration of the disposable AVD configuration.' >&2
    moth_exit_status=1
  fi
  adb logcat -d -t 1000 -v threadtime AndroidRuntime:E '*:S' > artifacts/device/android-runtime-tail.txt 2>&1 || true
  adb logcat -b crash -d -v threadtime > artifacts/device/crash-buffer-tail.txt 2>&1 || true
  bound_diagnostic_file artifacts/device/crash-buffer-tail.txt || true
  adb shell dumpsys dropbox --print SYSTEM_TOMBSTONE > artifacts/device/dropbox-tombstones.txt 2>&1 || true
  bound_diagnostic_file artifacts/device/dropbox-tombstones.txt || true
  adb shell dumpsys dropbox --print data_app_native_crash > artifacts/device/dropbox-native-crash.txt 2>&1 || true
  bound_diagnostic_file artifacts/device/dropbox-native-crash.txt || true
  adb reverse --remove tcp:8765 > /dev/null 2>&1 || true
  if [ -n "$moth_lab_pid" ]; then
    kill "$moth_lab_pid" 2> /dev/null || true
    wait "$moth_lab_pid" 2> /dev/null || true
  fi
  rm -f -- "$moth_test_key" "$moth_test_signed"
  unset MOTH_TEST_KEY_PASSWORD
  exit "$moth_exit_status"
}
trap cleanup EXIT

run_suite() {
  local moth_variant="$1"
  shift
  local moth_test_status=0
  # Previous results have already been copied; clear only generated report roots.
  rm -rf app/build/outputs/androidTest-results/connected app/build/reports/androidTests/connected
  ./gradlew "$@" --stacktrace --no-build-cache || moth_test_status=$?
  mkdir -p "artifacts/device/$moth_variant"
  # These disposable AVDs contain only owned fixtures. Preserve bounded native diagnostics
  # before another launch can clear logcat; an empty XML failure is not a diagnosed cause.
  adb logcat -b crash -d -v threadtime > "artifacts/device/$moth_variant/crash-buffer.txt" 2>&1 || true
  bound_diagnostic_file "artifacts/device/$moth_variant/crash-buffer.txt" || true
  adb shell dumpsys dropbox --print SYSTEM_TOMBSTONE > "artifacts/device/$moth_variant/dropbox-tombstones.txt" 2>&1 || true
  bound_diagnostic_file "artifacts/device/$moth_variant/dropbox-tombstones.txt" || true
  adb shell dumpsys dropbox --print data_app_native_crash > "artifacts/device/$moth_variant/dropbox-native-crash.txt" 2>&1 || true
  bound_diagnostic_file "artifacts/device/$moth_variant/dropbox-native-crash.txt" || true
  adb logcat -d -t 800 -v threadtime AndroidRuntime:E libc:F DEBUG:I '*:S' > "artifacts/device/$moth_variant/fatal-diagnostics.txt" 2>&1 || true
  MOTH_RESULT_VARIANT="$moth_variant" python3 - <<'PY'
from pathlib import Path
import os, shutil
destination = Path('artifacts/device') / os.environ['MOTH_RESULT_VARIANT']
source = Path('app/build/outputs/androidTest-results/connected')
for path in source.rglob('*.xml'):
    target = destination / 'xml' / path.relative_to(source)
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(path, target)
reports = Path('app/build/reports/androidTests/connected')
if reports.exists():
    shutil.copytree(reports, destination / 'reports', dirs_exist_ok=True)
PY
  return "$moth_test_status"
}

smoke_launch() {
  local moth_apk="$1"
  local moth_package="$2"
  local moth_output="$3"
  mkdir -p "$moth_output"
  # Fresh, owned test installation only; capture after confirming Moth is resumed.
  adb install -r "$moth_apk" > "$moth_output/install.txt"
  adb shell pm clear "$moth_package" > "$moth_output/reset.txt"
  adb shell am force-stop "$moth_package"
  adb logcat -c
  adb shell am start -W -n "$moth_package/com.moth.app.MainActivity" > "$moth_output/launch.txt"
  cat "$moth_output/launch.txt"
  grep -q '^Status: ok' "$moth_output/launch.txt"
  sleep 3
  adb shell pidof "$moth_package" > "$moth_output/process.txt"
  test -s "$moth_output/process.txt"
  adb shell dumpsys activity activities | sed -n '/mResumedActivity:/p;/topResumedActivity=/p' > "$moth_output/resumed-activity.txt"
  grep -F "$moth_package/" "$moth_output/resumed-activity.txt" | grep -Eq '(/|\.)MainActivity[ } ]'
  adb exec-out screencap -p > "$moth_output/moth-onboarding.png"
  test -s "$moth_output/moth-onboarding.png"
  adb logcat -d -t 1000 -v threadtime AndroidRuntime:E '*:S' > "$moth_output/launch-runtime.txt"
  if grep -Eq 'FATAL EXCEPTION|FATAL SIGNAL' "$moth_output/launch-runtime.txt"; then
    cat "$moth_output/launch-runtime.txt"
    return 1
  fi
  printf 'PASS: real MainActivity remained alive and resumed; no fatal AndroidRuntime entry in the bounded launch window.\n' > "$moth_output/launch-result.txt"
}

run_recovery_phase() {
  local moth_phase="$1"
  local moth_method="$2"
  local moth_stage="$3"
  local moth_phase_exit=0
  local moth_output="artifacts/device/recovery/$moth_phase"
  mkdir -p "$moth_output"
  # The same installed fixture survives across invocations; Gradle cannot reinstall it here.
  timeout 120 adb shell am instrument -w -r \
    -e class "com.moth.app.MothProcessRecoveryInstrumentedTest#$moth_method" \
    -e mothRecoveryPhase "$moth_phase" \
    -e mothRecoveryNonce "$MOTH_RECOVERY_NONCE" \
    -e mothSourceSha "$GITHUB_SHA" \
    com.moth.app.debug.test/androidx.test.runner.AndroidJUnitRunner \
    > "$moth_output/instrumentation.txt" 2>&1 || moth_phase_exit=$?
  MOTH_RECOVERY_PHASE="$moth_phase" MOTH_RECOVERY_METHOD="$moth_method" \
    MOTH_RECOVERY_STAGE="$moth_stage" MOTH_RECOVERY_EXIT="$moth_phase_exit" python3 - <<'PY'
from pathlib import Path
import json, os, re
phase = os.environ['MOTH_RECOVERY_PHASE']
destination = Path('artifacts/device/recovery') / phase
output = (destination / 'instrumentation.txt').read_text().replace('\r', '')
facts = dict(re.findall(r'^INSTRUMENTATION_STATUS: (moth_[a-z0-9_]+)=(.*)$', output, re.M))
checks = {
    'command_succeeded': os.environ['MOTH_RECOVERY_EXIT'] == '0',
    'one_junit_method_passed': bool(re.search(r'^OK\s*\(1 test\)\s*$', output, re.M)),
    'no_failure_marker': 'FAILURES!!!' not in output and 'INSTRUMENTATION_FAILED' not in output,
    'no_failed_test_status': not re.search(r'^INSTRUMENTATION_STATUS_CODE: -[1-9][0-9]*$', output, re.M),
    'completed_instrumentation': bool(re.search(r'^INSTRUMENTATION_CODE: -1\s*$', output, re.M)),
    'selected_class': set(re.findall(r'^INSTRUMENTATION_STATUS: class=(.*)$', output, re.M)) == {'com.moth.app.MothProcessRecoveryInstrumentedTest'},
    'selected_method': set(re.findall(r'^INSTRUMENTATION_STATUS: test=(.*)$', output, re.M)) == {os.environ['MOTH_RECOVERY_METHOD']},
    'phase_reported': facts.get('moth_recovery_stage') == os.environ['MOTH_RECOVERY_STAGE'],
    'owned_fixture': facts.get('moth_recovery_nonce') == os.environ['MOTH_RECOVERY_NONCE'],
    'source_revision': facts.get('moth_source_sha') == os.environ['GITHUB_SHA'],
}
result = {'phase': phase, 'method': os.environ['MOTH_RECOVERY_METHOD'],
          'checks': checks, 'facts': facts, 'passed': all(checks.values()),
          'scope': 'Actual replacement process after a durable paused fixture; no abrupt write or OEM-kill claim'}
(destination / 'result.json').write_text(json.dumps(result, indent=2) + '\n')
print(json.dumps(result, indent=2))
if not result['passed']:
    print(output[-16000:])
    raise SystemExit('The explicitly selected recovery phase did not pass.')
PY
}

stop_recovery_process() {
  local moth_after_phase="$1"
  local moth_output="artifacts/device/recovery/$moth_after_phase"
  # Record whether instrumentation already exited the process; never claim that force-stop
  # killed a process when it was already absent. A fresh invocation must still replace it.
  adb shell 'pidof com.moth.app.debug || true' > "$moth_output/before-force-stop-pids.txt"
  adb shell am force-stop com.moth.app.debug
  adb get-state | grep -qx device
  adb shell 'pidof com.moth.app.debug || true' | tr -d '\r\n' > "$moth_output/after-force-stop-pids.txt"
  test ! -s "$moth_output/after-force-stop-pids.txt"
  # A bounded, unobserved gap is required by the next phase's duration assertion.
  sleep 2
}

# Additional opt-in privacy cases use real, explicitly selected JUnit methods in fresh
# processes. Their nonce/source facts supplement (and do not replace) host APK hashes.
run_direct_case() {
  local moth_output="$1" moth_class="$2" moth_method="$3"
  local moth_result_key="$4" moth_result_value="$5" moth_nonce_key="$6" moth_nonce="$7"
  shift 7
  local moth_direct_exit=0
  mkdir -p "$moth_output"
  timeout 180 adb shell am instrument -w -r \
    -e class "$moth_class#$moth_method" -e mothSourceSha "$GITHUB_SHA" "$@" \
    com.moth.app.debug.test/androidx.test.runner.AndroidJUnitRunner \
    > "$moth_output/instrumentation.txt" 2>&1 || moth_direct_exit=$?
  MOTH_DIRECT_OUTPUT="$moth_output" MOTH_DIRECT_CLASS="$moth_class" MOTH_DIRECT_METHOD="$moth_method" \
    MOTH_DIRECT_RESULT_KEY="$moth_result_key" MOTH_DIRECT_RESULT_VALUE="$moth_result_value" \
    MOTH_DIRECT_NONCE_KEY="$moth_nonce_key" MOTH_DIRECT_NONCE="$moth_nonce" \
    MOTH_DIRECT_EXIT="$moth_direct_exit" python3 - <<'PY'
from pathlib import Path
import json, os, re
destination = Path(os.environ['MOTH_DIRECT_OUTPUT'])
output = (destination / 'instrumentation.txt').read_text().replace('\r', '')
facts = dict(re.findall(r'^INSTRUMENTATION_STATUS: (moth_[a-z0-9_]+)=(.*)$', output, re.M))
checks = {
    'command_succeeded': os.environ['MOTH_DIRECT_EXIT'] == '0',
    'one_junit_method_passed': bool(re.search(r'^OK\s*\(1 test\)\s*$', output, re.M)),
    'no_failure_marker': 'FAILURES!!!' not in output and 'INSTRUMENTATION_FAILED' not in output,
    'no_failed_test_status': not re.search(r'^INSTRUMENTATION_STATUS_CODE: -[1-9][0-9]*$', output, re.M),
    'completed_instrumentation': bool(re.search(r'^INSTRUMENTATION_CODE: -1\s*$', output, re.M)),
    'selected_class': set(re.findall(r'^INSTRUMENTATION_STATUS: class=(.*)$', output, re.M)) == {os.environ['MOTH_DIRECT_CLASS']},
    'selected_method': set(re.findall(r'^INSTRUMENTATION_STATUS: test=(.*)$', output, re.M)) == {os.environ['MOTH_DIRECT_METHOD']},
    'result_reported': facts.get(os.environ['MOTH_DIRECT_RESULT_KEY']) == os.environ['MOTH_DIRECT_RESULT_VALUE'],
    'owned_fixture': facts.get(os.environ['MOTH_DIRECT_NONCE_KEY']) == os.environ['MOTH_DIRECT_NONCE'],
    'source_revision': facts.get('moth_source_sha') == os.environ['GITHUB_SHA'],
}
result = {'class': os.environ['MOTH_DIRECT_CLASS'], 'method': os.environ['MOTH_DIRECT_METHOD'],
          'checks': checks, 'facts': facts, 'passed': all(checks.values())}
(destination / 'result.json').write_text(json.dumps(result, indent=2) + '\n')
print(json.dumps(result, indent=2))
if not result['passed']:
    print(output[-16000:])
    raise SystemExit('The explicitly selected isolated method did not pass.')
PY
}

stop_fixture_process() {
  local moth_output="$1"
  mkdir -p "$moth_output"
  adb shell 'pidof com.moth.app.debug || true' > "$moth_output/before-force-stop-pids.txt"
  adb shell am force-stop com.moth.app.debug
  adb get-state | grep -qx device
  adb shell 'pidof com.moth.app.debug || true' | tr -d '\r\n' > "$moth_output/after-force-stop-pids.txt"
  test ! -s "$moth_output/after-force-stop-pids.txt"
  sleep 2
}

"$ANDROID_HOME/emulator/emulator" -accel-check > artifacts/device/acceleration.txt 2>&1
"$ANDROID_HOME/emulator/emulator" -version > artifacts/device/emulator-version.txt 2>&1
moth_page_size="$(adb shell getconf PAGE_SIZE | tr -d '\r')"
moth_actual_api="$(adb shell getprop ro.build.version.sdk | tr -d '\r')"
{
  printf 'commit=%s\ncase=%s\nexpected_api=%s\nactual_api=%s\ntarget=%s\npage_size=%s\n' "$GITHUB_SHA" "$MOTH_DEVICE_CASE" "$MOTH_DEVICE_API" "$moth_actual_api" "$MOTH_DEVICE_TARGET" "$moth_page_size"
  adb shell getprop ro.build.fingerprint
  adb shell getprop ro.product.cpu.abi
} > artifacts/device/environment.txt
test "$moth_actual_api" = "$MOTH_DEVICE_API"
if [ -n "$MOTH_REQUIRED_PAGE_SIZE" ]; then
  test "$moth_page_size" = "$MOTH_REQUIRED_PAGE_SIZE"
fi

# Ordinary cases exclude the explicitly orchestrated process-recovery class.
run_suite local :app:connectedLocalDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.moth.app.MothControllerInstrumentedTest,com.moth.app.data.EncryptedHistoryInstrumentedTest,com.moth.app.ui.MothSafetyUiTest,com.moth.app.MothExportInstrumentedTest,com.moth.app.MothStorageFaultInstrumentedTest

# The three recovery phases use the same private test installation and generated fixture.
mkdir -p artifacts/device/recovery
adb install -r app/build/outputs/apk/local/debug/app-local-debug.apk > artifacts/device/recovery/install-app.txt
adb install -r app/build/outputs/apk/androidTest/local/debug/app-local-debug-androidTest.apk > artifacts/device/recovery/install-tests.txt
sha256sum app/build/outputs/apk/local/debug/app-local-debug.apk app/build/outputs/apk/androidTest/local/debug/app-local-debug-androidTest.apk > artifacts/device/recovery/tested-apks.sha256
export MOTH_RECOVERY_NONCE="$(python3 -c 'import secrets; print(secrets.token_hex(16))')"
run_recovery_phase prepare prepareDurableManualCheckpoint PREPARED
stop_recovery_process prepare
run_recovery_phase recover recoverCheckpointInNewProcess RECOVERED
stop_recovery_process recover
run_recovery_phase verify verifyIdempotenceAndCleanOwnedFixture CLEANED
unset MOTH_RECOVERY_NONCE

# Retention must expire in the original surviving process even when its real disk write
# fails. This isolated method creates its bounded, explicitly generated historic fixture.
stop_fixture_process artifacts/device/retention-expiry/before
moth_expiry_nonce="$(python3 -c 'import secrets; print(secrets.token_hex(24))')"
run_direct_case artifacts/device/retention-expiry \
  com.moth.app.MothRetentionExpiryInstrumentedTest \
  failedNaturalPruneHidesOnlyExpiredHistoryAndLocksUntilExplicitCleanup \
  moth_retention_expiry_result PASS moth_retention_expiry_nonce "$moth_expiry_nonce" \
  -e mothRetentionExpiryRun natural-prune-failure -e mothRetentionExpiryNonce "$moth_expiry_nonce"
unset moth_expiry_nonce

# Each mode starts from saved seven-day policy and generated encrypted history, then
# injects its own fault in a different cold process. No reinstall or clear between phases.
for moth_fault in corrupt missing empty io_directory history_parent_denied; do
  moth_settings_nonce="$(python3 -c 'import secrets; print(secrets.token_hex(24))')"
  for moth_phase_spec in \
    'prepare preparePolicyAndEncryptedHistory PREPARED' \
    'lock verifyUnreadableSettingsKeepHistoryClosed LOCKED' \
    'reset verifyColdLockAndExplicitReset CLEANED'; do
    read -r moth_phase moth_method moth_stage <<< "$moth_phase_spec"
    moth_settings_output="artifacts/device/settings-recovery/$moth_fault/$moth_phase"
    stop_fixture_process "$moth_settings_output/before"
    run_direct_case "$moth_settings_output" com.moth.app.MothSettingsRecoveryInstrumentedTest \
      "$moth_method" moth_settings_stage "$moth_stage" moth_settings_nonce "$moth_settings_nonce" \
      -e mothSettingsPhase "$moth_phase" -e mothSettingsFault "$moth_fault" -e mothSettingsNonce "$moth_settings_nonce"
  done
done
unset moth_settings_nonce
python3 - <<'PY'
from pathlib import Path
import json
root = Path('artifacts/device/settings-recovery')
facts = {}
for fault in ('corrupt', 'missing', 'empty', 'io_directory', 'history_parent_denied'):
    phases = [json.loads((root / fault / phase / 'result.json').read_text()) for phase in ('prepare', 'lock', 'reset')]
    assert all(phase['passed'] is True for phase in phases)
    rows = [phase['facts'] for phase in phases]
    for key in ('moth_settings_nonce', 'moth_source_sha', 'moth_original_history_sha256',
                'moth_original_preferences_sha256', 'moth_generated_expired_id', 'moth_generated_retained_id'):
        assert len({row[key] for row in rows}) == 1, (fault, key)
    assert all(row['moth_settings_fault'] == fault and row['moth_original_retention_days'] == '7' and
               row['moth_generated_fixture_only'] == 'true' for row in rows)
    starts = [int(row['moth_process_started_elapsed_ms']) for row in rows]
    assert starts[0] < starts[1] < starts[2], (fault, starts)
    assert rows[-1]['moth_final_storage_empty'] == 'true'
    if fault == 'history_parent_denied':
        for key in ('moth_history_eacces_verified', 'moth_history_metadata_errors_propagated',
                    'moth_history_parent_permissions_restored', 'moth_missing_policy_not_rewritten'):
            assert rows[1][key] == 'true', key
        assert rows[2]['moth_restored_access_cold_lock_verified'] == 'true'
    facts[fault] = {'passed': True, 'process_start_elapsed_ms': starts, 'phases': 3,
                    'scope': 'Generated aggregates; cold settings fault, closed retry and explicit reset'}
(root / 'result.json').write_text(json.dumps(facts, indent=2) + '\n')
PY

# Exercise the previously reviewed large-text navigation in an actual native window.
# This bounded configuration change is restricted to our recorded disposable API36 CI AVD.
if [ "$MOTH_DEVICE_CASE" = target-api36 ]; then
  test "${GITHUB_ACTIONS:-}" = true
  test "${GITHUB_REPOSITORY:-}" = DecoyINDIA/Moth
  test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = 36
  adb shell getprop ro.build.fingerprint | grep -q 'sdk_gphone'
  mkdir -p artifacts/device/appearance
  adb shell wm size | tr -d '\r' > artifacts/device/appearance/size-before.txt
  adb shell wm density | tr -d '\r' > artifacts/device/appearance/density-before.txt
  adb shell settings get system font_scale | tr -d '\r' > artifacts/device/appearance/font-before.txt
  moth_original_size_override="$(sed -n 's/^Override size: //p' artifacts/device/appearance/size-before.txt)"
  moth_original_density_override="$(sed -n 's/^Override density: //p' artifacts/device/appearance/density-before.txt)"
  moth_original_font_scale="$(cat artifacts/device/appearance/font-before.txt)"
  [[ -z "$moth_original_size_override" || "$moth_original_size_override" =~ ^[0-9]+x[0-9]+$ ]]
  [[ -z "$moth_original_density_override" || "$moth_original_density_override" =~ ^[0-9]+$ ]]
  [[ "$moth_original_font_scale" = null || "$moth_original_font_scale" =~ ^[0-9]+([.][0-9]+)?$ ]]
  # Mark before the first mutation so even a partially applied configuration is restored.
  moth_appearance_changed=true
  adb shell wm size 960x1920 > artifacts/device/appearance/set-size.txt
  adb shell wm density 480 > artifacts/device/appearance/set-density.txt
  adb shell settings put system font_scale 2.0 > artifacts/device/appearance/set-font.txt
  stop_fixture_process artifacts/device/appearance/before
  moth_appearance_nonce="$(python3 -c 'import secrets; print(secrets.token_hex(24))')"
  run_direct_case artifacts/device/appearance \
    com.moth.app.MothAppearanceInstrumentedTest narrowLargeTextNavigationAndNativeAppearanceRemainUsable \
    moth_appearance_result PASS moth_appearance_nonce "$moth_appearance_nonce" \
    -e mothAppearanceFixture owned-cold-avd -e mothAppearanceNonce "$moth_appearance_nonce"
  for moth_appearance_file in moth-appearance-dark.png moth-appearance-light.png appearance-metadata.json; do
    adb exec-out run-as com.moth.app.debug cat "cache/moth-appearance-evidence/$moth_appearance_file" > "artifacts/device/appearance/$moth_appearance_file"
  done
  python3 - <<'PY'
from pathlib import Path
import json
root = Path('artifacts/device/appearance')
result = json.loads((root / 'result.json').read_text())
facts = result['facts']
assert result['passed'] is True
assert facts['moth_appearance_api'] == '36' and facts['moth_appearance_width_dp'] == '320'
assert float(facts['moth_appearance_font_scale']) == 2.0
assert (root / 'appearance-metadata.json').stat().st_size <= 32_768
metadata = json.loads((root / 'appearance-metadata.json').read_text())
assert metadata['nonce'] == facts['moth_appearance_nonce'] and metadata['source_sha'] == facts['moth_source_sha']
assert metadata['package'] == 'com.moth.app.debug' and metadata['api'] == 36
assert len(metadata['captures']) == 2
for frame, expected in zip(metadata['captures'], ('DARK', 'LIGHT')):
    assert frame['appearance'] == expected and frame['width_dp'] == 320 and frame['font_scale'] == 2.0
    assert frame['appearance_light_status_bars'] == (expected == 'LIGHT')
    assert frame['appearance_light_navigation_bars'] == (expected == 'LIGHT')
    assert frame['file'] == 'moth-appearance-' + expected.lower() + '.png'
    image = root / frame['file']
    assert 8 < image.stat().st_size < 8 * 1024 * 1024 and image.read_bytes()[:8] == b'\x89PNG\r\n\x1a\n'
    assert len(frame['tabs']) == 4 and all(tab['width_dp'] >= 48 and tab['height_dp'] >= 48 for tab in frame['tabs'])
PY
  unset moth_appearance_nonce
  restore_appearance_configuration
fi

# Exercise the real Application, controller and Activity after the Compose fixtures.
# This is a fresh emulator containing only test installations, never user devices.
smoke_launch app/build/outputs/apk/local/debug/app-local-debug.apk com.moth.app.debug artifacts/device

# Start the synthetic, in-memory service only for this test process on loopback.
# No request/access logs, production intake, public bind, AVD data or keys are retained.
python3 -m venv "$RUNNER_TEMP/moth-lab-venv"
"$RUNNER_TEMP/moth-lab-venv/bin/python" -m pip install --disable-pip-version-check -r server/requirements-run.txt > artifacts/device/lab-runner-install.txt 2>&1
"$RUNNER_TEMP/moth-lab-venv/bin/python" -m pip list --format=json > artifacts/device/lab-runner-versions.json
"$RUNNER_TEMP/moth-lab-venv/bin/python" -m uvicorn server.moth_compare:app --host 127.0.0.1 --port 8765 --workers 1 --no-access-log --no-proxy-headers --http h11 --ws none > artifacts/device/lab-server.txt 2>&1 &
moth_lab_pid=$!
python3 - <<'PY'
from pathlib import Path
import json, time, urllib.request
for attempt in range(30):
    try:
        with urllib.request.urlopen('http://127.0.0.1:8765/health', timeout=1) as response:
            health = json.load(response)
        if health != {'status': 'ok', 'environment': 'synthetic', 'real_intake': 'disabled'}:
            raise SystemExit('The loopback service did not report the closed real-intake boundary.')
        Path('artifacts/device/lab-health.json').write_text(json.dumps(health) + '\n')
        break
    except OSError:
        time.sleep(0.2)
else:
    raise SystemExit('The loopback synthetic service did not become ready.')
PY
adb reverse tcp:8765 tcp:8765 > artifacts/device/lab-reverse.txt
# Filter out common local-only manifest tests from the deliberately networked lab variant.
run_suite lab :app:connectedLabDebugAndroidTest \
  -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true \
  -Pandroid.testInstrumentationRunnerArguments.class=com.moth.app.network.ComparisonLabInstrumentedTest,com.moth.app.MothComparisonLifecycleInstrumentedTest
mkdir -p artifacts/device/lab/ui
for moth_image in moth-lab-live.png moth-lab-stopped.png; do
  # Only these named own-Compose screenshots are collected, never arbitrary app-private files.
  adb exec-out run-as com.moth.app.lab.debug cat "cache/moth-test-evidence/$moth_image" > "artifacts/device/lab/ui/$moth_image"
done
python3 - <<'PY'
from pathlib import Path
for name in ('moth-lab-live.png', 'moth-lab-stopped.png'):
    image = Path('artifacts/device/lab/ui') / name
    assert 8 < image.stat().st_size < 8 * 1024 * 1024
    assert image.read_bytes()[:8] == b'\x89PNG\r\n\x1a\n'
PY
sha256sum app/build/outputs/apk/local/debug/app-local-debug.apk app/build/outputs/apk/androidTest/local/debug/app-local-debug-androidTest.apk app/build/outputs/apk/lab/debug/app-lab-debug.apk app/build/outputs/apk/androidTest/lab/debug/app-lab-debug-androidTest.apk > artifacts/device/tested-apks.sha256
printf 'PASS: six filtered lab transport and UI/controller lifecycle cases completed against the loopback synthetic service.\n' > artifacts/device/lab-result.txt

# Verify R8/native startup using a disposable TEST signature, never production signing.
./gradlew :app:assembleLocalRelease --stacktrace --no-build-cache
moth_unsigned_apk=app/build/outputs/apk/local/release/app-local-release-unsigned.apk
moth_build_tools="$ANDROID_HOME/build-tools/36.0.0"
mkdir -p artifacts/device/minified-smoke
test -s app/build/outputs/mapping/localRelease/mapping.txt
sha256sum "$moth_unsigned_apk" > artifacts/device/minified-smoke/unsigned-before.sha256
if "$moth_build_tools/apksigner" verify "$moth_unsigned_apk" > artifacts/device/minified-smoke/unsigned-signature-check.txt 2>&1; then
  echo 'Expected the original release APK to remain unsigned.' >&2
  exit 1
fi
"$moth_build_tools/zipalign" -c -P 16 4 "$moth_unsigned_apk" > artifacts/device/minified-smoke/unsigned-alignment.txt
umask 077
export MOTH_TEST_KEY_PASSWORD="$(python3 -c 'import secrets; print(secrets.token_hex(32))')"
keytool -genkeypair -noprompt -storetype PKCS12 -keystore "$moth_test_key" -alias moth-test-only -dname 'CN=Moth TEST ONLY ephemeral CI key' -keyalg RSA -keysize 2048 -validity 1 -storepass:env MOTH_TEST_KEY_PASSWORD -keypass:env MOTH_TEST_KEY_PASSWORD > artifacts/device/minified-smoke/test-key-generation.txt 2>&1
"$moth_build_tools/apksigner" sign --ks "$moth_test_key" --ks-key-alias moth-test-only --ks-pass env:MOTH_TEST_KEY_PASSWORD --key-pass env:MOTH_TEST_KEY_PASSWORD --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true --v4-signing-enabled false --out "$moth_test_signed" "$moth_unsigned_apk"
rm -f -- "$moth_test_key"
unset MOTH_TEST_KEY_PASSWORD
"$moth_build_tools/apksigner" verify --verbose --print-certs "$moth_test_signed" > artifacts/device/minified-smoke/test-signature.txt
"$moth_build_tools/zipalign" -c -P 16 4 "$moth_test_signed" > artifacts/device/minified-smoke/test-signed-alignment.txt
sha256sum --check artifacts/device/minified-smoke/unsigned-before.sha256 > artifacts/device/minified-smoke/unsigned-preserved.txt
sha256sum "$moth_unsigned_apk" "$moth_test_signed" app/build/outputs/mapping/localRelease/mapping.txt > artifacts/device/minified-smoke/hashes.sha256
"$moth_build_tools/aapt2" dump badging "$moth_test_signed" > artifacts/device/minified-smoke/badging.txt
if grep -q '^application-debuggable' artifacts/device/minified-smoke/badging.txt; then
  echo 'Expected a non-debuggable minified build.' >&2
  exit 1
fi
printf '{"purpose":"TEST-only minified startup smoke","variant":"localRelease","production_signing":false,"store_submission":false,"disposable_key":true,"key_uploaded":false,"apk_uploaded":false,"original_unsigned_preserved":true,"debuggable":false,"signature_verification_report":"test-signature.txt"}\n' > artifacts/device/minified-smoke/signing-status.json
smoke_launch "$moth_test_signed" com.moth.app artifacts/device/minified-smoke

# Returning process-cold observations retain this owned installation's app data.
# TotalTime and idle PSS are descriptive emulator samples, not phone-budget approval.
python3 scripts/collect_emulator_observations.py \
  --owned-ci-fixture moth-disposable-avd \
  --apk "$moth_test_signed" \
  --source-sha "$GITHUB_SHA" \
  --expected-api "$MOTH_DEVICE_API" \
  --expected-image "$MOTH_DEVICE_TARGET" \
  --expected-page-size "${MOTH_REQUIRED_PAGE_SIZE:-4096}"
