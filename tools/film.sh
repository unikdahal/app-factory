#!/usr/bin/env bash
set -eu
dir=${1:-out/tour/360x800}
if ! [ -f "$dir/rise11.png" ];then SIZES=360x800 tools/see.sh tour; fi
mkdir -p "$dir/film"
n=0
for k in pot tea goat offer rise;do
 n=$((n+1))
 montage "$dir"/"$k"[01][0-9].png -tile 12x1 -geometry '156x346+1+0' -background '#0f1834' "$dir/film/$k.png"
 # Remove instructions for a blind read. Keep the hands and the characters.
 montage "$dir"/"$k"[01][0-9].png -crop '360x399+0+190' -tile 6x2 -geometry '220x244+2+2' -background '#0f1834' "$dir/film/$n.jpg"
done
