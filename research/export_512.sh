#!/usr/bin/env bash
set -euo pipefail
root=/root/openjev-research
out="$root/results/target-512"
mkdir -p "$out"
"$root/.venv-converter/bin/python" /mnt/f/Android/Projects/research/reference_512.py 2>&1 | tee "$out/reference.log"
/usr/bin/time -v "$root/.venv-converter/bin/python" /mnt/f/Android/Projects/research/export_probe.py --model-dir "$root/models/openjev-0.8b/qwen3.5-0.8b-nli-v2s-long" --reference "$out/reference-512.json" --output-dir "$out/export" --portable-ops --fast-delta-inverse --convert 2>&1 | tee "$out/export.log"
stage=/mnt/f/Android/Projects/research/results/target-512
mkdir -p "$stage"
cp "$out/reference-512.json" "$out/inputs-512.txt" "$out/export/"{openjev-nli-fp32.tflite,all-reference-replay.json,export-probe.json} "$stage/"
sha256sum "$stage/openjev-nli-fp32.tflite" > "$stage/model-sha256.txt"
