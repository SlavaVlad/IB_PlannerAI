from pathlib import Path
root=Path('/root/.cache/bazel/_bazel_root/559784d2f5215b2e535112aacf54bb02/external/litert/litert/cc')
for f,term in [('litert_options.h','SetHardwareAccelerators'),('litert_expected.h','Status()'),('litert_element_type.h','Int32')]:
 ls=(root/f).read_text().splitlines()
 print(f)
 for i,l in enumerate(ls):
  if term in l: print('\n'.join(ls[max(0,i-2):i+6]))
