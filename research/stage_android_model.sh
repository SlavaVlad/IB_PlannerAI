#!/usr/bin/env bash
set -euo pipefail
root=/root/openjev-research
out=/mnt/f/Android/Projects/research/results/android
mkdir -p "$out"
cp "$root/results/portable-probe/openjev-nli-fp32.tflite" "$out/openjev-nli-fp32.tflite"
cp "$root/models/openjev-0.8b/qwen3.5-0.8b-nli-v2s-long/tokenizer.json" "$out/tokenizer.json"
sha256sum "$out/openjev-nli-fp32.tflite" "$out/tokenizer.json" > "$out/model-checksums.txt"
