#!/usr/bin/env bash
# Usage: scripts/new-app.sh <slug> <package> "<Name>"
# Example: scripts/new-app.sh gift-ledger com.yourname.giftledger "Gift Ledger"
set -euo pipefail
cd "$(dirname "$0")/.."
slug=${1:?slug} pkg=${2:?package} name=${3:?name}
[[ $slug =~ ^[a-z][a-z0-9-]{1,40}$ ]] || { echo "slug: lowercase letters, digits and hyphens" >&2; exit 1; }
[[ $pkg =~ ^[a-z][a-z0-9]*(\.[a-z][a-z0-9]*){2,}$ ]] || { echo "package: at least three lowercase parts" >&2; exit 1; }
[[ $name =~ ^[^\<\>\&\"\'\|\\/]{1,30}$ ]] || { echo "name: 1 to 30 characters, without < > & quotes | \\ /" >&2; exit 1; }
dest=apps/$slug
[[ ! -e $dest ]] || { echo "$dest already exists" >&2; exit 1; }
if grep -rqsF "applicationId = \"$pkg\"" apps/*/app/build.gradle.kts; then echo "package $pkg is taken" >&2; exit 1; fi

cp -R apps/_template "$dest"
path=${pkg//./\/}
find "$dest" -type d -name __PKG__ | while read -r dir; do
  mkdir -p "$(dirname "$dir")/$path"
  cp -R "$dir/." "$(dirname "$dir")/$path/"
  rm -r "$dir"
done
find "$dest" -type f \( -name '*.kt' -o -name '*.kts' -o -name '*.xml' -o -name '*.md' -o -name '*.txt' \) -print0 |
  xargs -0 perl -pi -e "s|__PACKAGE__|$pkg|g; s|__SLUG__|$slug|g; s|__NAME__|$name|g"
mkdir -p private/testing
log=private/apps.csv
[[ -f $log ]] || echo "slug,package,name,status,started,closed_test_start,testers_on_day_14,production_date,installs_per_day_day30,ad_usd_per_day,hours_spent" > "$log"
echo "$slug,$pkg,$name,idea,$(date +%F),,,,,," >> "$log"
echo "Created $dest. Next: fill in $dest/SPEC.md"
