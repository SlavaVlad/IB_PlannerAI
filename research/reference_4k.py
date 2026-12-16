import json
from pathlib import Path
import time
import torch
from transformers import AutoModelForSequenceClassification, AutoTokenizer

root = Path('/root/openjev-research')
model_dir = root / 'models/openjev-0.8b/qwen3.5-0.8b-nli-v2s-long'
out = root / 'results/target-4k'
out.mkdir(parents=True, exist_ok=True)
torch.set_num_threads(6)
tokenizer = AutoTokenizer.from_pretrained(model_dir, local_files_only=True, trust_remote_code=False)
model = AutoModelForSequenceClassification.from_pretrained(model_dir, local_files_only=True,
    trust_remote_code=False, dtype=torch.float32, attn_implementation='eager').eval()
base = tokenizer.encode('Рабочий план: обсудить проект, сроки и встречу с коллегами завтра. ' * 1000, add_special_tokens=False)
rows = []
for index in range(5):
    prefix = tokenizer.encode('Premise: ', add_special_tokens=False)
    suffix = tokenizer.encode(f'\nHypothesis: The answer to "Какой тип записи запрошен?" is option{index}: Запланирована встреча с коллегами.', add_special_tokens=False)
    ids = prefix + base[:4096-len(prefix)-len(suffix)] + suffix
    assert len(ids) == 4096
    mask = [1] * 4096
    start = time.perf_counter()
    with torch.inference_mode():
        logits = model(input_ids=torch.tensor([ids]), attention_mask=torch.tensor([mask]), use_cache=False).logits.float()[0].tolist()
    elapsed = time.perf_counter()-start
    rows.append(dict(option=f'option{index}', input_ids=ids, attention_mask=mask, logits=logits, seconds=elapsed))
    print(index, logits, elapsed, flush=True)
    (out/'reference-4k.json').write_text(json.dumps(dict(scope='synthetic performance workload: exactly 4096 tokens per NLI pair, five independent options; not quality evaluation', results=[dict(id='target4096', rows=rows)]), indent=2))
with (out/'inputs-4k.txt').open('w') as f:
    for row in rows:
        f.write('4096\n'+' '.join(map(str,row['input_ids']))+'\n'+' '.join(map(str,row['attention_mask']))+'\n')
