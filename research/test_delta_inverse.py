import json
from pathlib import Path
import torch
from delta_inverse_patch import install
from transformers.models.qwen3_5 import modeling_qwen3_5 as module

install()
fn = module.torch_chunk_gated_delta_rule
torch.manual_seed(19)
results=[]
for length in [58, 128, 4096]:
    q=torch.randn(1,length,2,16)
    k=torch.randn_like(q)
    v=torch.randn(1,length,2,16)
    g=-torch.rand(1,length,2)
    beta=torch.rand(1,length,2)
    fn.__globals__['is_torchdynamo_exporting']=lambda: False
    expected,state=fn(q,k,v,g,beta,output_final_state=True,use_qk_l2norm_in_kernel=True)
    fn.__globals__['is_torchdynamo_exporting']=lambda: True
    actual,actual_state=fn(q,k,v,g,beta,output_final_state=True,use_qk_l2norm_in_kernel=True)
    torch.testing.assert_close(actual,expected,atol=1e-4,rtol=1e-4)
    torch.testing.assert_close(actual_state,state,atol=1e-4,rtol=1e-4)
    results.append(dict(length=length,max_abs_error=(actual-expected).abs().max().item()))
print(json.dumps(results,indent=2))
Path('/root/openjev-research/results/target-4k/delta-inverse-unit.json').write_text(json.dumps(results,indent=2))
