from pathlib import Path
import json
import time
from ai_edge_quantizer import Quantizer, recipe

root = Path('/root/openjev-research/results/target-4k')
out = root / 'dynamic-int8'
out.mkdir(exist_ok=True)
config = recipe.dynamic_wi8_afp32()
(out / 'requested-recipe.json').write_text(json.dumps(config, indent=2))
start = time.perf_counter()
quantizer = Quantizer(root / 'export/openjev-nli-fp32.tflite', config)
print('Quantizer initialized', time.perf_counter()-start, flush=True)
result = quantizer.quantize(serialize_to_path=out / 'openjev-nli-dynamic-int8.tflite')
(out / 'applied-recipe.json').write_text(json.dumps(result.recipe, indent=2))
print('Quantization complete', time.perf_counter()-start, flush=True)
