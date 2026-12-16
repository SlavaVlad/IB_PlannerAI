import json
from pathlib import Path
import numpy as np
from ai_edge_litert.interpreter import Interpreter
from transformers import AutoTokenizer

root=Path('/root/openjev-research')
out=root/'results/target-512'
cases=json.loads(Path('/mnt/f/Android/Projects/research/planner_nli_smoke_cases.json').read_text())
tokenizer=AutoTokenizer.from_pretrained(root/'models/openjev-0.8b/qwen3.5-0.8b-nli-v2s-long',local_files_only=True)
results=[]
for name,path in [('fp32',out/'export/openjev-nli-fp32.tflite'),('int8',out/'dynamic-int8/openjev-nli-dynamic-int8.tflite')]:
    interpreter=Interpreter(model_path=str(path),num_threads=4)
    interpreter.allocate_tensors()
    runner=interpreter.get_signature_runner('serving_default')
    for case in cases:
        text=f"Premise: {case['premise']}\nHypothesis: {case['criterion']}"
        ids=tokenizer.encode(text,add_special_tokens=False)
        assert 0<len(ids)<=512
        mask=[1]*len(ids)+[0]*(512-len(ids))
        padded=ids+[0]*(512-len(ids))
        values=runner(args_0=np.asarray([padded],dtype=np.int32),args_1=np.asarray([mask],dtype=np.int32))
        logits=np.asarray(next(iter(values.values())))[0]
        assert logits.shape==(3,) and np.isfinite(logits).all()
        row=dict(model=name,id=case['id'],tokens=len(ids),expected=case['label'],predicted=int(np.argmax(logits)),logits=logits.tolist())
        results.append(row)
        print(row,flush=True)
    del runner,interpreter
report=dict(scope='Small hand-authored Russian NLI smoke set with direct hypotheses and padded short inputs; NOT held-out quality acceptance, calibration or full planner policy evaluation',results=results)
(out/'planner-nli-smoke.json').write_text(json.dumps(report,indent=2))
