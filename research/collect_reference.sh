#!/usr/bin/env bash
set -euo pipefail
root=/root/openjev-research
out=/mnt/f/Android/Projects/research/results
mkdir -p "$out"
cp "$root/results/reference-fp32.json" "$out/reference-fp32.json"
cp "$root/results/reference-freeze.txt" "$out/reference-freeze.txt"
"$root/.venv/bin/python" - <<'PY'
import json
from pathlib import Path
p = Path('/root/openjev-research/results/reference-fp32.json')
d = json.loads(p.read_text())
rows = [row for case in d['results'] for row in case['rows']]
print('cases:', len(d['results']), 'forwards:', len(rows))
print('tokens:', min(len(r['input_ids']) for r in rows), max(len(r['input_ids']) for r in rows))
print('forward seconds:', min(r['elapsed_seconds'] for r in rows), max(r['elapsed_seconds'] for r in rows))
for case in d['results']:
    print(case['id'], case['ranking'], {r['option']: round(r['relative_score'], 6) for r in case['rows']})
PY
