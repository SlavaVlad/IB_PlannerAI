#!/usr/bin/env bash
set -euo pipefail
src=/root/openjev-research/results/target-4k
out=/mnt/f/Android/Projects/research/results/target-4k
mkdir -p "$out"
cp "$src/reference-4k.json" "$src/inputs-4k.txt" "$out/"
cp "$src/export/openjev-nli-fp32.tflite" "$out/"
cp "$src/export/export-probe.json" "$src/export.log" "$out/"
sha256sum "$out/openjev-nli-fp32.tflite" > "$out/model-sha256.txt"
