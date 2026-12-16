from pathlib import Path
import importlib.util
for name in ['ai_edge_quantizer','ai_edge_litert','litert_torch']:
 spec=importlib.util.find_spec(name); print(name,spec.origin if spec else None)
root=Path('/root/openjev-research/.venv-converter/lib/python3.13/site-packages')
for rel in ['litert_torch/generative/quantize/quant_recipe.py','litert_torch/generative/quantize/quant_recipe_utils.py']:
 p=root/rel
 if p.exists(): print('\nFILE',rel,'\n',p.read_text()[:26000])
