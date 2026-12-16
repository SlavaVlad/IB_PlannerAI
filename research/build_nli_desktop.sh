#!/usr/bin/env bash
set -euo pipefail
source /opt/openjev/env.sh
root=/root/openjev-research
cd "$root/vendor/LiteRT-LM"
mkdir -p runtime/executor/nli
cp /mnt/f/Android/Projects/research/native/{BUILD,nli_executor.h,nli_executor.cc,nli_main.cc} runtime/executor/nli/
bazel build --jobs=6 --local_ram_resources=10000 //runtime/executor/nli:nli_main 2>&1 | tee "$root/results/nli-desktop-build.log"
python3 - <<'PY'
import json
from pathlib import Path
r=Path('/root/openjev-research/results')
ref=json.loads((r/'reference-fp32.json').read_text())
with (r/'nli-inputs.txt').open('w') as f:
 for case in ref['results']:
  for row in case['rows']:
   f.write(str(len(row['input_ids']))+'\n')
   f.write(' '.join(map(str,row['input_ids']))+'\n')
   f.write(' '.join(map(str,row['attention_mask']))+'\n')
PY
bazel-bin/runtime/executor/nli/nli_main "$root/results/portable-probe/openjev-nli-fp32.tflite" "$root/results/nli-inputs.txt" | tee "$root/results/nli-native-output.txt"
