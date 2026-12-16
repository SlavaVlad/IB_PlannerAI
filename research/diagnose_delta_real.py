import ast
import json
from pathlib import Path
import torch
from transformers import AutoModelForSequenceClassification
from transformers.models.qwen3_5 import modeling_qwen3_5 as module
from export_probe import NliGraph
from delta_inverse_patch import install

torch.set_num_threads(6)
install()
fn = module.torch_chunk_gated_delta_rule
fn.__globals__['is_torchdynamo_exporting'] = lambda: True
original = fn
reports = []
def checked(*args, **kwargs):
    output = original(*args, **kwargs)
    row = dict(layer=len(reports), finite=bool(torch.isfinite(output[0]).all()), max_abs=float(output[0].abs().max()))
    reports.append(row)
    print(row, flush=True)
    if not row['finite']:
        torch.save(dict(args=args, kwargs=kwargs), '/root/openjev-research/results/target-4k/nonfinite-delta-input.pt')
        raise RuntimeError('Captured first nonfinite delta layer')
    return output
module.torch_chunk_gated_delta_rule = checked
model = AutoModelForSequenceClassification.from_pretrained('/root/openjev-research/models/openjev-0.8b/qwen3.5-0.8b-nli-v2s-long', local_files_only=True, dtype=torch.float32, attn_implementation='eager').eval()
row = json.loads(Path('/root/openjev-research/results/target-4k/reference-4k.json').read_text())['results'][0]['rows'][0]
try:
    with torch.no_grad():
        print(NliGraph(model)(torch.tensor([row['input_ids']]), torch.tensor([row['attention_mask']])).tolist(), flush=True)
finally:
    Path('/root/openjev-research/results/target-4k/fast-inverse-layer-diagnostics.json').write_text(json.dumps(reports, indent=2))
