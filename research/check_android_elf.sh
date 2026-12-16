#!/usr/bin/env bash
set -euo pipefail
source /opt/openjev/env.sh
root=/root/openjev-research
readelf="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-readelf"
if [[ ! -x "$readelf" ]]; then readelf=readelf; fi
"$readelf" -d /mnt/f/Android/Projects/research/results/android/libopenjev_nli_jni.so
"$readelf" -Ws /mnt/f/Android/Projects/research/results/android/libopenjev_nli_jni.so | grep Java_dev_tishe_openjev_NativeNli
