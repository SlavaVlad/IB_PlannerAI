from pathlib import Path
from collections import Counter
import mmap
from ai_edge_litert import schema_py_generated as schema
path = Path('/root/openjev-research/results/converter-probe/openjev-nli-fp32.tflite')
names = {v: k for k, v in vars(schema.BuiltinOperator).items() if isinstance(v, int)}
with path.open('rb') as f, mmap.mmap(f.fileno(), 0, access=mmap.ACCESS_READ) as data:
    model = schema.Model.GetRootAsModel(data, 0)
    print('size', path.stat().st_size, 'subgraphs', model.SubgraphsLength())
    for si in range(model.SubgraphsLength()):
        graph = model.Subgraphs(si)
        counts = Counter()
        for oi in range(graph.OperatorsLength()):
            op = graph.Operators(oi)
            name = names.get(model.OperatorCodes(op.OpcodeIndex()).BuiltinCode(), 'UNKNOWN')
            counts[name] += 1
            if name.startswith('STABLEHLO'):
                print('STABLEHLO', si, oi, name)
                for j in range(op.OutputsLength()):
                    tensor = graph.Tensors(op.Outputs(j))
                    print(' output', tensor.Name(), tensor.ShapeAsNumpy(), 'type', tensor.Type())
        print('ops', si, dict(counts))
