import inspect
from transformers.models.qwen3_5 import modeling_qwen3_5 as module
for name in ['torch_chunk_gated_delta_rule','torch_recurrent_gated_delta_rule','Qwen3_5GatedDeltaNet']:
 obj=getattr(module,name,None)
 if obj is not None:
  print('\nSYMBOL',name,'\n',inspect.getsource(getattr(obj, '__wrapped__', obj)))
