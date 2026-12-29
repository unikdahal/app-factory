#!/bin/bash
# The full size of one long picture, piece by piece: big.sh far|ring name [samples]
cd "$(dirname "$0")"
for k in 0 1 2; do
  f=${WORLD_WORK:-/home/claude/work/world}/$1_$2_$k.exr
  [ -n "$KEEP" ] && [ -f "$f" ] && continue
  PART=$k python3 $1.py $2 12288 ${3:-16} || PART=$k python3 $1.py $2 12288 ${3:-16} || exit 1
done
python3 pack.py $1 $2
