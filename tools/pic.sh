#!/usr/bin/env bash
# One round of pictures on a virtual screen. Usage: tools/pic.sh out=out/a what=ball angle=30 ...
cd "$(dirname "$0")/.." && mkdir -p out && touch out/.gdignore
export LIBGL_ALWAYS_SOFTWARE=1
xvfb-run -a -s "-screen 0 ${SCREEN:-1080x2400}x24" godot --path . ${FIXED:+--fixed-fps 60} --rendering-method gl_compatibility --audio-driver Dummy \
  --resolution "${SCREEN:-1080x2400}" --position 0,0 -s tools/pictures.gd -- "$@" 2>&1 | grep -vE "^Godot|^OpenGL|PhysicsServer|initialize_server|V-Sync|gl_manager|Keeping screen|screen_set_keep|^$" | head -${LINES_MAX:-20}
