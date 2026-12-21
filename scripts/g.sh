#!/usr/bin/env bash
# Runs ./gradlew quietly: a short tail when it passes, only the error lines when it fails.
# Usage: scripts/g.sh -PlogicOnly :apps:my-app:logic:test
cd "$(dirname "$0")/.." || exit 1
log=$(mktemp -t gradle.XXXXXX)
if ./gradlew "$@" --console=plain >"$log" 2>&1; then
  grep -E 'BUILD|tests completed' "$log"
  rm -f "$log"
else
  python3 scripts/ci_errors.py "$log"
  echo "Full log: $log"
  exit 1
fi
