#!/usr/bin/env python3
"""Release-boundary checks. This is one gate, not a privacy or safety certification."""
from pathlib import Path
import argparse
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument('--merged', action='store_true', help='Also require generated local variant manifests and inspect all of them')
args = parser.parse_args()
errors = []
manifest = ET.parse(ROOT / 'app/src/main/AndroidManifest.xml').getroot()
ANDROID = '{http://schemas.android.com/apk/res/android}'
permissions = {n.attrib[ANDROID + 'name'] for n in manifest if n.tag.startswith('uses-permission')}
for permission in permissions:
    if permission in {
        'android.permission.INTERNET', 'android.permission.ACCESS_FINE_LOCATION',
        'android.permission.ACCESS_COARSE_LOCATION', 'android.permission.READ_CONTACTS',
        'android.permission.RECORD_AUDIO', 'android.permission.CAMERA',
        'android.permission.QUERY_ALL_PACKAGES', 'android.permission.READ_SMS',
    }:
        errors.append('Forbidden local-build permission: ' + permission)
app = manifest.find('application')
if app.attrib.get(ANDROID + 'allowBackup') != 'false':
    errors.append('Backups must remain disabled.')
if app.attrib.get(ANDROID + 'usesCleartextTraffic') != 'false':
    errors.append('Default cleartext transport must remain disabled.')
service = next((node for node in app.findall('service')
                if node.attrib.get(ANDROID + 'name') == '.measurement.MothObservationService'), None)
if service is None or service.attrib.get(ANDROID + 'permission') != 'android.permission.BIND_ACCESSIBILITY_SERVICE' or \
        service.attrib.get(ANDROID + 'enabled') != '@bool/moth_observation_service_enabled':
    errors.append('Observation service must remain signature-protected and controlled by its disabled resource.')
if service is not None:
    metadata = [node for node in service.findall('meta-data') if node.attrib.get(ANDROID + 'name') == 'android.accessibilityservice']
    if len(metadata) != 1 or metadata[0].attrib.get(ANDROID + 'resource') != '@xml/moth_observation_service':
        errors.append('Observation service metadata must reference the reviewed XML resource.')
observer_xml = ET.parse(ROOT / 'app/src/main/res/xml/moth_observation_service.xml').getroot()
for capability in ['canRetrieveWindowContent', 'canPerformGestures', 'canTakeScreenshot', 'isAccessibilityTool']:
    if observer_xml.attrib.get(ANDROID + capability) != 'false':
        errors.append('Unapproved accessibility capability: ' + capability)
for subscription in ['accessibilityEventTypes', 'accessibilityFlags']:
    if ANDROID + subscription in observer_xml.attrib:
        errors.append('Observation cannot subscribe by default: ' + subscription)
profile_source = (ROOT / 'app/src/main/kotlin/com/moth/app/measurement/ObservationContracts.kt').read_text(encoding='utf-8')
if not re.search(r'object BundledObservationProfiles\s*\{\s*val all:\s*List<StructuralProfile>\s*=\s*emptyList\(\)\s*}', profile_source):
    errors.append('Real observation profiles require a separately reviewed release-gate change.')

for base in ['app/src', 'core/src/main', 'server']:
    directory = ROOT / base
    if not directory.exists():
        continue
    for path in directory.rglob('*'):
        if path.suffix not in {'.kt', '.java', '.py'} or 'tests' in path.parts:
            continue
        source = path.read_text(encoding='utf-8')
        if re.search(r'\b(?:event|node|sourceNode)\.(?:text|contentDescription|getText|getContentDescription)\b', source):
            errors.append('Third-party content access: ' + path.relative_to(ROOT).as_posix())
        reviewed_test_captures = 0
        for action in re.finditer(r'\b(dispatchGesture|performGlobalAction|takeScreenshot)\s*\(', source):
            # A single, independently reviewed Android-test call captures only the focused
            # Moth window on an explicitly owned AVD. It is never in a consumer source set.
            # Keep all content, gesture/global-action and credential checks active here too.
            # The test's ownership/focus guards and absence from app APKs are separate checks;
            # this narrow allowlist is not a general screenshot or privacy approval.
            prefix = 'instrumentation.uiAutomation.'
            own_window_test = (
                path.relative_to(ROOT).as_posix() ==
                'app/src/androidTest/kotlin/com/moth/app/MothAppearanceInstrumentedTest.kt'
                and action.group(1) == 'takeScreenshot'
                and source[max(0, action.start() - len(prefix)):action.start()] == prefix
                and source[action.end():].startswith(')')
                and reviewed_test_captures == 0
            )
            if own_window_test:
                reviewed_test_captures += 1
            else:
                errors.append('Forbidden accessibility action: ' + path.relative_to(ROOT).as_posix())
        if re.search(r'-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----|gh[pousr]_[A-Za-z0-9]{30,}', source):
            errors.append('Potential committed credential: ' + path.relative_to(ROOT).as_posix())

# Signing material (the local Moth Tester key lives in the gitignored signing/ folder) must never be tracked.
try:
    tracked = subprocess.run(['git', 'ls-files', '-z'], cwd=ROOT, capture_output=True, encoding='utf-8', errors='replace', check=True, timeout=30).stdout.split('\0')
except (OSError, subprocess.SubprocessError):
    tracked = []  # not a git checkout (an archive or a test fixture): nothing to inspect
for name in tracked:
    lowered = name.lower()
    if name and (lowered.startswith('signing/') or lowered.endswith(('.jks', '.keystore', '.p12', '.pfx', '.pem'))
                 or lowered.rsplit('/', 1)[-1] == 'tester-signing.properties'):
        errors.append('Signing material is tracked: ' + name)

observation_definitions = 0
for path in (ROOT / 'app/src').rglob('*.xml'):
    try:
        resource = ET.parse(path).getroot()
        for node in resource:
            if (node.tag == 'bool' or node.tag == 'item' and node.attrib.get('type') == 'bool') and \
                    node.attrib.get('name') == 'moth_observation_service_enabled':
                # The shared counter source set (app/src/counter, used only by the release and capture build
                # types) may enable the counter; no other source set may.
                is_tester = (ROOT / 'app/src/counter') in path.parents
                if not is_tester:
                    observation_definitions += 1
                if (node.text or '').strip() != 'false' and not is_tester:
                    errors.append('Observation enabled by resource override: ' + path.relative_to(ROOT).as_posix())
    except ET.ParseError as exc:
        errors.append(path.relative_to(ROOT).as_posix() + ': ' + str(exc))
if observation_definitions == 0:
    errors.append('Missing explicit disabled observation resource.')
# The counter source set feeds exactly the release and local capture build types; debug and lab stay disabled.
build_script = ROOT / 'app/build.gradle.kts'
if build_script.is_file():
    counter_users = sorted(re.findall(r'getByName\("(\w+)"\)\s*\{[^}]*src/counter', build_script.read_text(encoding='utf-8')))
    if counter_users != ['capture', 'release']:
        errors.append('The counter source set must feed exactly the capture and release build types, found: ' + ', '.join(counter_users))

if args.merged:
    generated = [p for p in (ROOT / 'app/build/intermediates').rglob('AndroidManifest.xml')
                 if any(part.lower().startswith('local') for part in p.parts)
                 and 'androidtest' not in str(p).lower()
                 and any(part in {'merged_manifests', 'merged_manifest', 'packaged_manifests'} for part in p.parts)]
    if not generated:
        errors.append('No generated local variant manifest found. Run Android manifest processing/build first.')
    for path in generated:
        root = ET.parse(path).getroot()
        if any(n.attrib.get(ANDROID + 'name') == 'android.permission.INTERNET' for n in root if n.tag.startswith('uses-permission')):
            errors.append('Packaged local variant gained INTERNET: ' + path.relative_to(ROOT).as_posix())
        application = root.find('application')
        if application is not None and application.attrib.get(ANDROID + 'allowBackup') != 'false':
            errors.append('Packaged local variant enabled backup: ' + path.relative_to(ROOT).as_posix())
        if application is not None and application.attrib.get(ANDROID + 'usesCleartextTraffic') != 'false':
            errors.append('Packaged local variant enabled cleartext: ' + path.relative_to(ROOT).as_posix())
        if application is not None:
            observers = [node for node in application.findall('service') if node.attrib.get(ANDROID + 'name') in {
                '.measurement.MothObservationService', 'com.moth.app.measurement.MothObservationService'}]
            if len(observers) != 1 or observers[0].attrib.get(ANDROID + 'enabled') != '@bool/moth_observation_service_enabled' or \
                    observers[0].attrib.get(ANDROID + 'permission') != 'android.permission.BIND_ACCESSIBILITY_SERVICE':
                errors.append('Packaged observation service lost its disabled/signature boundary: ' + path.relative_to(ROOT).as_posix())

if errors:
    print('\n'.join(errors), file=sys.stderr)
    sys.exit(1)
print('PASS: local manifest, backup/transport defaults, prohibited content/action APIs, XML and credential patterns.')
