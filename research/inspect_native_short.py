from pathlib import Path
r=Path('/root/.cache/bazel/_bazel_root/559784d2f5215b2e535112aacf54bb02/external/litert/litert/cc')
for f, terms in {'litert_layout.h':['Dimensions()', 'Rank()'], 'litert_compiled_model.h':['GetModel()'], 'litert_environment.h':['static Expected<Environment> Create'], 'litert_expected.h':['Message()', 'Error()'], 'options/litert_cpu_options.h':['SetNumThreads']}.items():
 p=r/f
 if not p.exists():continue
 ls=p.read_text().splitlines();print(f)
 for i,l in enumerate(ls):
  if any(t in l for t in terms):print('\n'.join(ls[max(0,i-1):i+7]))
print('BUILD sample')
p=Path('/root/openjev-research/vendor/LiteRT-LM/runtime/components/BUILD');print('\n'.join(p.read_text().splitlines()[670:707]))
