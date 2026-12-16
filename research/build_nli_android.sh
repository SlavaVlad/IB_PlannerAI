#!/usr/bin/env bash
set -euo pipefail
source /opt/openjev/env.sh
root=/root/openjev-research
cd "$root/vendor/LiteRT-LM"
mkdir -p runtime/executor/nli
cp /mnt/f/Android/Projects/research/native/{BUILD,nli_executor.h,nli_executor.cc,nli_main.cc} runtime/executor/nli/
bazel build --jobs=6 --local_ram_resources=10000 --config=android_arm64 //runtime/executor/nli:nli_main 2>&1 | tee "$root/results/nli-android-build.log"
mkdir -p /mnt/f/Android/Projects/research/results/android
cp bazel-bin/runtime/executor/nli/nli_main /mnt/f/Android/Projects/research/results/android/nli_main
file bazel-bin/runtime/executor/nli/nli_main
