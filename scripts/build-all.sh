#!/usr/bin/env bash
# Build one jar per exact Minecraft version listed in versions/versions.json.
# Uses one Gradle invocation per version because the remap and non-remap Loom plugins
# cannot be configured in the same build.
set -euo pipefail

cd "$(dirname "$0")/.."
mkdir -p build/releases build/logs

mapfile -t entries < <(python3 - <<'PY'
import json
from pathlib import Path
for v in json.loads(Path('versions/versions.json').read_text()):
    print('\t'.join(str(v.get(k, '')) for k in ('mc', 'track', 'api', 'java', 'variant', 'lwjgl', 'input')))
PY
)

for entry in "${entries[@]}"; do
  IFS=$'\t' read -r mc track api java variant lwjgl input <<< "$entry"
  echo "=== $mc ($track, Java $java) ==="
  args=(:${track}:build -Ptrack="$track" -Pmc_version="$mc" -Pfabric_api_version="$api" -Pjava_release="$java")
  if [[ -n "$variant" ]]; then
    args+=(-Pvariant="$variant")
  fi
  if [[ -n "$lwjgl" ]]; then
    args+=(-Plwjgl_version="$lwjgl" -Pinput_api="$input")
  fi
  if ! ./gradlew "${args[@]}" --no-configuration-cache --console=plain > "build/logs/$mc.log" 2>&1; then
    echo "FAILED: $mc (see build/logs/$mc.log)"
    tail -40 "build/logs/$mc.log"
    exit 1
  fi
  cp "$track/build/libs/oneportal-$mc-1.0.13.jar" "build/releases/oneportal-$mc-1.0.13.jar"
  echo "OK: build/releases/oneportal-$mc-1.0.13.jar"
done

echo "All versions built into build/releases/"
