from collections import Counter
from pathlib import Path
import json
from ai_edge_quantizer import Quantizer
from ai_edge_litert import schema_py_generated as schema
root=Path('/root/openjev-research/results/target-4k')
q=Quantizer(root/'export/openjev-nli-fp32.tflite')
model=q._float_model
names={value:name for name,value in vars(schema.BuiltinOperator).items() if isinstance(value,int)}
ops=Counter()
for graph in model.subgraphs:
 for op in graph.operators:
  code=model.operatorCodes[op.opcodeIndex]
  ops[names.get(max(code.builtinCode,code.deprecatedBuiltinCode),str(code.builtinCode))]+=1
report=dict(operator_counts=dict(ops.most_common()),subgraphs=len(model.subgraphs))
(root/'graph-operator-counts.json').write_text(json.dumps(report,indent=2))
print(json.dumps(report,indent=2))
