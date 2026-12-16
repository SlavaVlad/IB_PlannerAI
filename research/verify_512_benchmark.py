import json
import math
from pathlib import Path

root = Path(__file__).parent/'results/target-512'
reference = json.loads((root/'reference-512.json').read_text())['results'][0]['rows']
assert len(reference) == 5
assert (root/'fp32-exit.txt').read_text().strip() == '0'
records = [json.loads(line) for line in (root/'fp32.jsonl').read_text().splitlines()]
start = next(row for row in records if row['event']=='start')
assert (start['tokens'], start['options'], start['rounds'], start['threads']) == (512, 5, 3, 4)
forwards = [row for row in records if row['event']=='forward']
series = [row for row in records if row['event']=='series']
assert len(forwards)==15 and len(series)==3
errors=[]
for index, row in enumerate(forwards):
    assert (row['round'], row['option'])==divmod(index, 5)
    target=reference[row['option']]
    assert len(target['input_ids'])==512 and len(target['attention_mask'])==512
    assert len(row['logits'])==3
    for actual, expected in zip(row['logits'], target['logits'], strict=True):
        assert math.isfinite(actual) and abs(actual-expected)<=1e-4+1e-4*abs(expected), (row, target['logits'])
        errors.append(abs(actual-expected))
load=next(row for row in records if row['event']=='loaded')
report=dict(scope='Android native CPU FP32 block-inverse candidate, four threads, exactly512-token synthetic NLI pairs x5, three consecutive rounds, no warmup; excludes tokenizer/JNI/UI/calendar and is not task quality evaluation or cold OS cache proof', complete=True, remote_exit=0, atol=1e-4, rtol=1e-4, max_abs_error=max(errors), load=load, first_load_plus_series_seconds=load['seconds']+series[0]['wall_seconds'], series=series, forwards=forwards, peak_hwm_kib=max(row['hwm_kib'] for row in records))
(root/'verified-benchmark.json').write_text(json.dumps(report,indent=2))
print(json.dumps(report,indent=2))
