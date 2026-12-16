#!/usr/bin/env bash
set -euo pipefail
base=/opt/openjev
mkdir -p "$base/downloads" "$base/android" "$base/bin"
cd "$base/downloads"
if [[ ! -f "$base/android/android-ndk-r28b/source.properties" ]]; then
  curl --fail --location --retry 3 -o android-ndk-r28b-linux.zip https://dl.google.com/android/repository/android-ndk-r28b-linux.zip
  echo 'f574d3165405bd59ffc5edaadac02689075a729f  android-ndk-r28b-linux.zip' | sha1sum --check
  unzip -q android-ndk-r28b-linux.zip -d "$base/android"
fi
curl --fail --location --retry 3 -o uv.tar.gz https://github.com/astral-sh/uv/releases/download/0.13.12/uv-x86_64-unknown-linux-gnu.tar.gz
curl --fail --location --retry 3 -o uv.tar.gz.sha256 https://github.com/astral-sh/uv/releases/download/0.13.12/uv-x86_64-unknown-linux-gnu.tar.gz.sha256
expected=$(awk '{print $1}' uv.tar.gz.sha256)
[[ "$expected" =~ ^[0-9a-fA-F]{64}$ ]]
echo "$expected  uv.tar.gz" | sha256sum --check
tar -xzf uv.tar.gz
install -m 0755 uv-x86_64-unknown-linux-gnu/uv "$base/bin/uv"
export UV_PYTHON_INSTALL_DIR="$base/python"
"$base/bin/uv" python install 3.13
mkdir -p /root/openjev-research
"$base/bin/uv" venv --python 3.13 /root/openjev-research/.venv
cat > "$base/env.sh" <<'ENV'
export PATH=/opt/openjev/bin:$PATH
export ANDROID_NDK_HOME=/opt/openjev/android/android-ndk-r28b
export UV_PYTHON_INSTALL_DIR=/opt/openjev/python
ENV
cat "$base/android/android-ndk-r28b/source.properties"
/root/openjev-research/.venv/bin/python --version
