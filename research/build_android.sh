#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")" && pwd)"
source_dir="$root/vendor/LiteRT-LM"
expected=95df4c2a932b4917ace66fcfef6c154e8d2a6699
[[ "$(uname -s)" == Linux ]] || { echo 'Run on Linux/WSL, not Git Bash.' >&2; exit 1; }
: "${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME to Linux NDK r28b or newer}"
[[ -f "$ANDROID_NDK_HOME/source.properties" ]] || { echo 'Invalid NDK directory' >&2; exit 1; }
command -v clang >/dev/null
command -v bazel >/dev/null
[[ "$(git -C "$source_dir" rev-parse HEAD)" == "$expected" ]] || { echo 'Unexpected source revision' >&2; exit 1; }
[[ "$(bazel --version)" == 'bazel 7.6.1' ]] || { echo 'Bazel 7.6.1 required' >&2; exit 1; }
cd "$source_dir"
# This is an explicit network/download step for upstream prebuilt artifacts.
git lfs pull --include='prebuilt/android/**'
bazel build --config=android_arm64 //runtime/engine:litert_lm_main
