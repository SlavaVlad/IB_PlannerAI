from pathlib import Path
import inspect
import litert_torch
root=Path('/root/.cache/bazel/_bazel_root/559784d2f5215b2e535112aacf54bb02/external/litert')
for pattern in ['**/*cpu*options*.h', '**/*cpu*accelerator*.h']:
 for path in root.glob(pattern):
  print('\nHEADER',path)
  print(path.read_text()[:22000])
print('CONVERT',inspect.signature(litert_torch.convert))
import litert_torch.quantize as quantize
print('QUANTIZE',quantize.__file__,dir(quantize))
