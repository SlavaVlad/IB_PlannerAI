from pathlib import Path
import json
import time
import numpy as np
from ai_edge_quantizer import Quantizer, recipe
from ai_edge_litert.interpreter import Interpreter

root = Path('/root/openjev-research/results/target-512')
out = root/'dynamic-int8'
out.mkdir(exist_ok=True)
config = recipe.dynamic_wi8_afp32()
(out/'requested-recipe.json').write_text(json.dumps(config, indent=2))
start = time.perf_counter()
result = Quantizer(root/'export/openjev-nli-fp32.tflite', config).quantize(serialize_to_path=out/'openjev-nli-dynamic-int8.tflite')
(out/'applied-recipe.json').write_text(json.dumps(result.recipe, indent=2))
print('Quantization seconds:', time.perf_counter()-start, flush=True)
reference = json.loads((root/'reference-512.json').read_text())['results'][0]['rows']
interpreter = Interpreter(model_path=str(out/'openjev-nli-dynamic-int8.tflite'), num_threads=4)
interpreter.allocate_tensors()
runner = interpreter.get_signature_runner('serving_default')
rows = []
for row in reference:
    start = time.perf_counter()
    values = runner(args_0=np.asarray([row['input_ids']], dtype=np.int32), args_1=np.asarray([row['attention_mask']], dtype=np.int32))
    logits = np.asarray(next(iter(values.values())))[0]
    assert logits.shape==(3,) and np.isfinite(logits).all()
    expected = np.asarray(row['logits'])
    rows.append(dict(option=row['option'], logits=logits.tolist(), seconds=time.perf_counter()-start, max_abs_error=float(np.max(np.abs(logits-expected))), fp32_tolerance_pass=bool(np.allclose(logits,expected,atol=1e-4,rtol=1e-4)), top_label_match=bool(np.argmax(logits)==np.argmax(expected))))
    print(rows[-1], flush=True)
    (out/'desktop-diagnostics.json').write_text(json.dumps(dict(scope='Synthetic512 diagnostics only; task quality not validated; not phone timing',results=rows),indent=2))
