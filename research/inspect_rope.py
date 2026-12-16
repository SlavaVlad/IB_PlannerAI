from pathlib import Path
p = Path('/root/openjev-research/.venv-converter/lib/python3.13/site-packages/transformers/models/qwen3_5/modeling_qwen3_5.py')
lines=p.read_text().splitlines()
for a,b in [(400,470)]:
    print('\n'.join(f'{i+1}: {lines[i]}' for i in range(a-1,b)))
