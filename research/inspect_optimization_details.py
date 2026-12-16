from pathlib import Path
root=Path('/root/.cache/bazel/_bazel_root/559784d2f5215b2e535112aacf54bb02/external/litert')
for rel in ['litert/cc/litert_options.h','litert/cc/options/BUILD']:
 text=(root/rel).read_text(); print('\nFILE',rel)
 if rel.endswith('BUILD'): print(text[:10000])
 else:
  lines=text.splitlines()
  for i,l in enumerate(lines):
   if 'CpuOptions' in l or 'Add' in l and 'Options' in l: print('\n'.join(lines[max(0,i-5):i+15]))
p=Path('/root/openjev-research/.venv-converter/lib/python3.13/site-packages/litert_torch/quantize/quant_config.py')
print(p.read_text()[:24000])
