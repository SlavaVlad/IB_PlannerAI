import json
from pathlib import Path
import time
import numpy as np
from ai_edge_litert.interpreter import Interpreter

root = Path('/root/openjev-research/results/target-4k')
model = root/'dynamic-int8/openjev-nli-dynamic-int8.tflite'
reference = json.loads((root/'reference-4k.json').read_text())['results'][0]['rows']
start = time.perf_counter()
interpreter = Interpreter(model_path=str(model), num_threads=6)
interpreter.allocate_tensors()
print('Loaded:', time.perf_counter()-start, flush=True)
runner = interpreter.get_signature_runner('serving_default')
rows = []
for row in reference:
    start = time.perf_counter()
    output = runner(args_0=np.asarray([row['input_ids']], dtype=np.int32),
                    args_1=np.asarray([row['attention_mask']], dtype=np.int32))
    logits = np.asarray(next(iter(output.values())))[0]
    assert logits.shape == (3,) and np.isfinite(logits).all()
    expected = np.asarray(row['logits'])
    result = dict(option=row['option'], logits=logits.tolist(), expected=expected.tolist(),
                  max_abs_error=float(np.max(np.abs(logits-expected))),
                  seconds=time.perf_counter()-start,
                  fp32_tolerance_pass=bool(np.allclose(logits, expected, atol=1e-4, rtol=1e-4)),
                  top_label_match=bool(np.argmax(logits)==np.argmax(expected)))
    rows.append(result)
    print(result, flush=True)
    (root/'dynamic-int8/desktop-diagnostics.json').write_text(json.dumps(dict(
        scope='Synthetic 4K quantization diagnostics only; no task quality acceptance threshold established; not device timing', results=rows), indent=2))
