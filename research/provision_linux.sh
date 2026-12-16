#!/usr/bin/env bash
set -euo pipefail
if [[ "$(id -u)" != 0 ]]; then
  echo 'Run this provisioning script as root inside the dedicated research WSL distro.' >&2
  exit 1
fi
export DEBIAN_FRONTEND=noninteractive
apt-get update
apt-get install -y build-essential clang lld git git-lfs curl unzip zip ca-certificates openjdk-17-jdk-headless python3 python3-venv cmake ninja-build pkg-config
mkdir -p /opt/openjev/bin /opt/openjev/downloads
cd /opt/openjev/downloads
curl --fail --location --retry 3 -o bazel-7.6.1-linux-x86_64 https://github.com/bazelbuild/bazel/releases/download/7.6.1/bazel-7.6.1-linux-x86_64
curl --fail --location --retry 3 -o bazel.sha256 https://github.com/bazelbuild/bazel/releases/download/7.6.1/bazel-7.6.1-linux-x86_64.sha256
sha256sum --check bazel.sha256
install -m 0755 bazel-7.6.1-linux-x86_64 /opt/openjev/bin/bazel
/opt/openjev/bin/bazel --version
clang --version
java -version
# NDK and Python 3.13 are provisioned separately after checking available artifacts.
