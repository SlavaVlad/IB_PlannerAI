import json
from pathlib import Path
import torch
from transformers.models.qwen3_5 import modeling_qwen3_5 as module

torch.set_num_threads(6)
d=torch.load('/root/openjev-research/results/target-4k/nonfinite-delta-input.pt',weights_only=False)
k=d['args'][1].transpose(1,2).float()
beta=d['kwargs']['beta'].transpose(1,2).float()
g=d['kwargs']['g'].transpose(1,2).float()
if d['kwargs'].get('use_qk_l2norm_in_kernel'): k=module.l2norm(k,dim=-1,eps=1e-6)
k_beta=k*beta.unsqueeze(-1)
k=k.reshape(1,16,-1,64,128); k_beta=k_beta.reshape_as(k)
cum=g.reshape(1,16,-1,64).cumsum(-1)
pair=(cum.unsqueeze(-1)-cum.unsqueeze(-2)).masked_fill(torch.ones(64,64,dtype=torch.bool).triu(1),float('-inf')).exp()
a=-((k_beta@k.transpose(-1,-2))*pair).tril(-1)
base=a.clone()
for i in range(1,64):
 row=base[...,i,:i].clone(); sub=base[...,:i,:i].clone()
 base[...,i,:i]=row+(row.unsqueeze(-1)*sub).sum(-2)
base+=torch.eye(64)
rows=[]
for dtype in [torch.float32,torch.float64]:
 power=a.to(dtype); inverse=torch.eye(64,dtype=dtype)
 for i in range(6):
  inverse=inverse+power@inverse
  rows.append(dict(dtype=str(dtype),step=i,power_max=float(power.abs().max()),inverse_max=float(inverse.abs().max()),error=float((inverse-base).abs().max()),upper_max=float(inverse.triu(1).abs().max())))
  if i<5: power=power@power
print(json.dumps(rows,indent=2),flush=True)
Path('/root/openjev-research/results/target-4k/delta-power-diagnostics.json').write_text(json.dumps(rows,indent=2))
