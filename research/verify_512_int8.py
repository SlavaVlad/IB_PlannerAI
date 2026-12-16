import json
import math
from pathlib import Path

root = Path(__file__).parent/'results/target-512'
reference = json.loads((root/'reference-512.json').read_text())['results'][0]['rows']
desktop = json.loads((root/'dynamic-int8/desktop-diagnostics.json').read_text())['results']
assert (root/'int8-exit.txt').read_text().strip() == '0'
records = [json.loads(line) for line in (root/'int8.jsonl').read_text().splitlines()]
start = next(row for row in records if row['event']=='start')
assert (start['tokens'],start['options'],start['rounds'],start['threads']) == (512,5,3,4)
forwards = [row for row in records if row['event']=='forward']
series = [row for row in records if row['event']=='series']
assert len(forwards)==15 and len(series)==3
rows=[]
for index,row in enumerate(forwards):
    assert (row['round'],row['option'])==divmod(index,5)
    assert len(row['logits'])==3 and all(math.isfinite(x) for x in row['logits'])
    expected=reference[row['option']]['logits']
    pc=desktop[row['option']]['logits']
    rows.append(dict(round=row['round'],option=row['option'],logits=row['logits'],seconds=row['seconds'],max_abs_error_vs_fp32=max(abs(a-b) for a,b in zip(row['logits'],expected)),max_abs_error_vs_desktop_int8=max(abs(a-b) for a,b in zip(row['logits'],pc)),fp32_tolerance_pass=all(abs(a-b)<=1e-4+1e-4*abs(b) for a,b in zip(row['logits'],expected)),top_label_match=max(range(3),key=lambda i:row['logits'][i])==max(range(3),key=lambda i:expected[i])))
load=next(row for row in records if row['event']=='loaded')
report=dict(scope='Android native dynamic weight INT8 activation FP32 synthetic512x5 three rounds four threads; finite-output and timing diagnostics, NOT task quality acceptance or end-to-end planner measurement',complete=True,remote_exit=0,load=load,first_load_plus_series_seconds=load['seconds']+series[0]['wall_seconds'],series=series,peak_hwm_kib=max(row['hwm_kib'] for row in records),results=rows)
(root/'dynamic-int8/android-diagnostics.json').write_text(json.dumps(report,indent=2))
print(json.dumps(report,indent=2))
