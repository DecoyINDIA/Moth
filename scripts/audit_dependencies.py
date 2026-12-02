#!/usr/bin/env python3
"""Query public package coordinates against OSV; no application or user data is sent."""
import argparse
from datetime import datetime, timezone
import json
from pathlib import Path
import urllib.request

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument('--inventory', type=Path, default=ROOT / 'artifacts/dependencies/runtime-inventory.json')
parser.add_argument('--output', type=Path, default=ROOT / 'artifacts/dependencies/osv-report.json')
args = parser.parse_args()
inventory = json.loads(args.inventory.read_text(encoding='utf-8'))
components = {item['coordinates']: item for entries in inventory['configurations'].values() for item in entries}
queries = [{'package': {'ecosystem': 'Maven', 'name': item['group'] + ':' + item['name']}, 'version': item['version']}
           for _, item in sorted(components.items())]
for line in (ROOT / 'server/requirements-run.txt').read_text(encoding='utf-8').splitlines():
    if line and not line.startswith('#'):
        name, version = line.split('==')
        queries.append({'package': {'ecosystem': 'PyPI', 'name': name}, 'version': version})
report = {'queried_at_utc': datetime.now(timezone.utc).isoformat(), 'source': 'https://api.osv.dev/v1/querybatch',
          'scope': 'Resolved Android runtime coordinates and pinned optional Python runner packages; build/test tooling and OS excluded.',
          'limitations': 'Known advisory matching is not proof of absence of vulnerabilities, exploitability, or release approval.',
          'status': 'incomplete', 'packages': []}
try:
    for offset in range(0, len(queries), 100):
        batch = queries[offset:offset + 100]
        request = urllib.request.Request(report['source'], json.dumps({'queries': batch}).encode(),
                                         headers={'Content-Type': 'application/json'}, method='POST')
        with urllib.request.urlopen(request, timeout=30) as response:
            raw = response.read(8 * 1024 * 1024 + 1)
        if len(raw) > 8 * 1024 * 1024:
            raise ValueError('Oversized advisory response')
        results = json.loads(raw)['results']
        if len(results) != len(batch):
            raise ValueError('Advisory response length mismatch')
        for query, result in zip(batch, results):
            if result.get('next_page_token'):
                raise ValueError('Advisory pagination requires follow-up; result is incomplete')
            report['packages'].append({**query, 'advisories': result.get('vulns', [])})
    report['status'] = 'complete'
except Exception as exc:
    report['failure_type'] = type(exc).__name__
args.output.parent.mkdir(parents=True, exist_ok=True)
args.output.write_text(json.dumps(report, indent=2) + '\n')
affected = [p for p in report['packages'] if p['advisories']]
print(json.dumps({'status': report['status'], 'packages_queried': len(report['packages']), 'affected_packages': len(affected),
                  'report': str(args.output.relative_to(ROOT))}))
for package in affected:
    print(package['package']['name'], package['version'], [advisory['id'] for advisory in package['advisories']])
raise SystemExit(0 if report['status'] == 'complete' and not affected else 1)
