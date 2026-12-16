#!/usr/bin/env bash
set -euo pipefail
src=/root/openjev-research/results/target-4k/dynamic-int8
out=/mnt/f/Android/Projects/research/results/target-4k/dynamic-int8
mkdir -p "$out"
cp "$src/openjev-nli-dynamic-int8.tflite" "$src/requested-recipe.json" "$src/applied-recipe.json" "$out/"
sha256sum "$out/openjev-nli-dynamic-int8.tflite" > "$out/model-sha256.txt"
