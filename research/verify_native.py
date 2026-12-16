import argparse
import json
from pathlib import Path


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--reference', type=Path, required=True)
    parser.add_argument('--native-output', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    reference = json.loads(args.reference.read_text())
    rows = [(case['id'], row) for case in reference['results'] for row in case['rows']]
    lines = [line.split() for line in args.native_output.read_text().splitlines() if line.strip()]
    if len(lines) != len(rows):
        raise ValueError(f'Expected {len(rows)} results, got {len(lines)}')
    results = []
    import math
    for index, ((case, expected), fields) in enumerate(zip(rows, lines)):
        if len(fields) != 5 or int(fields[0]) != index:
            raise ValueError(f'Unexpected native row: {fields}')
        logits = list(map(float, fields[1:4]))
        for actual, target in zip(logits, expected['logits']):
            if not math.isfinite(actual) or abs(actual - target) > 1e-4 + 1e-4 * abs(target):
                raise ValueError(f'Logits mismatch {case}/{expected["option"]}: {logits}')
        results.append(dict(case=case, option=expected['option'], logits=logits,
                            expected=expected['logits'], seconds=float(fields[4]),
                            max_abs_error=max(abs(a-b) for a,b in zip(logits, expected['logits']))))
    report = dict(scope='Native NliExecutor built inside LiteRT-LM source tree using CompiledModel CPU; not Engine/Session API integration',
                  atol=1e-4, rtol=1e-4, results=results,
                  max_abs_error=max(row['max_abs_error'] for row in results))
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(report, indent=2))
    print(f'PASS: {len(results)} native forwards; max_abs_error={report["max_abs_error"]}')


if __name__ == '__main__':
    main()
