#!/usr/bin/env bash
set -euo pipefail
source /opt/openjev/env.sh
root=/root/openjev-research
mkdir -p "$root/results"
uv pip install --python "$root/.venv/bin/python" --index-url https://download.pytorch.org/whl/cpu 'torch==2.15.0'
uv pip install --python "$root/.venv/bin/python" -r /mnt/f/Android/Projects/research/requirements-reference.txt
uv pip freeze --python "$root/.venv/bin/python" > "$root/results/reference-freeze.txt"
"$root/.venv/bin/python" -c 'import torch, transformers; from transformers import Qwen3_5ForSequenceClassification; print("torch", torch.__version__); print("transformers", transformers.__version__); print("classifier", Qwen3_5ForSequenceClassification.__name__)'
