import ast
import json
from pathlib import Path
import torch
from transformers.models.qwen3_5 import modeling_qwen3_5 as module
from delta_inverse_patch import install

torch.set_num_threads(6)
data=torch.load('/root/openjev-research/results/target-4k/nonfinite-delta-input.pt', weights_only=False)
source=Path(module.__file__).read_text()
node=next(n for n in ast.parse(source).body if isinstance(n,ast.FunctionDef) and n.name=='torch_chunk_gated_delta_rule')
text='\n'.join(source.splitlines()[node.lineno-1:node.end_lineno])
ns=dict(vars(module))
exec(text,ns)
base=ns['torch_chunk_gated_delta_rule']
reports=[]
def stats(name,tensor):
    row=dict(name=name,shape=list(tensor.shape),finite=bool(torch.isfinite(tensor).all()),nan=int(torch.isnan(tensor).sum()),inf=int(torch.isinf(tensor).sum()),max_abs=float(tensor.abs().max()))
    reports.append(row)
    print(row,flush=True)
for i,arg in enumerate(data['args']):
    if isinstance(arg,torch.Tensor): stats('input'+str(i),arg)
for name,arg in data['kwargs'].items():
    if isinstance(arg,torch.Tensor): stats(name,arg)
for mode in [False,True]:
    ns['is_torchdynamo_exporting']=lambda:mode
    with torch.no_grad(): out=base(*data['args'],**data['kwargs'])
    stats('baseline_export_'+str(mode),out[0])
install()
fast=module.torch_chunk_gated_delta_rule
fast.__globals__['is_torchdynamo_exporting']=lambda:True
with torch.no_grad(): out=fast(*data['args'],**data['kwargs'])
stats('fast',out[0])
Path('/root/openjev-research/results/target-4k/delta-captured-diagnostics.json').write_text(json.dumps(reports,indent=2))
