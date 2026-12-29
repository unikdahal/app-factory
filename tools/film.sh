#!/usr/bin/env bash
# Films the takes and cuts them together, with their sound: tools/film.sh out/film.mp4 "take,take,..." [marks]
# See tools/film.gd for how a take is written.
set -euo pipefail
cd "$(dirname "$0")/.." && mkdir -p out && touch out/.gdignore
to=$1; size=${SCREEN:-720x1600}
export LIBGL_ALWAYS_SOFTWARE=1
rm -f out/film.avi out/film.txt
xvfb-run -a -s "-screen 0 ${size}x24" godot --path . --write-movie out/film.avi --fixed-fps 30 --rendering-method gl_compatibility \
  --resolution "$size" --position 0,0 -s tools/film.gd -- "line=$2" "marks=${3:-took_bablu,told_shoe}" 2>&1 | grep -E "BALL|SCRIPT ERROR|Done" || true
f=""; n=0
while read -r a b _; do
  s=$(python3 -c "print(($a+1)/30)"); e=$(python3 -c "print($b/30)"); d=$(python3 -c "print(($b-$a-1)/30-0.06)")
  f+="[0:v]trim=$s:$e,setpts=PTS-STARTPTS[v$n];[0:a]atrim=$s:$e,asetpts=PTS-STARTPTS,afade=t=in:d=0.05,afade=t=out:st=$d:d=0.06[a$n];"; n=$((n + 1))
done < out/film.txt
for ((i = 0; i < n; i++)); do f+="[v$i][a$i]"; done
ffmpeg -v error -y -i out/film.avi -filter_complex "${f}concat=n=$n:v=1:a=1[v][a]" -map "[v]" -map "[a]" -c:v libx264 -crf 20 -preset slow -pix_fmt yuv420p -c:a aac -b:a 160k -movflags +faststart "$to"
ls -la "$to"
