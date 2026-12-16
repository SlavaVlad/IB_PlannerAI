import argparse
import hashlib
import json
from pathlib import Path
import time

import numpy as np
from ai_edge_litert.interpreter import Interpreter


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--model', type=Path, required=True)
    parser.add_argument('--reference', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--pad', action='store_true')
    args = parser.parse_args()
    reference = json.loads(args.reference.read_text())
    interpreter = Interpreter(model_path=str(args.model), num_threads=6)
    interpreter.allocate_tensors()
    print('Inputs:', interpreter.get_input_details(), flush=True)
    print('Outputs:', interpreter.get_output_details(), flush=True)
    print('Signatures:', interpreter.get_signature_list(), flush=True)
    runner = interpreter.get_signature_runner('serving_default')
    details = runner.get_input_details()
    rows = []
    # This first artifact has one fixed shape; do not resize it and claim dynamic support.
    for case in reference['results']:
        for row in case['rows']:
            ids = np.asarray([row['input_ids']], dtype=details['args_0']['dtype'])
            mask = np.asarray([row['attention_mask']], dtype=details['args_1']['dtype'])
            if list(ids.shape) != list(details['args_0']['shape']):
                target = int(details['args_0']['shape'][1])
                if not args.pad or ids.shape[1] > target:
                    continue
                pad = target - ids.shape[1]
                ids = np.pad(ids, ((0, 0), (0, pad)), constant_values=0)
                mask = np.pad(mask, ((0, 0), (0, pad)), constant_values=0)
            start = time.perf_counter()
            output = runner(args_0=ids, args_1=mask)
            elapsed = time.perf_counter() - start
            if len(output) != 1:
                raise ValueError(f'Expected one logits output: {output.keys()}')
            logits = next(iter(output.values()))
            expected = np.asarray([row['logits']], dtype=np.float32)
            if logits.shape != (1, 3) or not np.isfinite(logits).all():
                raise ValueError('Expected three finite NLI logits')
            error = float(np.max(np.abs(logits - expected)))
            print(case['id'], row['option'], logits.tolist(), 'max_abs_error', error,
                  'seconds', elapsed, flush=True)
            np.testing.assert_allclose(logits, expected, atol=1e-4, rtol=1e-4)
            rows.append(dict(case=case['id'], option=row['option'], logits=logits.tolist(),
                             expected=expected.tolist(), max_abs_error=error, seconds=elapsed))
    if not rows:
        raise ValueError('No reference inputs match the fixed exported shape')
    digest = hashlib.sha256()
    with args.model.open('rb') as source:
        for block in iter(lambda: source.read(8 * 1024 * 1024), b''):
            digest.update(block)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(dict(scope=('right-padding to fixed exported shape' if args.pad else 'fixed shape matching cases only') + '; LiteRT interpreter, not LiteRT-LM integration',
                                          atol=1e-4, rtol=1e-4, bytes=args.model.stat().st_size,
                                          sha256=digest.hexdigest(), results=rows), indent=2))


if __name__ == '__main__':
    main()
