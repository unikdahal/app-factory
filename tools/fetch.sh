#!/usr/bin/env bash
# Download one part from tools/versions.txt and check it. Usage: tools/fetch.sh <name> <target file or folder>
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
line=$(grep -E "^$1 \|" "$here/versions.txt") || { echo "No part called $1" >&2; exit 2; }
url=$(awk -F' \\| ' '{print $2}' <<<"$line"); want=$(awk -F' \\| ' '{print $3}' <<<"$line")
if [[ $url == *.zip || $url == *.tpz ]]; then
  curl -fsSL --retry 4 -o "$2" "$url"
  got=$(sha256sum "$2" | cut -d' ' -f1)
  if [[ $want == "?" ]]; then echo "::notice title=checksum $1::$got"; exit 0; fi
  [[ $got == "$want" ]] || { echo "::error title=Wrong checksum for $1::$got"; exit 1; }
else
  git init -q "$2"; git -C "$2" fetch -q --depth 1 "$url" "$want"; git -C "$2" -c advice.detachedHead=false checkout -q FETCH_HEAD
  [[ $(git -C "$2" rev-parse HEAD) == "$want" ]]
fi
