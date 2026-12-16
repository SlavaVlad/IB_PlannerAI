#!/usr/bin/env bash
set -euo pipefail
source /opt/openjev/env.sh
cd /root/openjev-research/vendor/LiteRT-LM
cp /mnt/f/Android/Projects/research/native/{BUILD,nli_executor.h,nli_executor.cc,nli_benchmark_main.cc,nli_main.cc,nli_validation_main.cc} runtime/executor/nli/
bazel build --jobs=6 --local_ram_resources=10000 --config=android_arm64 //runtime/executor/nli:nli_benchmark_main
cp --remove-destination bazel-bin/runtime/executor/nli/nli_benchmark_main /mnt/f/Android/Projects/research/results/android/
