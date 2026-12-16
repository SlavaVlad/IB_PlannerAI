#!/usr/bin/env bash
set -euo pipefail
if [[ ! -x /opt/openjev/bin/bazel ]]; then
  echo 'Base provisioning is not finished; inspect its completion before continuing.' >&2
  exit 2
fi
/opt/openjev/bin/bazel --version
bash /mnt/f/Android/Projects/research/provision_ml_android.sh
