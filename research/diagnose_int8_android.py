import json
import math
from pathlib import Path

root = Path(__file__).parent/'results/target-4k'
reference = json.loads((root/'reference-4k.json').read_text())['results'][0]['rows']
desktop = json.loads((root/'dynamic-int8/desktop-diagnostics.json').read_text())['results']
assert (root/'int8-exit.txt').read_text().strip() == '0'
records = [json.loads(line) for line in (root/'int8.jsonl').read_text().splitlines()]
forwards = [row for row in records if row['event']=='forward']
series = [row for row in records if row['event']=='series']
assert len(forwards)==5 and len(series)==1
rows=[]
for index, row in enumerate(forwards):
    assert (row['round'], row['option'])==(0,index)
    assert len(row['logits'])==3 and all(math.isfinite(x) for x in row['logits'])
    expected=reference[index]['logits']
    pc=desktop[index]['logits']
    rows.append(dict(option=index, logits=row['logits'], seconds=row['seconds'],
        max_abs_error_vs_fp32=max(abs(a-b) for a,b in zip(row['logits'],expected)),
        max_abs_error_vs_desktop_int8=max(abs(a-b) for a,b in zip(row['logits'],pc)),
        fp32_tolerance_pass=all(abs(a-b)<=1e-4+1e-4*abs(b) for a,b in zip(row['logits'],expected)),
        top_label_match=max(range(3),key=lambda i:row['logits'][i])==max(range(3),key=lambda i:expected[i])))
report=dict(scope='Synthetic pretokenized Android CPU dynamic INT8 4096x5, four threads; diagnostics only, task quality NOT validated', remote_exit=0, load=next(row for row in records if row['event']=='loaded'), series=series, peak_hwm_kib=max(row['hwm_kib'] for row in records), results=rows)
(root/'dynamic-int8/android-diagnostics.json').write_text(json.dumps(report,indent=2))
print(json.dumps(report,indent=2))
