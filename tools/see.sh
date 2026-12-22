#!/usr/bin/env bash
set -eu
export LIBGL_ALWAYS_SOFTWARE=1
for size in ${SIZES:-360x800 360x640 1080x1920};do
 dir="$PWD/out/${1:-tour}/$size"
 mkdir -p "$dir"
 xvfb-run -a -s "-screen 0 1200x2100x24" godot --audio-driver Dummy --resolution "$size" --rendering-method gl_compatibility -- tour "$dir" "${2:-}"
done
