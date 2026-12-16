import argparse
import json
import math
from pathlib import Path

parser = argparse.ArgumentParser()
parser.add_argument('--directory', type=Path, required=True)
parser.add_argument('--allow-partial', action='store_true')
args = parser.parse_args()
root = args.directory
reference = json.loads((root/'reference-4k.json').read_text())['results'][0]['rows']
records = [json.loads(line) for line in (root/'device-benchmark.jsonl').read_text(encoding='utf-8-sig').splitlines()]
forwards = [r for r in records if r['event'] == 'forward']
assert len(reference) == 5
assert 0 < len(forwards) <= 15
if not args.allow_partial:
    assert len(forwards) == 15
errors = []
for index, row in enumerate(forwards):
    assert (row['round'], row['option']) == divmod(index, 5)
    expected = reference[row['option']]
    assert len(expected['input_ids']) == 4096
    for actual, target in zip(row['logits'], expected['logits'], strict=True):
        assert math.isfinite(actual) and abs(actual-target) <= 1e-4 + 1e-4*abs(target), (row, expected)
        errors.append(abs(actual-target))
report = dict(scope='Android CPU FP32 NliExecutor: synthetic pretokenized 4096-token pairs x5, 3 consecutive rounds; excludes tokenization/JNI; no warmup; not quality evaluation or cold filesystem cache test',
              atol=1e-4, rtol=1e-4, max_abs_error=max(errors),
              load=next(r for r in records if r['event']=='loaded'),
              series=[r for r in records if r['event']=='series'],
              forwards=forwards, peak_hwm_kib=max(r['hwm_kib'] for r in records))
report['complete'] = len(forwards) == 15 and len(report['series']) == 3
report['validated_forward_count'] = len(forwards)
filename = 'verified-benchmark.json' if report['complete'] else 'verified-partial-benchmark.json'
(root/filename).write_text(json.dumps(report, indent=2))
print(json.dumps(report, indent=2))
