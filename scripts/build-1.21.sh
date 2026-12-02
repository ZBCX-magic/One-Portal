#!/usr/bin/env bash
# Default build for normal changes: only the base 1.21 version.
# Full matrix is built only on explicit request: scripts/build-all.sh
set -euo pipefail
cd "$(dirname "$0")/.."
./gradlew :legacy:build \
  -Ptrack=legacy \
  -Pmc_version=1.21 \
  -Pfabric_api_version=0.102.0+1.21 \
  -Pjava_release=21 \
  -Pvariant=7 \
  --no-configuration-cache \
  "$@"
mkdir -p build/releases
cp legacy/build/libs/oneportal-1.21-1.0.16.jar build/releases/
echo "Built build/releases/oneportal-1.21-1.0.16.jar"
