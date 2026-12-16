from pathlib import Path
root=Path('/root/.cache/bazel/_bazel_root/559784d2f5215b2e535112aacf54bb02/external/litert/litert/cc')
for file,terms in {'litert_tensor_buffer.h':['Write(', 'Read(', 'TensorType('], 'litert_compiled_model.h':['static Expected<CompiledModel> Create(', 'GetModel(', 'Run('], 'litert_model.h':['GetSignature(', 'InputNames(', 'OutputNames('], 'litert_ranked_tensor_type.h':['ElementType()', 'Layout()']}.items():
 lines=(root/file).read_text().splitlines()
 print('\nFILE',file)
 for i,line in enumerate(lines):
  if any(t in line for t in terms): print('\n'.join(lines[max(0,i-2):i+14]))
print((Path('/root/openjev-research/vendor/LiteRT-LM/.bazelrc')).read_text())
