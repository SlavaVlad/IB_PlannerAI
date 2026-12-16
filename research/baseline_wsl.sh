#!/usr/bin/env bash
set -euo pipefail
source /opt/openjev/env.sh
root=/root/openjev-research
mkdir -p "$root/vendor" "$root/results"
if [[ ! -d "$root/vendor/LiteRT-LM/.git" ]]; then
  GIT_LFS_SKIP_SMUDGE=1 git clone --no-hardlinks /mnt/f/Android/Projects/research/vendor/LiteRT-LM "$root/vendor/LiteRT-LM"
fi
cd "$root/vendor/LiteRT-LM"
[[ "$(git rev-parse HEAD)" == 95df4c2a932b4917ace66fcfef6c154e8d2a6699 ]]
# The local clone's origin points at Windows; LFS artifacts come from upstream.
git -c lfs.url=https://github.com/google-ai-edge/LiteRT-LM.git/info/lfs lfs pull --include='prebuilt/android_arm64/**'
python3 - <<'PY'
from pathlib import Path
files = list(Path('prebuilt/android_arm64').glob('*.so'))
if not files:
    raise SystemExit('No Android ARM64 prebuilt libraries found')
for path in files:
    with path.open('rb') as source:
        if source.read(4) != b'\x7fELF':
            raise SystemExit(f'Expected ELF library, got unresolved pointer or invalid file: {path}')
    print(f'ELF verified: {path}')
PY
bazel build --jobs=6 --local_ram_resources=10000 --config=android_arm64 //runtime/engine:litert_lm_main 2>&1 | tee "$root/results/baseline-build.log"
file bazel-bin/runtime/engine/litert_lm_main
