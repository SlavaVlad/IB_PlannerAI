import json
import math
from pathlib import Path

root = Path(__file__).parent / 'results/target-4k'
reference = json.loads((root/'reference-4k.json').read_text())['results'][0]['rows']
records = [json.loads(line) for line in (root/'threads4.jsonl').read_text().splitlines()]
assert (root/'threads4-exit.txt').read_text().strip() == '0'
start = next(row for row in records if row['event'] == 'start')
assert (start['tokens'], start['options'], start['rounds'], start['threads']) == (4096, 5, 1, 4)
forwards = [row for row in records if row['event'] == 'forward']
series = [row for row in records if row['event'] == 'series']
assert len(forwards) == 5 and len(series) == 1
errors = []
for index, row in enumerate(forwards):
    assert (row['round'], row['option']) == (0, index)
    assert len(reference[index]['input_ids']) == 4096
    for actual, expected in zip(row['logits'], reference[index]['logits'], strict=True):
        assert math.isfinite(actual) and abs(actual-expected) <= 1e-4 + 1e-4*abs(expected)
        errors.append(abs(actual-expected))
report = dict(scope='One complete Android CPU FP32 four-thread 4096x5 series; pretokenized native calls, not end-to-end planner or quality evaluation', complete_single_series=True, remote_exit=0, atol=1e-4, rtol=1e-4, max_abs_error=max(errors), load=next(row for row in records if row['event']=='loaded'), series=series, forwards=forwards, peak_hwm_kib=max(row['hwm_kib'] for row in records))
(root/'verified-threads4.json').write_text(json.dumps(report, indent=2))
print(json.dumps(report, indent=2))
