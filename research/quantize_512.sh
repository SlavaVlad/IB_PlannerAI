#!/usr/bin/env bash
set -euo pipefail
root=/root/openjev-research/results/target-512
/root/openjev-research/.venv-converter/bin/python /mnt/f/Android/Projects/research/quantize_512.py 2>&1 | tee "$root/quantize-int8.log"
out=/mnt/f/Android/Projects/research/results/target-512/dynamic-int8
mkdir -p "$out"
cp "$root/dynamic-int8/"{openjev-nli-dynamic-int8.tflite,requested-recipe.json,applied-recipe.json,desktop-diagnostics.json} "$out/"
sha256sum "$out/openjev-nli-dynamic-int8.tflite" > "$out/model-sha256.txt"
