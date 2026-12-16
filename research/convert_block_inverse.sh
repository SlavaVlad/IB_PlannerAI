#!/usr/bin/env bash
set -euo pipefail
root=/root/openjev-research
mkdir -p "$root/results/target-4k/block-inverse"
/usr/bin/time -v "$root/.venv-converter/bin/python" /mnt/f/Android/Projects/research/export_probe.py --model-dir "$root/models/openjev-0.8b/qwen3.5-0.8b-nli-v2s-long" --reference "$root/results/target-4k/reference-4k.json" --output-dir "$root/results/target-4k/block-inverse" --portable-ops --fast-delta-inverse --convert 2>&1 | tee "$root/results/target-4k/block-inverse-convert.log"
out=/mnt/f/Android/Projects/research/results/target-4k/block-inverse
mkdir -p "$out"
cp "$root/results/target-4k/block-inverse/"{openjev-nli-fp32.tflite,all-reference-replay.json,export-probe.json} "$out/"
sha256sum "$out/openjev-nli-fp32.tflite" > "$out/model-sha256.txt"
