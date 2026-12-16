#!/usr/bin/env bash
set -euo pipefail
source /opt/openjev/env.sh
root=/root/openjev-research
cd "$root/vendor/LiteRT-LM"
mkdir -p runtime/engine/nli runtime/executor/nli
cp /mnt/f/Android/Projects/research/native/engine/{BUILD,classification_engine.h,classification_engine.cc,classification_main.cc,nli_jni.cc} runtime/engine/nli/
cp /mnt/f/Android/Projects/research/native/{BUILD,nli_executor.h,nli_executor.cc,nli_main.cc,nli_validation_main.cc} runtime/executor/nli/
bazel build --jobs=6 --local_ram_resources=10000 --config=android_arm64 //runtime/engine/nli:classification_main //runtime/engine/nli:openjev_nli_jni //runtime/executor/nli:nli_validation_main 2>&1 | tee "$root/results/classification-android-build.log"
out=/mnt/f/Android/Projects/research/results/android
mkdir -p "$out"
cp --remove-destination bazel-bin/runtime/engine/nli/classification_main "$out/"
cp --remove-destination bazel-bin/runtime/engine/nli/libopenjev_nli_jni.so "$out/"
cp --remove-destination bazel-bin/runtime/executor/nli/nli_validation_main "$out/"
file "$out/"*
