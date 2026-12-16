#!/usr/bin/env bash
set -euo pipefail
source /opt/openjev/env.sh
root=/root/openjev-research
mkdir -p "$root/results" /mnt/f/Android/Projects/research/results
uv venv --python 3.13 "$root/.venv-converter"
uv pip install --python "$root/.venv-converter/bin/python" --index-url https://download.pytorch.org/whl/cpu 'torch==2.14.0'
uv pip install --python "$root/.venv-converter/bin/python" 'torch==2.14.0+cpu' 'litert-torch==0.10.0' 'transformers==5.25.0'
uv pip freeze --python "$root/.venv-converter/bin/python" > "$root/results/converter-freeze.txt"
cp "$root/results/converter-freeze.txt" /mnt/f/Android/Projects/research/results/converter-freeze.txt
"$root/.venv-converter/bin/python" - <<'PY'
import torch
import litert_torch
from transformers import Qwen3_5ForSequenceClassification
print('torch:', torch.__version__)
print('litert_torch:', litert_torch.__file__)
print('classifier:', Qwen3_5ForSequenceClassification.__name__)
PY
