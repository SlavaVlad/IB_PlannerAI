#!/usr/bin/env bash
set -euo pipefail
source /opt/openjev/env.sh
root=/root/openjev-research
cd "$root/vendor/LiteRT-LM"
mkdir -p runtime/engine/nli runtime/executor/nli
cp /mnt/f/Android/Projects/research/native/engine/{BUILD,classification_engine.h,classification_engine.cc,classification_main.cc} runtime/engine/nli/
cp /mnt/f/Android/Projects/research/native/{BUILD,nli_executor.h,nli_executor.cc,nli_main.cc,nli_validation_main.cc} runtime/executor/nli/
bazel build --jobs=6 --local_ram_resources=10000 //runtime/engine/nli:classification_main //runtime/executor/nli:nli_validation_main 2>&1 | tee "$root/results/classification-desktop-build.log"
python3 /mnt/f/Android/Projects/research/verify_native.py --reference "$root/results/reference-fp32.json" --native-output "$root/results/nli-native-output.txt" --output /mnt/f/Android/Projects/research/results/nli-native-verification.json
bazel-bin/runtime/executor/nli/nli_validation_main "$root/results/portable-probe/openjev-nli-fp32.tflite"
python3 - <<'PY'
import json
from pathlib import Path
cases=json.loads(Path('/mnt/f/Android/Projects/research/cases.json').read_text())
with Path('/root/openjev-research/results/nli-pairs.txt').open('w') as f:
 for case in cases:
  for label, criterion in case['options'].items():
   f.write(case['state']+'\n')
   f.write(f'The answer to "{case["question"]}" is {label}: {criterion}\n')
PY
bazel-bin/runtime/engine/nli/classification_main "$root/results/portable-probe/openjev-nli-fp32.tflite" "$root/models/openjev-0.8b/qwen3.5-0.8b-nli-v2s-long/tokenizer.json" "$root/results/nli-pairs.txt" | tee "$root/results/classification-native-output.txt"
python3 /mnt/f/Android/Projects/research/verify_classification.py
