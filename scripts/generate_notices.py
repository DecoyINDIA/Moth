#!/usr/bin/env python3
"""Build offline notices from resolved artifacts, their hashes and preserved license texts."""
import argparse
import hashlib
import io
import json
from pathlib import Path
import re
import zipfile

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument('--inventory', type=Path, default=ROOT / 'artifacts/dependencies/runtime-inventory.json')
parser.add_argument('--cache', type=Path, default=Path.home() / '.gradle/caches/modules-2/files-2.1')
parser.add_argument('--check', action='store_true')
args = parser.parse_args()
data = json.loads(args.inventory.read_text(encoding='utf-8'))
components = {item['coordinates']: item for entries in data['configurations'].values() for item in entries}
license_sources = {}

def retain(source, text):
    text = text.replace('\r\n', '\n').strip() + '\n'
    digest = hashlib.sha256(text.encode()).hexdigest()
    entry = license_sources.setdefault(digest, {'text': text, 'sources': set()})
    entry['sources'].add(source)

retain('Audiowide — https://github.com/google/fonts/tree/main/ofl/audiowide',
       (ROOT / 'docs/dependencies/licenses/Audiowide-OFL.txt').read_text(encoding='utf-8'))

retain('Apache Software Foundation — https://www.apache.org/licenses/LICENSE-2.0.txt',
       (ROOT / 'docs/dependencies/licenses/Apache-2.0.txt').read_text(encoding='utf-8'))

def inspect_zip(raw, source, nested=False):
    with zipfile.ZipFile(io.BytesIO(raw)) as archive:
        for item in archive.infolist():
            if not nested and (item.filename == 'classes.jar' or item.filename.startswith('libs/') and item.filename.endswith('.jar')):
                if item.file_size > 64 * 1024 * 1024:
                    raise ValueError('Nested archive exceeds notice inspection bound')
                inspect_zip(archive.read(item), source + ' / ' + item.filename, nested=True)
                continue
            base = item.filename.rsplit('/', 1)[-1]
            if re.fullmatch(r'(LICENSE|NOTICE|COPYING)(?:[._-].*)?|AL2\.0|LGPL2\.1', base, re.I):
                if item.file_size > 1024 * 1024:
                    raise ValueError('License text exceeds notice inspection bound')
                retain(source + ' / ' + item.filename, archive.read(item).decode('utf-8'))

lines = ['Moth — Third-party notices', '',
         'Resolved Android runtime dependencies for the local and synthetic lab test builds.',
         'Versions and archive checksums are recorded in docs/dependencies/runtime-inventory.json.',
         'Build and test tools, the Android operating system and its bundled fonts are outside this inventory.', '',
         'DEPENDENCIES', '']
for coordinate, component in sorted(components.items()):
    declared = component['declaredLicenses']
    if not declared:
        if coordinate != 'com.google.guava:listenablefuture:1.0':
            raise ValueError('Unresolved license metadata: ' + coordinate)
        license_label = 'Apache-2.0 (inherited from guava-parent:26.0-android POM)'
    else:
        license_label = '; '.join(sorted({entry['name'] for entry in declared}))
    lines.append(coordinate + ' — ' + license_label)
    for artifact in component['artifacts']:
        matches = list((args.cache / component['group'] / component['name'] / component['version']).rglob(artifact['file']))
        archive = next((path for path in matches if hashlib.sha256(path.read_bytes()).hexdigest() == artifact['sha256']), None)
        if archive is None:
            raise ValueError('Matching resolved artifact is unavailable: ' + coordinate + '/' + artifact['file'])
        if archive.suffix in ('.jar', '.aar'):
            inspect_zip(archive.read_bytes(), coordinate + ' / ' + artifact['file'])
lines += ['', 'LICENSE TEXTS AND ARCHIVE NOTICES', '']
for digest, entry in sorted(license_sources.items()):
    lines += ['Included from:', *sorted(entry['sources']), '', entry['text'], '']
content = '\n'.join(lines).rstrip() + '\n'
assert len(content.encode()) <= 512 * 1024
output = ROOT / 'app/src/main/assets/THIRD_PARTY_NOTICES.txt'
if args.check:
    assert output.read_text(encoding='utf-8') == content, 'Bundled notices differ from the resolved inventory'
else:
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(content, encoding='utf-8', newline='\n')
print(json.dumps({'components': len(components), 'distinct_license_texts': len(license_sources),
                  'bytes': len(content.encode()), 'status': 'verified' if args.check else 'generated'}))
