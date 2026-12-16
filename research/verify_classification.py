import json
import math
from pathlib import Path

root = Path('/root/openjev-research/results')
reference = json.loads((root / 'reference-fp32.json').read_text())
expected = [(case['id'], row) for case in reference['results'] for row in case['rows']]
import argparse

parser = argparse.ArgumentParser()
parser.add_argument('--native-output', type=Path, default=root / 'classification-native-output.txt')
parser.add_argument('--output', type=Path, default=Path('/mnt/f/Android/Projects/research/results/classification-engine-verification.json'))
parser.add_argument('--android', action='store_true')
args = parser.parse_args()
raw = args.native_output.read_bytes()
text = raw.decode('utf-16') if raw.startswith((b'\xff\xfe', b'\xfe\xff')) else raw.decode('utf-8')
lines = text.splitlines()
if len(lines) != len(expected):
    raise ValueError(f'Expected {len(expected)} rows, got {len(lines)}')
results = []
for index, (line, (case, row)) in enumerate(zip(lines, expected)):
    fields = line.split()
    if len(fields) < 6 or int(fields[0]) != index or fields[4] != 'ids':
        raise ValueError(f'Invalid output row {index}')
    logits = list(map(float, fields[1:4]))
    ids = list(map(int, fields[5:]))
    if ids != row['input_ids']:
        raise ValueError(f'Tokenizer mismatch: {case}/{row["option"]}')
    for actual, target in zip(logits, row['logits']):
        if not math.isfinite(actual) or abs(actual-target) > 1e-4 + 1e-4*abs(target):
            raise ValueError(f'Logits mismatch: {case}/{row["option"]}')
    results.append(dict(case=case, option=row['option'], logits=logits,
                        token_count=len(ids), input_ids_match=True,
                        max_abs_error=max(abs(a-b) for a,b in zip(logits,row['logits']))))
report = dict(scope='Custom LiteRT-LM ClassificationEngine + upstream HuggingFaceTokenizer + NliExecutor/CompiledModel CPU; raw tflite/tokenizer files, no litertlm bundle or JNI yet',
              atol=1e-4, rtol=1e-4, results=results,
              max_abs_error=max(r['max_abs_error'] for r in results))
out=args.output
report['platform'] = 'Android ARM64 device' if args.android else 'WSL Linux x86_64'
out.write_text(json.dumps(report,indent=2))
print(f'PASS: {len(results)} text pairs; exact tokenizer IDs; max error {report["max_abs_error"]}')
